package com.huseyin.durak46

import kotlin.math.ceil

/**
 * Yolculuk ekranı için saf yardımcılar (Android/ağ bağımlılığı yok):
 * - Alternatif sıralama ölçütleri (En erken varış / En az yürüme / En az aktarma)
 * - Nokta (plac) -> yakın durak eşleme sonucunu adım listesine yürüme bacağı olarak ekleme
 */

internal enum class YolSiralama {
    EN_ERKEN_VARIS,
    EN_AZ_YURUME,
    EN_AZ_AKTARMA,
}

/** Toplu taşıma (yürüme olmayan) bacak sayısı. */
internal fun topluTasimaBacakSayisi(alternatif: YolAlternatifi): Int =
    alternatif.legs.count { !yolBacagiYurumeMi(it) }

/** Aktarma sayısı = toplu taşıma bacak sayısı - 1 (en az 0). */
internal fun aktarmaSayisi(alternatif: YolAlternatifi): Int =
    (topluTasimaBacakSayisi(alternatif) - 1).coerceAtLeast(0)

/**
 * Alternatifleri seçilen ölçüte göre artan sıralar:
 * - EN_ERKEN_VARIS: toplam süre (duration)
 * - EN_AZ_YURUME: yürüme mesafesi (walkingDistance)
 * - EN_AZ_AKTARMA: toplu taşıma bacak sayısı - 1
 * Eşitlikte sırasıyla süre, yürüme, aktarma sayısına bakılır (deterministik).
 */
internal fun yolAlternatifleriniSirala(
    alternatifler: List<YolAlternatifi>,
    sirala: YolSiralama,
): List<YolAlternatifi> {
    val birincil: (YolAlternatifi) -> Int = when (sirala) {
        YolSiralama.EN_ERKEN_VARIS -> { a -> a.duration }
        YolSiralama.EN_AZ_YURUME -> { a -> a.walkingDistance }
        YolSiralama.EN_AZ_AKTARMA -> { a -> aktarmaSayisi(a) }
    }
    return alternatifler.sortedWith(
        compareBy<YolAlternatifi>(birincil)
            .thenBy { it.duration }
            .thenBy { it.walkingDistance }
            .thenBy { aktarmaSayisi(it) },
    )
}

/** Yürüme süresi tahmini: ~4.8 km/sa (80 m/dk), en az 1 dk. */
internal fun yurumeMesafeDk(mesafeM: Int): Int =
    if (mesafeM <= 0) 0 else maxOf(1, ceil(mesafeM / 80.0).toInt())

/**
 * Yürüme bacağı: mevcut yürüme rozeti deseniyle (line.type=1000, code="Y")
 * adım listesinde ve rota haritasında kesikli çizgi olarak gösterilir.
 */
internal fun yurumeBacagiOlustur(
    fromAd: String,
    fromLat: Double,
    fromLng: Double,
    toAd: String,
    toLat: Double,
    toLng: Double,
    mesafeM: Int,
): YolBacagi = YolBacagi(
    distance = mesafeM,
    duration = yurumeMesafeDk(mesafeM),
    fromStop = YolDurak(display = fromAd, lat = fromLat, lng = fromLng, name = fromAd),
    toStop = YolDurak(display = toAd, lat = toLat, lng = toLng, name = toAd),
    line = YolHatti(code = "Y", name = "", type = 1000),
)

/**
 * Nokta seçimi (plac) en yakın durağa eşlendiyse ucuna yürüme bacağını ekler;
 * yürüme mesafesi ve süresi toplama yansıtılır. Ücret hesabı yürüme bacaklarını yok sayar.
 */
internal fun yolAlternatifiniSusle(
    alternatif: YolAlternatifi,
    baslangicYurume: YolBacagi?,
    varisYurume: YolBacagi?,
): YolAlternatifi {
    if (baslangicYurume == null && varisYurume == null) return alternatif
    val ekler = listOfNotNull(baslangicYurume, varisYurume)
    return alternatif.copy(
        legs = listOfNotNull(baslangicYurume) + alternatif.legs + listOfNotNull(varisYurume),
        walkingDistance = alternatif.walkingDistance + ekler.sumOf { it.distance },
        duration = alternatif.duration + ekler.sumOf { it.duration },
    )
}

/** 400 m (veya verilen sınır) içindeki en yakın durağı döndürür. */
internal fun enYakinDurakSec(
    duraklar: List<NearbyStop>,
    maksMesafeM: Int = 400,
): NearbyStop? = duraklar
    .filter {
        it.distance in 0..maksMesafeM &&
            it.latitude.isFinite() && it.longitude.isFinite() &&
            it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
    }
    .minByOrNull { it.distance }

/**
 * YolNoktasi modelinde açık bir tip alanı yok; durak kod ("code") dolu ise durak,
 * boş ise yer/plac kabul edilir (K5 kararı; raporda risk olarak belirtildi).
 */
internal fun noktaPlacMi(nokta: YolNoktasi): Boolean = nokta.code.isBlank()

/** Yer (plac) seçiminin yakın durak çözümleme sonucu. */
internal data class YakinDurakSonucu(
    val durak: YolNoktasi? = null,
    val mesafeM: Int = 0,
    val hataMesaji: String? = null,
)

/** NearbyStop -> YolNoktasi (id sayısal değilse null). Lines boş kalır. */
internal fun nearbyStopToYolNoktasi(stop: NearbyStop): YolNoktasi? {
    val id = stop.busStopId.trim().toIntOrNull() ?: return null
    return YolNoktasi(
        id = id,
        code = stop.busStopCode.trim(),
        name = stop.busStopName,
        lat = stop.latitude,
        lng = stop.longitude,
    )
}

/**
 * İki noktanın ortak (direkt) hat kodları: normalize edilmiş kod kesişimi.
 * Sıra başlangıç listesine göre, tekrarlar ayıklanmış.
 */
internal fun ortakHatKodlari(baslangicKodlari: List<String>, varisKodlari: List<String>): List<String> {
    val varis = varisKodlari
        .map { hatKoduNormalle(it) }
        .filter { it.isNotEmpty() }
        .toSet()
    if (varis.isEmpty()) return emptyList()
    return baslangicKodlari
        .map { it.trim() }
        .filter { it.isNotEmpty() && hatKoduNormalle(it) in varis }
        .distinctBy { hatKoduNormalle(it) }
}

internal fun ortakHatKodlari(baslangic: YolNoktasi, varis: YolNoktasi): List<String> =
    ortakHatKodlari(baslangic.lines, varis.lines)
