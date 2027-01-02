package com.huseyin.durak46

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Call
import okhttp3.CertificatePinner
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * API aynı kimlik/kod alanını bazen JSON sayısı (123), bazen dize ("123") olarak dönebiliyor.
 * Tür farkı yüzünden tüm yanıtın çökmesini önlemek için her iki biçimi de String'e normalize eder.
 * Null boş dizeye çevrilir; nesne/dizi gibi ilkel olmayan değerler hata verir.
 */
object EsnekDizeSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.huseyin.durak46.EsnekDize", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonCozucu = decoder as? JsonDecoder ?: return decoder.decodeString()
        return when (val eleman = jsonCozucu.decodeJsonElement()) {
            is JsonPrimitive -> eleman.contentOrNull.orEmpty()
            else -> throw SerializationException(
                "Beklenen ilkel değer, gelen: ${eleman::class.simpleName}",
            )
        }
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

@Serializable
data class ApiMeta(
    val source: String = "",
    @SerialName("fetched_at") val fetchedAt: String = "",
    val cached: Boolean = false,
)

/** Veri + sunucu meta bilgisi (fetched_at / cached). */
data class ApiSonuc<T>(
    val data: T,
    val meta: ApiMeta = ApiMeta(),
)

@Serializable
data class NearbyData(
    val nearestStops: List<NearbyStop> = emptyList(),
)

@Serializable
data class NearbyWrapper(
    val data: NearbyData = NearbyData(),
    val meta: ApiMeta = ApiMeta(),
)

@Serializable
data class NearbyStop(
    @Serializable(with = EsnekDizeSerializer::class) val busStopId: String = "",
    @Serializable(with = EsnekDizeSerializer::class) val busStopCode: String = "",
    val busStopName: String = "",
    val distance: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

@Serializable
data class BusLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

@Serializable
data class ApproachingBus(
    val busCode: String = "",
    val busName: String = "",
    val plate: String = "",
    @Serializable(with = EsnekDizeSerializer::class) val lineId: String = "",
    val nextStopName: String = "",
    val previousStopName: String = "",
    @SerialName("remaining_time") val remainingTime: String = "",
    @SerialName("remaining_distance") val remainingDistance: String = "",
    /** Saniye cinsinden hedef durağa kalan süre (canlı yanıtta doğrulandı). */
    val timeToStop: Int = 0,
    val directionAngle: Int = 0,
    val busLocation: BusLocation? = null,
    val dataType: Int = 0,
    // Canlı JSON'da gelen "distanceToStop" (metre) alanı; önceden sessizce düşüyordu.
    val distanceToStop: Int = 0,
)

@Serializable
data class StopDetailData(
    val buses: List<ApproachingBus> = emptyList(),
)

@Serializable
data class StopDetailWrapper(
    val data: StopDetailData = StopDetailData(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Arama ---

@Serializable
data class LineSummary(
    val code: String = "",
    val id: Int = 0,
    val direction: Int = 0,
    val directionName: String = "",
    val name: String = "",
    val lineType: String = "",
)

@Serializable
data class SearchStop(
    @Serializable(with = EsnekDizeSerializer::class) val id: String = "",
    val stopCode: String = "",
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String = "",
)

@Serializable
data class SearchData(
    val busLines: List<LineSummary> = emptyList(),
    val busStops: List<SearchStop> = emptyList(),
    val adress: String? = null,
)

@Serializable
data class SearchWrapper(
    val data: SearchData = SearchData(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Hat durakları ---

@Serializable
data class LineStopLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

@Serializable
data class LineStop(
    @Serializable(with = EsnekDizeSerializer::class) val id: String = "",
    val code: String = "",
    val name: String = "",
    val directionDescription: String? = null,
    val location: LineStopLocation = LineStopLocation(),
    val sequenceNo: Int = 0,
)

@Serializable
data class LineStopsData(
    val lineStops: List<LineStop> = emptyList(),
)

@Serializable
data class LineStopsWrapper(
    val data: LineStopsData = LineStopsData(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Hat üzerindeki canlı araçlar (ApproachingBus'tan farklı şekil) ---

@Serializable
data class Vehicle(
    val plate: String = "",
    val busNo: String = "",
    val directionAngle: Int = 0,
    val location: LineStopLocation? = null,
    @Serializable(with = EsnekDizeSerializer::class) val nextStopId: String = "",
    val nextStopName: String = "",
    @Serializable(with = EsnekDizeSerializer::class) val previousStopId: String = "",
    val previousStopName: String = "",
    val speed: Double = 0.0,
    val timeToNearestStop: Int = 0,
    /** Aracın çekildiği hat kodu; yanıt gövdesinde yoksa çağıran hat bağlamından doldurur. */
    val lineCode: String = "",
)

@Serializable
data class LineVehiclesWrapper(
    val data: List<Vehicle> = emptyList(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Sefer saatleri ---

@Serializable
data class LineSchedules(
    val WORKDAY: List<String> = emptyList(),
    val SATURDAY: List<String> = emptyList(),
    val SUNDAY: List<String> = emptyList(),
)

@Serializable
data class TimetableEntry(
    val lineSchedules: LineSchedules = LineSchedules(),
    val routeCode: String = "",
    val routeName: String = "",
    val routeType: Int = 0,
)

@Serializable
data class TimetableData(
    val timeTable: List<TimetableEntry> = emptyList(),
)

@Serializable
data class TimetableWrapper(
    val data: TimetableData = TimetableData(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Harita: sınır içi duraklar ---

/** /v1/stops/in-bounds: data.busStops[{busStopId, busStopCode, name, county, location{latitude,longitude}}] */
@Serializable
data class InBoundsStop(
    val busStopId: String = "",
    val busStopCode: String = "",
    val county: String = "",
    val name: String = "",
    val location: BusLocation = BusLocation(),
)

@Serializable
data class InBoundsData(
    val busStops: List<InBoundsStop> = emptyList(),
)

@Serializable
data class InBoundsWrapper(
    val data: InBoundsData = InBoundsData(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Hat şekli: elle GeoJSON modeli (coordinate sırası GeoJSON standardı: [lng, lat]) ---

@Serializable
data class GeoJsonGeometry(
    val type: String = "",
    val coordinates: JsonElement? = null,
)

@Serializable
data class GeoJsonFeature(
    val type: String = "",
    val geometry: GeoJsonGeometry? = null,
)

@Serializable
data class LineCoordinate(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

/** data bir GeoJSON Feature/FeatureCollection ya da format'sız {lineCoordinates} olabilir. */
@Serializable
data class GeoJsonData(
    val type: String = "",
    val geometry: GeoJsonGeometry? = null,
    val features: List<GeoJsonFeature> = emptyList(),
    val lineCoordinates: List<LineCoordinate> = emptyList(),
)

@Serializable
data class GeoJsonWrapper(
    val data: GeoJsonData = GeoJsonData(),
    val meta: ApiMeta = ApiMeta(),
)

data class ShapePoint(
    val latitude: Double,
    val longitude: Double,
)

// --- Duyurular (canlı şekil 2026-12-26: data.Data[] PascalCase + data.Error + meta) ---

@Serializable
data class DuyuruApiHatasi(
    @SerialName("Code") val code: Int = 0,
    @SerialName("Detail") val detail: String = "",
    @SerialName("Message") val message: String = "",
)

@Serializable
data class Duyuru(
    @SerialName("Id") val id: Int = 0,
    @SerialName("Title") val title: String = "",
    @SerialName("Desc") val desc: String = "",
    @SerialName("LastUpdated") val lastUpdated: String = "",
    @SerialName("Url") val url: String? = null,
    @SerialName("File") val file: String? = null,
)

@Serializable
data class DuyuruVerisi(
    @SerialName("Data") val items: List<Duyuru> = emptyList(),
    @SerialName("Error") val error: DuyuruApiHatasi? = null,
)

@Serializable
data class DuyuruWrapper(
    val data: DuyuruVerisi = DuyuruVerisi(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Nasıl giderim: journey-points (canlı şekil: data.GetJourneyPointResult.Data[] PascalCase) ---

@Serializable
data class YolNoktasi(
    @SerialName("Id") val id: Int = 0,
    @SerialName("Code") val code: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Lat") val lat: Double = 0.0,
    @SerialName("Lng") val lng: Double = 0.0,
    @SerialName("Lines") val lines: List<String> = emptyList(),
)

@Serializable
data class YolNoktasiVerisi(
    @SerialName("Data") val items: List<YolNoktasi> = emptyList(),
    @SerialName("Error") val error: DuyuruApiHatasi? = null,
)

@Serializable
data class YolNoktasiSonucu(
    @SerialName("GetJourneyPointResult") val sonuc: YolNoktasiVerisi = YolNoktasiVerisi(),
)

@Serializable
data class YolNoktasiWrapper(
    val data: YolNoktasiSonucu = YolNoktasiSonucu(),
    val meta: ApiMeta = ApiMeta(),
)

// --- Nasıl giderim: journeys (canlı şekil: data.data[] + data.error küçük harf + meta) ---

@Serializable
data class YolDurak(
    val code: String = "",
    val display: String = "",
    val id: Int = 0,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val name: String = "",
)

@Serializable
data class YolHatti(
    val code: String = "",
    val name: String = "",
    val type: Int = 0,
    val stationCount: Int = 0,
)

@Serializable
data class YolBacagi(
    @SerialName("AT") val arrivalTime: String = "",
    @SerialName("DT") val departureTime: String = "",
    @SerialName("Distance") val distance: Int = 0,
    @SerialName("Duration") val duration: Int = 0,
    @SerialName("FS") val fromStop: YolDurak = YolDurak(),
    @SerialName("TS") val toStop: YolDurak = YolDurak(),
    @SerialName("Line") val line: YolHatti = YolHatti(),
)

@Serializable
data class YolAlternatifi(
    @SerialName("Distance") val distance: Int = 0,
    @SerialName("Duration") val duration: Int = 0,
    @SerialName("Lags") val legs: List<YolBacagi> = emptyList(),
    @SerialName("Price") val price: Double = 0.0,
    @SerialName("Reduced") val reduced: Double = 0.0,
    @SerialName("Student") val student: Double = 0.0,
    @SerialName("Waiting") val waiting: Int = 0,
    @SerialName("WalkingDistance") val walkingDistance: Int = 0,
)

@Serializable
data class YolHatasi(
    val code: Int = 0,
    val detail: String = "",
    val message: String = "",
)

@Serializable
data class YolVerisi(
    @SerialName("data") val items: List<YolAlternatifi> = emptyList(),
    @SerialName("error") val error: YolHatasi? = null,
)

@Serializable
data class YolWrapper(
    val data: YolVerisi = YolVerisi(),
    val meta: ApiMeta = ApiMeta(),
)

/**
 * API hata zarfı: {code:0, message:"", detail:""} hata sayılmaz.
 * Yalnızca code != 0 veya mesaj/detail doluysa gerçek hatadır.
 */
internal fun yolHatasiGecerliMi(hata: YolHatasi?): Boolean {
    if (hata == null) return false
    return hata.code != 0 || hata.message.isNotBlank() || hata.detail.isNotBlank()
}

/** journeys sonucu: alternatifler + API'nin data.error alanı (varsa). */
data class YolSonucu(
    val alternatifler: List<YolAlternatifi> = emptyList(),
    val hata: YolHatasi? = null,
) {
    /** Boş {code:0} zarfını yok sayan ortak hata kontrolü. */
    val hataVar: Boolean
        get() = yolHatasiGecerliMi(hata)

    /** API hata mesajı; message boşsa detail'e düşer, o da boşsa boş dize. */
    val hataMesaji: String
        get() = hata?.message?.trim().orEmpty().ifEmpty { hata?.detail?.trim().orEmpty() }
}

internal const val YOL_YURUME_ILK = 1500
internal const val YOL_YURUME_YEDEK = 3000
internal const val YOL_BEKLEME_DK = 20

internal data class YolZamani(val day: Int, val hour: Int, val minute: Int)

private val ISTANBUL_BOLGESI: ZoneId = ZoneId.of("Europe/Istanbul")

/**
 * Epoch ms → Europe/Istanbul gün/saat/dakika. Cihaz saat diliminden bağımsız.
 * API sözleşmesi: day 0 Pazar, 1 Pazartesi … 6 Cumartesi.
 */
internal fun yolZamani(epochMs: Long, bolge: ZoneId = ISTANBUL_BOLGESI): YolZamani {
    val dt = Instant.ofEpochMilli(epochMs).atZone(bolge)
    return YolZamani(
        day = dt.dayOfWeek.value % 7,
        hour = dt.hour,
        minute = dt.minute,
    )
}

/** journeys URL'ini saf olarak kurar (tüm sorgu parametreleri dahil). */
internal fun yolculukUrl(
    baseUrl: String,
    fromStopId: Int,
    toStopId: Int,
    walkingMeters: Int,
    waitingMinutes: Int,
    zaman: YolZamani,
): String = baseUrl.toHttpUrl().newBuilder()
    .addPathSegments("v1/journeys")
    .addQueryParameter("from_stop_id", fromStopId.toString())
    .addQueryParameter("to_stop_id", toStopId.toString())
    .addQueryParameter("walking_meters", walkingMeters.toString())
    .addQueryParameter("waiting_minutes", waitingMinutes.toString())
    .addQueryParameter("day", zaman.day.toString())
    .addQueryParameter("hour", zaman.hour.toString())
    .addQueryParameter("minute", zaman.minute.toString())
    .build()
    .toString()

/** Birincil 1500 m boş döndüyse (ve geçerli hata yoksa) 3000 m tekrarı yapılır. */
internal fun yolRetryGerekliMi(sonuc: YolSonucu): Boolean =
    !sonuc.hataVar && sonuc.alternatifler.isEmpty()

/** Başlangıç/varış hat listelerindeki ilk ortak hat kodu (ham gösterim; yoksa null). */
internal fun ortakHatKodu(baslangic: List<String>, varis: List<String>): String? {
    val hedef = varis.map { hatKoduNormalle(it) }.filter { it.isNotEmpty() }.toSet()
    if (hedef.isEmpty()) return null
    return baslangic.firstOrNull {
        val norm = hatKoduNormalle(it)
        norm.isNotEmpty() && norm in hedef
    }?.trim()
}

/**
 * HTTP 2xx dışı yanıtlar için özel hata: HTTP kodu + sunucunun Retry-After değeri (saniye).
 */
class DurakHttpException(
    val httpCode: Int,
    val retryAfterSeconds: Long?,
    message: String,
) : IOException(message)

/**
 * mithrixa.com/ulasim-api istemcisi (anahtarsız halka açık proxy).
 * Tüm uçlar Cache-Control: no-store döndürdüğü için OkHttp disk cache kullanılmaz;
 * bunun yerine URL anahtarlı uygulama-içi bellek cache (TTL kategorileri) ve
 * canlı/statik son-veri dosyaları (cacheDir/lastgood) kullanılır.
 * Canlı araç uçları (stopDetail, lineVehicles) 15 sn'den sık sorgulanmaz; çağrı tarafı bunu uygular.
 *
 * Uygulama başına tek örnek MainActivity'de üretilir; OkHttp bağlantı havuzu paylaşılır.
 */
class DurakApi(context: Context) {
    private val appContext = context.applicationContext

    // Bağlantı süresi 10 sn; canlı uçlarda çağrı 15 sn, diğer uçlarda 20 sn (parametrik politika).
    private val dispatcher = Dispatcher().apply {
        maxRequestsPerHost = 4
    }
    private val httpIstemcisi = OkHttpClient.Builder()
        .dispatcher(dispatcher)
        // TLS pinning: mithrixa.com ara sertifikası (Let's Encrypt YE1/YE2) SPKI SHA-256.
        // 2027-01-01: sunucu ara sertifikası YE2 -> YE1 olarak döndü; YE1 pini eklendi (YE2 geriye dönük).
        .certificatePinner(
            CertificatePinner.Builder()
                .add("mithrixa.com", "sha256/brzvtCELCIZUo4sD/qPX0ccRtPsd3DY6RfmxpOU9oB4=")
                .add("mithrixa.com", "sha256/s/tdAOmUzd8syaTuqfgGvFcn6DzA5Cmb+Vby1ST+U3Y=")
                .build()
        )
        .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(STATIK_CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .callTimeout(STATIK_CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()
    private val canliHttpIstemcisi = httpIstemcisi.newBuilder()
        .readTimeout(CANLI_CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .callTimeout(CANLI_CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val diskJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // URL anahtarlı LRU bellek cache (TTL'li; canlı uçlarda TTL=0 olduğu için kullanılmaz).
    private data class BellekKaydi(val govde: String, val gecerlilikMs: Long)
    private val bellekKilidi = Any()
    private val bellek = object : LinkedHashMap<String, BellekKaydi>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BellekKaydi>?): Boolean =
            size > BELLEK_KAPASITE
    }

    // Eşzamanlı aynı URL istekleri: çağıranın iptali paylaşılan ağı iptal etmez (bağımsız kapsam).
    private val apiKapsami = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ucusanIstekler = ConcurrentHashMap<String, Deferred<String>>()

    private val sonVeriKlasoru = File(appContext.cacheDir, "lastgood")

    @Serializable
    private data class SonVeriKaydi(
        val kaydedildiMs: Long,
        val govde: String,
    )

    private enum class OnbellekPolitikasi(
        val ttlMs: Long,
        val diskSonVeri: Boolean,
        val canliZamanAsimi: Boolean,
    ) {
        /** lineShape / timetables: 24 saat bellek cache. */
        STATIK(TTL_24_SAAT, diskSonVeri = false, canliZamanAsimi = false),

        /** lineStops: 24 saat bellek cache + son başarılı yanıt diskte (çevrimdışı yerel rota için). */
        HAT_DURAK(TTL_24_SAAT, diskSonVeri = true, canliZamanAsimi = false),

        /** search / journey-points: 5 dk bellek cache. */
        ARAMA(TTL_5_DAKIKA, diskSonVeri = false, canliZamanAsimi = false),

        /** announcements: 5 dk bellek cache. */
        DUYURU(TTL_5_DAKIKA, diskSonVeri = false, canliZamanAsimi = false),

        /** nearby: 15 sn bellek cache (canlı polling aralığıyla uyumlu) + son başarılı veri diskte. */
        YAKIN(TTL_15_SN, diskSonVeri = true, canliZamanAsimi = false),

        /** in-bounds: 60 sn bellek cache (bbox URL'leri çok çeşitlenmesin diye disk yok). */
        SINIR_ICI(TTL_60_SN, diskSonVeri = false, canliZamanAsimi = false),

        /** stopDetail / lineVehicles: her tur ağa gider; son başarılı yanıt diskte fallback. */
        CANLI(0L, diskSonVeri = true, canliZamanAsimi = true),

        /** journeys: 2 dk bellek cache; disk yedeği yalnız geçerli çözüm sonrası elle yazılır. */
        YOLCULUK(TTL_2_DAKIKA, diskSonVeri = false, canliZamanAsimi = false),

        /** journeys taze poll / "Kaçırdım": bellek cache atlanır, disk yedeği elle yazılır. */
        YOLCULUK_TAZE(0L, diskSonVeri = false, canliZamanAsimi = false),

        /** healthz: yalnız Ayarlar'daki tek seferlik sağlık kontrolü; cache/disk yok. */
        AG(0L, diskSonVeri = false, canliZamanAsimi = false),
    }

    private fun bellektenAl(anahtar: String): String? = synchronized(bellekKilidi) {
        val kayit = bellek[anahtar] ?: return null
        if (SystemClock.elapsedRealtime() > kayit.gecerlilikMs) {
            bellek.remove(anahtar)
            null
        } else {
            kayit.govde
        }
    }

    private fun bellegeKoy(anahtar: String, govde: String, ttlMs: Long) {
        if (ttlMs <= 0L) return
        synchronized(bellekKilidi) {
            bellek[anahtar] = BellekKaydi(govde, SystemClock.elapsedRealtime() + ttlMs)
        }
    }

    /**
     * Uygulama-içi cache + eşzamanlı istek tekilleştirme (in-flight dedupe).
     * - TTL'li politikalarda önce bellek cache'e bakar; taze veri varsa ağa çıkmaz.
     * - Aynı URL için tek paylaşılan Deferred ağı yürütür; çağıran iptal olursa yalnız kendi
     *   await'i iptal olur, paylaşılan istek diğer çağıranlar için devam eder.
     * - Losing Deferred LAZY başlatılmadan iptal edilir; kazanan tamamlanınca map'ten yalnız
     *   kendi referansı silinir (remove(anahtar, deferred)).
     */
    private suspend fun getJson(url: String, politika: OnbellekPolitikasi): String {
        if (politika.ttlMs > 0L) {
            bellektenAl(url)?.let { return it }
        }
        ucusanIstekler[url]?.let { return it.await() }

        val yeni = apiKapsami.async(start = CoroutineStart.LAZY) {
            // Önceki istek biz map'e koyarken tamamlanıp cache'i doldurmuş olabilir.
            if (politika.ttlMs > 0L) {
                bellektenAl(url)?.let { return@async it }
            }
            val govde = agdanAl(url, politika)
            if (politika.ttlMs > 0L) bellegeKoy(url, govde, politika.ttlMs)
            if (politika.diskSonVeri) sonVeriKaydet(url, govde)
            govde
        }
        val yaris = ucusanIstekler.putIfAbsent(url, yeni)
        if (yaris != null) {
            yeni.cancel()
            return yaris.await()
        }
        yeni.invokeOnCompletion { ucusanIstekler.remove(url, yeni) }
        yeni.start()
        return yeni.await()
    }

    private suspend fun agdanAl(url: String, politika: OnbellekPolitikasi): String =
        suspendCancellableCoroutine { cont ->
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Durak46-Android/1.0")
                .get()
                .build()
            val istemci = if (politika.canliZamanAsimi) canliHttpIstemcisi else httpIstemcisi
            val call = istemci.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    val sonuc = runCatching {
                        response.use { res ->
                            if (res.isSuccessful) {
                                res.body?.string().orEmpty()
                            } else {
                                throw DurakHttpException(
                                    httpCode = res.code,
                                    retryAfterSeconds = retryAfterSaniye(res.header("Retry-After")),
                                    message = "HTTP ${res.code}: $url",
                                )
                            }
                        }
                    }
                    if (!cont.isActive) return
                    sonuc.fold(
                        onSuccess = { cont.resume(it) },
                        onFailure = { e ->
                            if (e is kotlinx.coroutines.CancellationException) {
                                cont.cancel(e)
                            } else {
                                cont.resumeWithException(e)
                            }
                        },
                    )
                }
            })
        }

    // --- Son başarılı yanıt dosyaları (cacheDir/lastgood/<sha256>.json) ---

    private fun sonVeriDosyasi(url: String): File {
        val ozet = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
        val ad = ozet.joinToString("") { "%02x".format(it) } + ".json"
        return File(sonVeriKlasoru, ad)
    }

    private fun sonVeriKaydet(url: String, govde: String) {
        runCatching {
            if (!sonVeriKlasoru.isDirectory && !sonVeriKlasoru.mkdirs()) return
            val dosya = sonVeriDosyasi(url)
            val gecici = File(sonVeriKlasoru, dosya.name + ".tmp")
            gecici.writeText(diskJson.encodeToString(SonVeriKaydi(System.currentTimeMillis(), govde)))
            if (!gecici.renameTo(dosya)) {
                dosya.writeText(gecici.readText())
                gecici.delete()
            }
            sonVeriKirp()
        }
    }

    private fun sonVeriKirp() {
        val dosyalar = sonVeriKlasoru.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
        if (dosyalar.size <= SON_VERI_MAKS_DOSYA) return
        dosyalar.sortedBy { it.lastModified() }
            .take(dosyalar.size - SON_VERI_MAKS_DOSYA)
            .forEach { it.delete() }
    }

    private suspend fun sonVeriOku(url: String): SonVeriKaydi? = withContext(Dispatchers.IO) {
        runCatching {
            val dosya = sonVeriDosyasi(url)
            if (!dosya.isFile) return@runCatching null
            val kayit = diskJson.decodeFromString<SonVeriKaydi>(dosya.readText())
            if (kayit.govde.isBlank()) null else kayit
        }.getOrNull()
    }

    // Snapshot zamanı = verinin son başarılı alındığı an (lastgood dosyası yazım zamanı);
    // böylece "Bayat veri • son güncelleme ..." etiketi gerçek veri yaşını gösterir.
    private fun snapshotMeta(meta: ApiMeta, kaydedildiMs: Long): ApiMeta = meta.copy(
        cached = true,
        fetchedAt = Instant.ofEpochMilli(kaydedildiMs).toString(),
    )

    private fun nearbyUrl(latitude: Double, longitude: Double): String =
        BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/stops/nearby")
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .build()
            .toString()

    private fun stopDetailUrl(stopId: String): String =
        BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/stops")
            .addPathSegment(stopId.trim())
            .build()
            .toString()

    private fun lineVehiclesUrl(lineId: Int, direction: Int): String =
        BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/lines")
            .addPathSegment(lineId.toString())
            .addPathSegment("vehicles")
            .addQueryParameter("direction", direction.toString())
            .build()
            .toString()

    private fun nearbyDuraklari(data: NearbyData): List<NearbyStop> =
        data.nearestStops
            .map { it.copy(busStopId = it.busStopId.trim(), busStopCode = it.busStopCode.trim()) }
            .filter { it.busStopId.isNotBlank() }
            .distinctBy { it.busStopId }
            .sortedBy { it.distance }

    private fun stopDetailBuslari(data: StopDetailData): List<ApproachingBus> {
        val gorulenAnahtarlar = HashSet<String>()
        return data.buses.filter {
            gorulenAnahtarlar.add("${it.plate.trim()}|${it.lineId.trim()}")
        }
    }

    suspend fun nearbyStops(latitude: Double, longitude: Double): ApiSonuc<List<NearbyStop>> {
        val body = getJson(nearbyUrl(latitude, longitude), OnbellekPolitikasi.YAKIN)
        val ham = json.decodeFromString<NearbyWrapper>(body)
        return ApiSonuc(nearbyDuraklari(ham.data), ham.meta)
    }

    /** Liste açılışında gösterilecek son başarılı nearby yanıtı (yoksa null). */
    suspend fun nearbySnapshot(latitude: Double, longitude: Double): ApiSonuc<List<NearbyStop>>? {
        val son = sonVeriOku(nearbyUrl(latitude, longitude)) ?: return null
        return runCatching {
            val ham = json.decodeFromString<NearbyWrapper>(son.govde)
            ApiSonuc(nearbyDuraklari(ham.data), snapshotMeta(ham.meta, son.kaydedildiMs))
        }.getOrNull()
    }

    suspend fun stopDetail(stopId: String): ApiSonuc<List<ApproachingBus>> {
        val body = getJson(stopDetailUrl(stopId), OnbellekPolitikasi.CANLI)
        val ham = json.decodeFromString<StopDetailWrapper>(body)
        return ApiSonuc(stopDetailBuslari(ham.data), ham.meta)
    }

    /** DurakDetay açılışında gösterilecek son başarılı canlı yanıt (yoksa null). */
    suspend fun stopDetailSnapshot(stopId: String): ApiSonuc<List<ApproachingBus>>? {
        val son = sonVeriOku(stopDetailUrl(stopId)) ?: return null
        return runCatching {
            val ham = json.decodeFromString<StopDetailWrapper>(son.govde)
            ApiSonuc(stopDetailBuslari(ham.data), snapshotMeta(ham.meta, son.kaydedildiMs))
        }.getOrNull()
    }

    suspend fun search(q: String): ApiSonuc<SearchData> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/search")
            .addQueryParameter("q", q)
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.ARAMA)
        val ham = json.decodeFromString<SearchWrapper>(body)
        val temiz = ham.data.copy(
            busLines = ham.data.busLines.filter { it.id != 0 }.distinctBy { it.id },
            busStops = ham.data.busStops
                .map { it.copy(id = it.id.trim(), stopCode = it.stopCode.trim()) }
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id },
        )
        return ApiSonuc(temiz, ham.meta)
    }

    suspend fun announcements(): ApiSonuc<List<Duyuru>> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/announcements")
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.DUYURU)
        val ham = json.decodeFromString<DuyuruWrapper>(body)
        val duyurular = ham.data.items
            .filter { it.id != 0 }
            .distinctBy { it.id }
        return ApiSonuc(duyurular, ham.meta)
    }

    suspend fun journeyPoints(q: String): ApiSonuc<List<YolNoktasi>> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/journey-points")
            .addQueryParameter("q", q)
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.ARAMA)
        val ham = json.decodeFromString<YolNoktasiWrapper>(body)
        val noktalar = ham.data.sonuc.items
            .filter { it.id != 0 && (it.name.isNotBlank() || it.code.isNotBlank()) }
            .distinctBy { it.id }
        return ApiSonuc(noktalar, ham.meta)
    }

    /** Çevrimdışı yedek anahtarı: zaman parametrelerinden bağımsız, durak + yürüme mesafesi. */
    private fun yolculukSnapshotUrl(fromStopId: Int, toStopId: Int, walkingMeters: Int): String =
        BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/journeys")
            .addQueryParameter("from_stop_id", fromStopId.toString())
            .addQueryParameter("to_stop_id", toStopId.toString())
            .addQueryParameter("walking_meters", walkingMeters.toString())
            .build()
            .toString()

    /**
     * API sağlık kontrolü: mevcut /healthz ucu (yeni uç uydurulmadı). Tek seferlik çağrı;
     * polling yapılmaz. 2xx dışı/ağ hatası false döner.
     */
    suspend fun healthzDurumu(): Boolean = try {
        getJson("$BASE_URL/healthz", OnbellekPolitikasi.AG)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        false
    }

    /** cacheDir/lastgood altındaki en yeni başarılı yanıt dosyasının yazım zamanı (ms). */
    suspend fun sonBasariliVeriMs(): Long? = withContext(Dispatchers.IO) {
        runCatching {
            sonVeriKlasoru
                .listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.maxOfOrNull { it.lastModified() }
                ?.takeIf { it > 0L }
        }.getOrNull()
    }

    /**
     * journeys çağrısı: from/to + walking_meters + waiting_minutes + Istanbul gün/saat/dakika.
     * 502/HTML gibi çözülemeyen gövde IOException'a çevrilir (UI çökmeden yakalar).
     */
    suspend fun journeys(
        fromStopId: Int,
        toStopId: Int,
        walkingMeters: Int = YOL_YURUME_ILK,
        taze: Boolean = false,
        simdiMs: Long = System.currentTimeMillis(),
    ): ApiSonuc<YolSonucu> {
        val url = yolculukUrl(
            baseUrl = BASE_URL,
            fromStopId = fromStopId,
            toStopId = toStopId,
            walkingMeters = walkingMeters,
            waitingMinutes = YOL_BEKLEME_DK,
            zaman = yolZamani(simdiMs),
        )
        val politika = if (taze) OnbellekPolitikasi.YOLCULUK_TAZE else OnbellekPolitikasi.YOLCULUK
        val body = getJson(url, politika)
        val ham = try {
            YOL_JSON.decodeFromString<YolWrapper>(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IOException("journeys yanıtı çözülemedi", e)
        }
        val sonuc = YolSonucu(ham.data.items, yolHatasiNormalize(ham.data.error))
        if (!sonuc.hataVar) {
            val anahtar = yolculukSnapshotUrl(fromStopId, toStopId, walkingMeters)
            withContext(Dispatchers.IO) { sonVeriKaydet(anahtar, body) }
        }
        return ApiSonuc(sonuc, ham.meta)
    }

    /** Birincil 1500 m; yalnızca geçerli hata yok ve alternatif listesi boşsa 3000 m ile bir kez tekrar. */
    suspend fun journeysRetry(
        fromStopId: Int,
        toStopId: Int,
        taze: Boolean = false,
    ): ApiSonuc<YolSonucu> {
        val ilk = journeys(fromStopId, toStopId, YOL_YURUME_ILK, taze)
        if (!yolRetryGerekliMi(ilk.data)) return ilk
        return journeys(fromStopId, toStopId, YOL_YURUME_YEDEK, taze)
    }

    /** Çevrimdışı yedek: son başarılı journeys yanıtı (yoksa null). */
    suspend fun journeySnapshot(
        fromStopId: Int,
        toStopId: Int,
        walkingMeters: Int = YOL_YURUME_ILK,
    ): ApiSonuc<YolSonucu>? {
        val son = sonVeriOku(yolculukSnapshotUrl(fromStopId, toStopId, walkingMeters)) ?: return null
        return runCatching {
            val ham = YOL_JSON.decodeFromString<YolWrapper>(son.govde)
            ApiSonuc(
                YolSonucu(ham.data.items, yolHatasiNormalize(ham.data.error)),
                snapshotMeta(ham.meta, son.kaydedildiMs),
            )
        }.getOrNull()
    }

    private fun lineStopsUrl(lineId: Int, direction: Int): String =
        BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/lines")
            .addPathSegment(lineId.toString())
            .addPathSegment("stops")
            .addQueryParameter("direction", direction.toString())
            .build()
            .toString()

    private fun lineStopsTemizle(ham: List<LineStop>): List<LineStop> =
        ham.map { it.copy(id = it.id.trim(), code = it.code.trim()) }
            .filter { it.id.isNotBlank() }
            .distinctBy { it.id }
            .sortedBy { it.sequenceNo }

    suspend fun lineStops(lineId: Int, direction: Int): ApiSonuc<List<LineStop>> {
        val body = getJson(lineStopsUrl(lineId, direction), OnbellekPolitikasi.HAT_DURAK)
        val ham = json.decodeFromString<LineStopsWrapper>(body)
        return ApiSonuc(lineStopsTemizle(ham.data.lineStops), ham.meta)
    }

    /** Son başarılı lineStops yanıtı diskten (yoksa null); yerel rota fallback'i için. */
    suspend fun lineStopsSnapshot(lineId: Int, direction: Int): ApiSonuc<List<LineStop>>? {
        val son = sonVeriOku(lineStopsUrl(lineId, direction)) ?: return null
        return runCatching {
            val ham = json.decodeFromString<LineStopsWrapper>(son.govde)
            ApiSonuc(lineStopsTemizle(ham.data.lineStops), snapshotMeta(ham.meta, son.kaydedildiMs))
        }.getOrNull()
    }

    suspend fun lineVehicles(lineId: Int, direction: Int): ApiSonuc<List<Vehicle>> {
        val body = getJson(lineVehiclesUrl(lineId, direction), OnbellekPolitikasi.CANLI)
        val ham = json.decodeFromString<LineVehiclesWrapper>(body)
        return ApiSonuc(ham.data, ham.meta)
    }

    /** HatDetay/Harita açılışında gösterilebilecek son başarılı araç yanıtı (yoksa null). */
    suspend fun lineVehiclesSnapshot(lineId: Int, direction: Int): ApiSonuc<List<Vehicle>>? {
        val son = sonVeriOku(lineVehiclesUrl(lineId, direction)) ?: return null
        return runCatching {
            val ham = json.decodeFromString<LineVehiclesWrapper>(son.govde)
            ApiSonuc(ham.data, snapshotMeta(ham.meta, son.kaydedildiMs))
        }.getOrNull()
    }

    suspend fun timetables(lineCode: String): ApiSonuc<List<TimetableEntry>> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/timetables")
            .addQueryParameter("line_code", lineCode)
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.STATIK)
        val ham = json.decodeFromString<TimetableWrapper>(body)
        return ApiSonuc(ham.data.timeTable, ham.meta)
    }

    suspend fun stopsInBounds(
        south: Double,
        west: Double,
        north: Double,
        east: Double,
    ): ApiSonuc<List<InBoundsStop>> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/stops/in-bounds")
            .addQueryParameter("south", south.toString())
            .addQueryParameter("west", west.toString())
            .addQueryParameter("north", north.toString())
            .addQueryParameter("east", east.toString())
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.SINIR_ICI)
        val ham = json.decodeFromString<InBoundsWrapper>(body)
        val duraklar = ham.data.busStops
            .map { it.copy(busStopId = it.busStopId.trim(), busStopCode = it.busStopCode.trim()) }
            .filter { it.busStopId.isNotBlank() }
            .distinctBy { it.busStopId }
        return ApiSonuc(duraklar, ham.meta)
    }

    /**
     * Hat şekli GeoJSON: data Feature { geometry: { type: "LineString", coordinates: [[lng, lat], ...] } }
     * (FeatureCollection gelirse features[] içindeki LineString'ler birleştirilir).
     * Bozuk/boş/LineString olmayan yanıtta boş liste döner; UI polyline çizmez, durum metni gösterir.
     */
    suspend fun lineShape(lineId: Int, direction: Int): ApiSonuc<List<ShapePoint>> {
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addPathSegments("v1/lines")
            .addPathSegment(lineId.toString())
            .addPathSegment("shape")
            .addQueryParameter("direction", direction.toString())
            .addQueryParameter("format", "geojson")
            .build()
            .toString()
        val body = getJson(url, OnbellekPolitikasi.STATIK)
        val ham = json.decodeFromString<GeoJsonWrapper>(body)
        val noktalar = shapeKoordinatlari(ham.data).orEmpty()
        // Tek bir geçersiz nokta bile varsa şeklin tamamını reddet (bozuk veriyle yarım çizgi olmasın).
        val gecerli = noktalar.size >= 2 && noktalar.all { nokta ->
            nokta.latitude.isFinite() && nokta.longitude.isFinite() &&
                nokta.latitude in -90.0..90.0 && nokta.longitude in -180.0..180.0
        }
        return ApiSonuc(if (gecerli) noktalar else emptyList(), ham.meta)
    }

    private fun shapeKoordinatlari(data: GeoJsonData): List<ShapePoint>? = geoJsonNoktalari(data)

    /**
     * Retry-After: ya saniye (delta-seconds) ya da HTTP-date (RFC 1123) olabilir.
     */
    private fun retryAfterSaniye(deger: String?): Long? {
        val ham = deger?.trim().orEmpty()
        if (ham.isEmpty()) return null
        ham.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
        return try {
            val hedef = ZonedDateTime.parse(ham, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
            Duration.between(Instant.now(), hedef).seconds.coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val BASE_URL = "https://mithrixa.com/ulasim-api"

        private const val BELLEK_KAPASITE = 100
        private const val SON_VERI_MAKS_DOSYA = 200
        private const val CONNECT_TIMEOUT_MS = 10_000L
        private const val STATIK_CALL_TIMEOUT_MS = 20_000L
        private const val CANLI_CALL_TIMEOUT_MS = 15_000L

        private const val TTL_24_SAAT = 24L * 60L * 60L * 1000L
        private const val TTL_5_DAKIKA = 5L * 60L * 1000L
        private const val TTL_2_DAKIKA = 2L * 60L * 1000L
        private const val TTL_60_SN = 60L * 1000L
        private const val TTL_15_SN = 15L * 1000L
    }
}

private val SHAPE_JSON = Json { ignoreUnknownKeys = true }

private val YOL_JSON = Json { ignoreUnknownKeys = true }

/** journeys yanıtından data bloğunu çözer (data.error alanı dahil). */
internal fun yolYanitiniCoz(govde: String): YolVerisi =
    YOL_JSON.decodeFromString<YolWrapper>(govde).data

/**
 * Zarf hatası normalizasyonu: code=0 ve message/detail boşsa hata yok sayılır.
 * API başarı yanıtlarında error:{code:0,message:"",detail:""} dönebildiği için
 * tüketiciler (journeys poll/snapshot) yanlışlıkla hata durumuna düşmesin.
 */
internal fun yolHatasiNormalize(hata: YolHatasi?): YolHatasi? =
    hata?.takeIf { it.code != 0 || it.message.isNotBlank() || it.detail.isNotBlank() }

/**
 * GeoJSON veya format'sız şekil yanıtından nokta listesini çıkarır.
 * Destek: Feature/FeatureCollection LineString + MultiLineString ([lng, lat]) ve {lineCoordinates:[{latitude,longitude}]}.
 */
internal fun shapeKoordinatlariCoz(govde: String): List<ShapePoint>? {
    val ham = runCatching { SHAPE_JSON.decodeFromString<GeoJsonWrapper>(govde) }.getOrNull() ?: return null
    return geoJsonNoktalari(ham.data)
}

internal fun geoJsonNoktalari(data: GeoJsonData): List<ShapePoint>? {
    val geometriler = buildList {
        data.geometry?.let { add(it) }
        data.features.forEach { feature -> feature.geometry?.let { add(it) } }
    }
    if (geometriler.isNotEmpty()) {
        val sonuc = ArrayList<ShapePoint>()
        for (geometri in geometriler) {
            when (geometri.type.trim().lowercase(java.util.Locale.ROOT)) {
                "linestring" -> {
                    val dizi = geometri.coordinates as? JsonArray ?: return null
                    val noktalar = koordinatDizisi(dizi) ?: return null
                    if (noktalar.size < 2) return null
                    sonuc.addAll(noktalar)
                }
                "multilinestring" -> {
                    val parcalar = geometri.coordinates as? JsonArray ?: return null
                    if (parcalar.isEmpty()) return null
                    for (parcaElemani in parcalar) {
                        val parca = parcaElemani as? JsonArray ?: return null
                        val noktalar = koordinatDizisi(parca) ?: return null
                        if (noktalar.size < 2) return null
                        sonuc.addAll(noktalar)
                    }
                }
                else -> return null
            }
        }
        if (sonuc.isEmpty()) return null
        return sonuc
    }
    if (data.lineCoordinates.isNotEmpty()) {
        return data.lineCoordinates.map { ShapePoint(it.latitude, it.longitude) }
    }
    return null
}

private fun koordinatDizisi(dizi: JsonArray): List<ShapePoint>? {
    val sonuc = ArrayList<ShapePoint>(dizi.size)
    for (eleman in dizi) {
        val cift = eleman as? JsonArray ?: return null
        if (cift.size < 2) return null
        val lng = (cift[0] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull() ?: return null
        val lat = (cift[1] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull() ?: return null
        sonuc.add(ShapePoint(latitude = lat, longitude = lng))
    }
    return sonuc
}
