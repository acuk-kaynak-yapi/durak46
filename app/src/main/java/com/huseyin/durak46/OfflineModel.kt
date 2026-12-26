package com.huseyin.durak46

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

enum class TarifeGunu { HAFTA_ICI, CUMARTESI, PAZAR }

/**
 * Çevrimdışı tarife tahmini sonucu. Saat yalnızca tarifedeki (lineSchedules) kalkış saatidir;
 * uydurma dakika sayacı üretilmez, kaynak UI'da string kaynağından yerelleştirilir.
 */
data class TarifeTahmini(
    /** "HH:mm" veya bugün tarifede sefer kalmadıysa null. */
    val kalkisSaati: String?,
    val kalkisEpochMs: Long?,
    val gun: TarifeGunu,
    val modelSurumu: String? = null,
) {
    val gunEtiketi: String
        get() = when (gun) {
            TarifeGunu.HAFTA_ICI -> "Hafta içi"
            TarifeGunu.CUMARTESI -> "Cumartesi"
            TarifeGunu.PAZAR -> "Pazar"
        }
    val kaynakEtiketi: String
        get() = modelSurumu?.let { "çevrimdışı model $it" } ?: "sefer saatleri (API)"
}

data class OfflineModelBilgisi(
    val modelVersion: String = "",
    val sizeBytes: Long = 0L,
    val guncellemeMs: Long = 0L,
)

@Serializable
internal data class OfflineModelMeta(
    val schema: Int = 0,
    @SerialName("model_version") val modelVersion: String = "",
    val sha256: String = "",
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("built_at") val builtAt: String = "",
)

@Serializable
internal data class OfflineModelMetaWrapper(
    val data: OfflineModelMeta = OfflineModelMeta(),
)

@Serializable
internal data class OfflineModelLine(
    val id: Int = 0,
    val dir: Int = 0,
    val code: String = "",
    @SerialName("route_type") val routeType: Int = 0,
    @SerialName("route_type_basis") val routeTypeBasis: String = "",
)

/** offline-model.json: şema v1. Yalnız kullanılan alanlar ayrıştırılır; shape/est/source yok sayılır. */
@Serializable
internal data class OfflineModel(
    val schema: Int = 0,
    @SerialName("model_version") val modelVersion: String = "",
    @SerialName("built_at") val builtAt: String = "",
    val tz: String = "Europe/Istanbul",
    val timetables: Map<String, List<TimetableEntry>> = emptyMap(),
    val lines: List<OfflineModelLine> = emptyList(),
)

/**
 * Sunucudaki offline-model.json.gz dosyasını (meta.sha256 değiştiyse) cacheDir'e indirir.
 * Uygulama açılışında yalnız ön planda bir kez çağrılır; ayrı ve uzun timeout'lu OkHttp istemcisi kullanır.
 * Ağ/doğrulama hatasında sessizce mevcut (varsa eski) modeli korur.
 */
internal object OfflineModelDeposu {
    private const val DOSYA_ADI = "offline-model.json.gz"
    private const val META_DOSYA_ADI = "offline-model-meta.json"
    private const val DESTEKLENEN_SEMA = 1
    private const val EN_BUYUK_SIKISTIRILMIS_BAYT = 8L * 1024L * 1024L
    private const val EN_BUYUK_ACILMIS_BAYT = 24L * 1024L * 1024L
    private const val MODEL_YOLU = "offline-model"
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val saatBicimi = DateTimeFormatter.ofPattern("H:mm")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val istemci = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    private val kilit = Any()
    @Volatile
    private var bellekModel: OfflineModel? = null
    @Volatile
    private var guncellemeDenendi = false

    /** Aynı süreçte yalnız bir kez meta kontrolü/indirme dener (yalnız ön plan çağırır). */
    suspend fun guncelleBirKez(context: Context) {
        val baslamali = synchronized(kilit) {
            if (guncellemeDenendi) false else {
                guncellemeDenendi = true
                true
            }
        }
        if (!baslamali) return
        guncelle(context)
    }

    suspend fun guncelle(context: Context): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            val gzDosya = File(app.cacheDir, DOSYA_ADI)
            val metaDosya = File(app.cacheDir, META_DOSYA_ADI)
            geciciDosyalariTemizle(app.cacheDir)

            // Disk önbelleğini kendi içinde doğrula; bozuk/yarım meta veya model dosyasını sil.
            val diskMeta = diskMetaOku(metaDosya)
            val diskSaglamMeta = diskMeta?.takeIf { diskModelSaglamMi(gzDosya, metaDosya, it) }

            val metaGovde = agdanMetin("${DurakApi.BASE_URL}/v1/offline-model/meta")
            val meta = cozMeta(metaGovde)
            if (meta == null) {
                // Meta ayrıştırılamadı: bozuk disk parçaları yukarıda temizlendi; sonraki denemede baştan indirilir.
                return@runCatching false
            }
            if (meta.schema !in 1..DESTEKLENEN_SEMA) return@runCatching false
            if (meta.modelVersion.isBlank() || !SHA256_REGEX.matches(meta.sha256)) return@runCatching false
            if (meta.sizeBytes > EN_BUYUK_SIKISTIRILMIS_BAYT) return@runCatching false

            if (diskSaglamMeta != null &&
                diskSaglamMeta.sha256.equals(meta.sha256, ignoreCase = true) &&
                diskSaglamMeta.modelVersion == meta.modelVersion
            ) {
                return@runCatching true
            }

            val gzBayt = agdanBayt("${DurakApi.BASE_URL}/$MODEL_YOLU", EN_BUYUK_SIKISTIRILMIS_BAYT)
            if (gzBayt.isEmpty()) return@runCatching false
            val ozet = sha256Hex(gzBayt)
            if (!ozet.equals(meta.sha256, ignoreCase = true)) return@runCatching false
            val hamMetin = gzipAc(gzBayt) ?: return@runCatching false
            val model = runCatching { json.decodeFromString<OfflineModel>(hamMetin) }.getOrNull()
                ?: return@runCatching false
            if (model.schema != meta.schema || model.modelVersion != meta.modelVersion) {
                return@runCatching false
            }

            val geciciGz = File(app.cacheDir, "$DOSYA_ADI.tmp")
            geciciGz.writeBytes(gzBayt)
            if (!geciciGz.renameTo(gzDosya)) {
                gzDosya.writeBytes(gzBayt)
                geciciGz.delete()
            }
            val metaMetni = json.encodeToString(meta)
            val geciciMeta = File(app.cacheDir, "$META_DOSYA_ADI.tmp")
            geciciMeta.writeText(metaMetni)
            if (!geciciMeta.renameTo(metaDosya)) {
                metaDosya.writeText(metaMetni)
                geciciMeta.delete()
            }
            synchronized(kilit) { bellekModel = model }
            true
        }.getOrDefault(false)
    }

    /** Ayarlar ekranı için diskteki sağlam offline modelin sürüm/boyut/güncelleme bilgisi. */
    suspend fun metaBilgisi(context: Context): OfflineModelBilgisi? = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            val gzDosya = File(app.cacheDir, DOSYA_ADI)
            val metaDosya = File(app.cacheDir, META_DOSYA_ADI)
            val meta = diskMetaOku(metaDosya) ?: return@runCatching null
            if (!diskModelSaglamMi(gzDosya, metaDosya, meta)) return@runCatching null
            OfflineModelBilgisi(
                modelVersion = meta.modelVersion,
                sizeBytes = gzDosya.length(),
                guncellemeMs = metaDosya.lastModified(),
            )
        }.getOrNull()
    }

    private fun diskMetaOku(metaDosya: File): OfflineModelMeta? {
        if (!metaDosya.isFile) return null
        val okunan = runCatching {
            json.decodeFromString<OfflineModelMeta>(metaDosya.readText())
        }.getOrNull()
        if (okunan == null ||
            okunan.schema !in 1..DESTEKLENEN_SEMA ||
            okunan.modelVersion.isBlank() ||
            !SHA256_REGEX.matches(okunan.sha256)
        ) {
            // Bozuk/yarım meta: sil, meta'dan başlayarak yeniden indir.
            runCatching { metaDosya.delete() }
            return null
        }
        return okunan
    }

    /**
     * Disk modeli yalnız kendi meta'sındaki sha256 ile eşleşiyorsa sağlamdır.
     * Bozuk/yarım/eksik dosya silinir; sağlam eski model yeni indirme başarısız olursa korunur.
     */
    private fun diskModelSaglamMi(
        gzDosya: File,
        metaDosya: File,
        diskMeta: OfflineModelMeta,
    ): Boolean {
        if (!gzDosya.isFile) {
            // Meta var model yok: tutarsız çifti temizle.
            runCatching { metaDosya.delete() }
            return false
        }
        val saglam = gzDosya.length() in 1..EN_BUYUK_SIKISTIRILMIS_BAYT &&
            runCatching {
                sha256Hex(gzDosya.readBytes()).equals(diskMeta.sha256, ignoreCase = true)
            }.getOrDefault(false)
        if (!saglam) {
            runCatching { gzDosya.delete() }
            runCatching { metaDosya.delete() }
        }
        return saglam
    }

    private fun geciciDosyalariTemizle(cacheDir: File) {
        runCatching { File(cacheDir, "$DOSYA_ADI.tmp").delete() }
        runCatching { File(cacheDir, "$META_DOSYA_ADI.tmp").delete() }
    }

    suspend fun modelYukle(context: Context): OfflineModel? = withContext(Dispatchers.IO) {
        synchronized(kilit) { bellekModel }?.let { return@withContext it }
        val app = context.applicationContext
        val dosya = File(app.cacheDir, DOSYA_ADI)
        if (!dosya.isFile) return@withContext null
        val model = runCatching {
            val ham = gzipAc(dosya.readBytes()) ?: error("gzip açılamadı")
            json.decodeFromString<OfflineModel>(ham)
        }.getOrNull()
        if (model == null || model.schema != DESTEKLENEN_SEMA) {
            // Bozuk/yarım/uyumsuz cache: dosyaları sil ki sonraki güncelleme meta'dan baştan indirsin.
            runCatching { dosya.delete() }
            runCatching { File(app.cacheDir, META_DOSYA_ADI).delete() }
            return@withContext null
        }
        synchronized(kilit) { bellekModel = model }
        model
    }

    /**
     * Canlı veri ve lastgood snapshot yoksa tarifeden (lineSchedules) sonraki kalkışı bulur.
     * Önce cacheDir'deki çevrimdışı modelin timetables'ı, yoksa yedek API tarifesi kullanılır.
     */
    suspend fun tarifeTahmini(
        context: Context,
        lineCode: String,
        direction: Int,
        yedekSeferler: List<TimetableEntry>? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): TarifeTahmini? {
        val kod = lineCode.trim()
        if (kod.isEmpty()) return null
        val model = runCatching { modelYukle(context) }.getOrNull()
        if (model != null) {
            val girisler = model.timetables.entries
                .firstOrNull { it.key.equals(kod, ignoreCase = true) }
                ?.value
            if (!girisler.isNullOrEmpty()) {
                val satir = model.lines.firstOrNull {
                    it.code.equals(kod, ignoreCase = true) && it.dir == direction
                }
                val secilen = secilenTarife(girisler, satir?.routeType, direction, satir?.routeTypeBasis)
                if (secilen != null) {
                    return tahminHesapla(secilen, model.modelVersion, nowMs)
                }
            }
        }
        if (!yedekSeferler.isNullOrEmpty()) {
            val secilen = secilenTarife(yedekSeferler, null, direction, null)
            if (secilen != null) {
                return tahminHesapla(secilen, null, nowMs)
            }
        }
        return null
    }

    private fun secilenTarife(
        girisler: List<TimetableEntry>,
        routeType: Int?,
        direction: Int,
        routeTypeBasis: String?,
    ): TimetableEntry? {
        if (girisler.isEmpty()) return null
        if (routeType != null && routeType > 0 && routeTypeBasis != "none") {
            girisler.firstOrNull { it.routeType == routeType }?.let { return it }
        }
        girisler.firstOrNull { it.routeType == direction }?.let { return it }
        if (routeTypeBasis == "none") return null
        return girisler.singleOrNull()
    }

    private fun tahminHesapla(
        giris: TimetableEntry,
        modelSurumu: String?,
        nowMs: Long,
    ): TarifeTahmini {
        val bolge = runCatching { ZoneId.of("Europe/Istanbul") }
            .getOrElse { ZoneId.systemDefault() }
        val simdi = Instant.ofEpochMilli(nowMs).atZone(bolge)
        val gun: TarifeGunu
        val saatler: List<String>
        when (simdi.dayOfWeek) {
            DayOfWeek.SATURDAY -> {
                gun = TarifeGunu.CUMARTESI
                saatler = giris.lineSchedules.SATURDAY
            }

            DayOfWeek.SUNDAY -> {
                gun = TarifeGunu.PAZAR
                saatler = giris.lineSchedules.SUNDAY
            }

            else -> {
                gun = TarifeGunu.HAFTA_ICI
                saatler = giris.lineSchedules.WORKDAY
            }
        }
        val simdiSaat = simdi.toLocalTime()
        val sonraki = saatler.asSequence()
            .mapNotNull { saatCoz(it) }
            .filter { !it.isBefore(simdiSaat) }
            .minOrNull()
        val epoch = sonraki?.let {
            LocalDateTime.of(simdi.toLocalDate(), it).atZone(bolge).toInstant().toEpochMilli()
        }
        return TarifeTahmini(
            kalkisSaati = sonraki?.format(DateTimeFormatter.ofPattern("HH:mm")),
            kalkisEpochMs = epoch,
            gun = gun,
            modelSurumu = modelSurumu,
        )
    }

    private fun saatCoz(ham: String): LocalTime? {
        val temiz = ham.trim()
        if (temiz.isEmpty()) return null
        return runCatching { LocalTime.parse(temiz) }.getOrNull()
            ?: runCatching { LocalTime.parse(temiz, saatBicimi) }.getOrNull()
    }

    private fun cozMeta(govde: String): OfflineModelMeta? {
        val sarmal = runCatching {
            json.decodeFromString<OfflineModelMetaWrapper>(govde)
        }.getOrNull()
        if (sarmal != null && sarmal.data.sha256.isNotBlank()) return sarmal.data
        return runCatching { json.decodeFromString<OfflineModelMeta>(govde) }.getOrNull()
    }

    private fun agdanMetin(url: String): String {
        val istek = Request.Builder()
            .url(url)
            .header("User-Agent", "Durak46-Android/1.0")
            .get()
            .build()
        istemci.newCall(istek).execute().use { yanit ->
            if (!yanit.isSuccessful) error("HTTP ${yanit.code}")
            return yanit.body?.string().orEmpty()
        }
    }

    private fun agdanBayt(url: String, enBuyukBayt: Long): ByteArray {
        val istek = Request.Builder()
            .url(url)
            .header("User-Agent", "Durak46-Android/1.0")
            .get()
            .build()
        istemci.newCall(istek).execute().use { yanit ->
            if (!yanit.isSuccessful) error("HTTP ${yanit.code}")
            val govde = yanit.body ?: return ByteArray(0)
            if (govde.contentLength() > enBuyukBayt) error("Model boyutu sınırı aşıldı")
            val bayt = govde.byteStream().use { it.readBytes() }
            if (bayt.size.toLong() > enBuyukBayt) error("Model boyutu sınırı aşıldı")
            return bayt
        }
    }

    private fun gzipAc(bayt: ByteArray): String? = runCatching {
        GZIPInputStream(ByteArrayInputStream(bayt)).use { giris ->
            val cikis = java.io.ByteArrayOutputStream()
            val tampon = ByteArray(8192)
            var toplam = 0L
            while (true) {
                val okunan = giris.read(tampon)
                if (okunan < 0) break
                toplam += okunan
                if (toplam > EN_BUYUK_ACILMIS_BAYT) error("Açılmış model boyutu sınırı aşıldı")
                cikis.write(tampon, 0, okunan)
            }
            cikis.toString(Charsets.UTF_8.name())
        }
    }.getOrNull()

    private fun sha256Hex(bayt: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bayt)
            .joinToString("") { "%02x".format(it) }
}
