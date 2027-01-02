package com.huseyin.durak46

import android.content.Context
import androidx.annotation.StringRes
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/** WMO weather_code eşlemesi (sınır değerleri testsiz bırakılmaz). */
enum class HavaDurumuTuru {
    ACIK,
    AZ_BULUTLU,
    PARCALI,
    KAPALI,
    SIS,
    CIRPINTI,
    DONUK_CIRPINTI,
    YAGMUR,
    DONUK_YAGMUR,
    KAR,
    SAGANAK,
    KAR_SAGANAGI,
    FIRTINA,
    DOLU_FIRTINA,
    BILINMIYOR,
}

internal fun havaTuru(kod: Int?): HavaDurumuTuru = when (kod) {
    0 -> HavaDurumuTuru.ACIK
    1 -> HavaDurumuTuru.AZ_BULUTLU
    2 -> HavaDurumuTuru.PARCALI
    3 -> HavaDurumuTuru.KAPALI
    45, 48 -> HavaDurumuTuru.SIS
    51, 53, 55 -> HavaDurumuTuru.CIRPINTI
    56, 57 -> HavaDurumuTuru.DONUK_CIRPINTI
    61, 63, 65 -> HavaDurumuTuru.YAGMUR
    66, 67 -> HavaDurumuTuru.DONUK_YAGMUR
    71, 73, 75, 77 -> HavaDurumuTuru.KAR
    80, 81, 82 -> HavaDurumuTuru.SAGANAK
    85, 86 -> HavaDurumuTuru.KAR_SAGANAGI
    95 -> HavaDurumuTuru.FIRTINA
    96, 99 -> HavaDurumuTuru.DOLU_FIRTINA
    else -> HavaDurumuTuru.BILINMIYOR
}

@StringRes
internal fun havaTuruMetinRes(tur: HavaDurumuTuru): Int = when (tur) {
    HavaDurumuTuru.ACIK -> R.string.hava_durum_acik
    HavaDurumuTuru.AZ_BULUTLU -> R.string.hava_durum_az_bulutlu
    HavaDurumuTuru.PARCALI -> R.string.hava_durum_parcali
    HavaDurumuTuru.KAPALI -> R.string.hava_durum_kapali
    HavaDurumuTuru.SIS -> R.string.hava_durum_sis
    HavaDurumuTuru.CIRPINTI -> R.string.hava_durum_cirpinti
    HavaDurumuTuru.DONUK_CIRPINTI -> R.string.hava_durum_donuk_cirpinti
    HavaDurumuTuru.YAGMUR -> R.string.hava_durum_yagmur
    HavaDurumuTuru.DONUK_YAGMUR -> R.string.hava_durum_donuk_yagmur
    HavaDurumuTuru.KAR -> R.string.hava_durum_kar
    HavaDurumuTuru.SAGANAK -> R.string.hava_durum_saganak
    HavaDurumuTuru.KAR_SAGANAGI -> R.string.hava_durum_kar_saganagi
    HavaDurumuTuru.FIRTINA -> R.string.hava_durum_firtina
    HavaDurumuTuru.DOLU_FIRTINA -> R.string.hava_durum_dolu_firtina
    HavaDurumuTuru.BILINMIYOR -> R.string.hava_durum_bilinmiyor
}

internal fun havaTuruSimge(tur: HavaDurumuTuru): String = when (tur) {
    HavaDurumuTuru.ACIK -> "☀️"
    HavaDurumuTuru.AZ_BULUTLU -> "🌤️"
    HavaDurumuTuru.PARCALI -> "⛅"
    HavaDurumuTuru.KAPALI -> "☁️"
    HavaDurumuTuru.SIS -> "🌫️"
    HavaDurumuTuru.CIRPINTI, HavaDurumuTuru.DONUK_CIRPINTI -> "🌦️"
    HavaDurumuTuru.YAGMUR, HavaDurumuTuru.DONUK_YAGMUR -> "🌧️"
    HavaDurumuTuru.KAR -> "🌨️"
    HavaDurumuTuru.SAGANAK -> "🌧️"
    HavaDurumuTuru.KAR_SAGANAGI -> "🌨️"
    HavaDurumuTuru.FIRTINA, HavaDurumuTuru.DOLU_FIRTINA -> "⛈️"
    HavaDurumuTuru.BILINMIYOR -> "❔"
}

@Serializable
data class HavaGun(
    val tarih: String = "",
    val kod: Int? = null,
    val maxC: Double? = null,
    val minC: Double? = null,
    val yagis: Int? = null,
)

@Serializable
data class HavaVerisi(
    val fetchedAtMs: Long = 0L,
    val kayitliKonum: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val gunler: List<HavaGun> = emptyList(),
)

@Serializable
private data class OpenMeteoDaily(
    val time: List<String> = emptyList(),
    val temperature_2m_max: List<Double?> = emptyList(),
    val temperature_2m_min: List<Double?> = emptyList(),
    val weather_code: List<Int?> = emptyList(),
    val precipitation_probability_max: List<Int?> = emptyList(),
)

@Serializable
private data class OpenMeteoYanit(
    val daily: OpenMeteoDaily = OpenMeteoDaily(),
)

/**
 * Open-Meteo forecast yanıtını saf veriye çevirir. Test edilebilir; ağ/Android gerektirmez.
 */
internal fun havaYanitiniCoz(govde: String): HavaVerisi? {
    val json = Json { ignoreUnknownKeys = true; isLenient = true }
    val yanit = runCatching { json.decodeFromString<OpenMeteoYanit>(govde) }.getOrNull() ?: return null
    val d = yanit.daily
    if (d.time.isEmpty()) return null
    val gunler = d.time.indices.map { i ->
        HavaGun(
            tarih = d.time.getOrNull(i).orEmpty(),
            kod = d.weather_code.getOrNull(i),
            maxC = d.temperature_2m_max.getOrNull(i),
            minC = d.temperature_2m_min.getOrNull(i),
            yagis = d.precipitation_probability_max.getOrNull(i),
        )
    }
    return HavaVerisi(
        fetchedAtMs = System.currentTimeMillis(),
        gunler = gunler,
    )
}

internal object DurakHavaDeposu {
    private const val DOSYA_ADI = "weather.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val istemci = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun oku(context: Context): HavaVerisi? {
        val dosya = File(context.applicationContext.cacheDir, DOSYA_ADI)
        if (!dosya.isFile) return null
        return runCatching {
            json.decodeFromString<HavaVerisi>(dosya.readText())
        }.getOrNull()?.takeIf { it.gunler.isNotEmpty() }
    }

    private fun kaydet(context: Context, veri: HavaVerisi): Boolean = runCatching {
        val app = context.applicationContext
        val gecici = File(app.cacheDir, "$DOSYA_ADI.tmp")
        val hedef = File(app.cacheDir, DOSYA_ADI)
        val metin = json.encodeToString(veri)
        gecici.writeText(metin)
        if (!gecici.renameTo(hedef)) {
            hedef.writeText(metin)
            gecici.delete()
        }
        true
    }.getOrDefault(false)

    /** Kayıtlı son konum (DurakKonum) varsa onunla, yoksa şehir merkeziyle 7 günlük tahmin çeker. */
    suspend fun guncelle(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            val sonKonum = KonumDeposu.oku(app)
            val lat = sonKonum?.first ?: KonumSonucu.MERKEZ_LAT
            val lng = sonKonum?.second ?: KonumSonucu.MERKEZ_LNG
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lng" +
                "&daily=temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max" +
                "&timezone=Europe%2FIstanbul&forecast_days=7"
            val istek = Request.Builder()
                .url(url)
                .header("User-Agent", "Durak46-Android/1.0")
                .get()
                .build()
            val govde = istemci.newCall(istek).execute().use { yanit ->
                if (!yanit.isSuccessful) return@withContext false
                yanit.body?.string().orEmpty()
            }
            val ham = havaYanitiniCoz(govde) ?: return@withContext false
            val veri = ham.copy(
                fetchedAtMs = System.currentTimeMillis(),
                kayitliKonum = sonKonum != null,
                latitude = lat,
                longitude = lng,
            )
            kaydet(app, veri)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
    }
}

/** Pazar 04:00'a ilk gecikme + 7 gün periyot; ortak hava + offline model meta işi. */
internal object DurakHavaYonetici {
    private const val PERIYODIK_AD = "durak46_haftalik_bakim_v2"
    /** Flex ile planlanan eski iş; ilk çalışması bir hafta kayıyordu. */
    private const val ESKI_PERIYODIK_AD = "durak46_haftalik_bakim"
    private const val TEK_AD = "durak46_hava_tek"

    fun periyodikPlanla(context: Context) {
        val app = context.applicationContext
        val havaOto = AyarlarDeposu.havaOto(app)
        val offlineOto = AyarlarDeposu.cevrimdisiOto(app)
        val wm = WorkManager.getInstance(app)
        wm.cancelUniqueWork(ESKI_PERIYODIK_AD)
        if (!havaOto && !offlineOto) {
            wm.cancelUniqueWork(PERIYODIK_AD)
            return
        }
        val istek = PeriodicWorkRequestBuilder<DurakHavaYenileWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(pazar0400KalanMs(System.currentTimeMillis()), TimeUnit.MILLISECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        wm.enqueueUniquePeriodicWork(PERIYODIK_AD, ExistingPeriodicWorkPolicy.KEEP, istek)
    }

    fun manuelHavaYenile(context: Context): java.util.UUID {
        val app = context.applicationContext
        val istek = OneTimeWorkRequestBuilder<DurakHavaYenileWorker>()
            .setInputData(workDataOf(DurakHavaYenileWorker.GIRDI_MANUEL to true))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(TEK_AD, ExistingWorkPolicy.REPLACE, istek)
        return istek.id
    }

    suspend fun manuelSonucBekle(context: Context, id: java.util.UUID): Boolean {
        val wm = WorkManager.getInstance(context.applicationContext)
        while (true) {
            val info = withContext(Dispatchers.IO) { runCatching { wm.getWorkInfoById(id).get() }.getOrNull() }
                ?: return false
            when (info.state) {
                androidx.work.WorkInfo.State.SUCCEEDED -> return true
                androidx.work.WorkInfo.State.FAILED,
                androidx.work.WorkInfo.State.CANCELLED -> return false
                else -> delay(300)
            }
        }
    }
}

class DurakHavaYenileWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val manuel = inputData.getBoolean(GIRDI_MANUEL, false)
        return try {
            val app = applicationContext
            if (manuel) {
                val basarili = DurakHavaDeposu.guncelle(app)
                if (basarili) Result.success() else Result.failure()
            } else {
                if (AyarlarDeposu.havaOto(app)) {
                    runCatching { DurakHavaDeposu.guncelle(app) }
                }
                if (AyarlarDeposu.cevrimdisiOto(app)) {
                    runCatching { OfflineModelDeposu.guncelle(app) }
                }
                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            if (manuel) Result.failure() else Result.success()
        }
    }

    companion object {
        const val GIRDI_MANUEL = "manuel"
    }
}
