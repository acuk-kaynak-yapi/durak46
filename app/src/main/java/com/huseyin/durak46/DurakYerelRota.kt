package com.huseyin.durak46

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Yerel graf fallback'i (RAPTOR yerine, sınırlı kapsam):
 * - 400 m içindeki durak uçları (yürüme),
 * - en fazla 8 hattın lineStops verisiyle,
 * - en fazla 1 aktarmalı rotayı ağırlıklı (tahmini süre) arayan saf algoritma.
 *
 * Saf fonksiyonlar Android/ağ bağımlılığı taşımaz; birim testlerde fake veriyle sınanır.
 * Süre ağırlığı: yürüme 80 m/dk, otobüs 350 m/dk (~21 km/sa) + bekleme.
 * Bekleme: OfflineModel tarife tahmini varsa sonraki kalkışa kalan süre (0..120 dk),
 * yoksa varsayılan 5 dk. (OfflineModel yalnız kalkış saatleri taşır; araç içi süre mesafe/hızdan.)
 */

internal const val YEREL_MAKS_YURUME_M = 400.0
internal const val YEREL_MAKS_HAT_SAYISI = 8
internal const val YEREL_YURUME_HIZ_M_DK = 80.0
internal const val YEREL_OTOBUS_HIZ_M_DK = 350.0
internal const val YEREL_VARSAYILAN_BEKLEME_DK = 5.0
private const val DUNYA_YARICAP_M = 6_371_000.0

internal data class YerelDurak(
    val id: String,
    val ad: String,
    val lat: Double,
    val lng: Double,
    val sira: Int,
)

internal data class YerelHat(
    val id: Int,
    val kod: String,
    val ad: String = "",
    val yon: Int = 0,
    val duraklar: List<YerelDurak>,
)

internal data class YerelBacak(
    val lineId: Int,
    val kod: String,
    val ad: String,
    val yon: Int,
    val binis: YerelDurak,
    val inis: YerelDurak,
    val durakSayisi: Int,
    val mesafeM: Int,
    val sureDk: Int,
)

internal data class YerelRota(
    val bacaklar: List<YerelBacak>,
    val yurumeBaslangicM: Int,
    val yurumeVarisM: Int,
    val toplamSureDk: Int,
    val aktarma: Int,
    val beklemeDk: Int = 0,
)

internal fun haversineM(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    return 2 * DUNYA_YARICAP_M * atan2(sqrt(a), sqrt(1 - a))
}

private fun gecerliKonum(lat: Double, lng: Double): Boolean =
    lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0

/**
 * Sınırlı graf araması: 400 m yürüme uçları + en fazla [maksHat] hat + ≤1 aktarma.
 * Bulunamazsa (veya uçlardan biri 400 m dışındaysa) null döner.
 */
internal fun yerelRotaBul(
    baslangicLat: Double,
    baslangicLng: Double,
    varisLat: Double,
    varisLng: Double,
    hatlar: List<YerelHat>,
    beklemeDk: (YerelHat) -> Double = { 0.0 },
    maksHat: Int = YEREL_MAKS_HAT_SAYISI,
): YerelRota? {
    if (!gecerliKonum(baslangicLat, baslangicLng) || !gecerliKonum(varisLat, varisLng)) return null
    val seciliHatlar = hatlar.take(maksHat).mapNotNull { hat ->
        val duraklar = hat.duraklar
            .filter { gecerliKonum(it.lat, it.lng) }
            .sortedBy { it.sira }
        if (duraklar.size < 2) null else hat.copy(duraklar = duraklar)
    }
    if (seciliHatlar.isEmpty()) return null

    val kalkisUclari = HashMap<String, Double>() // durak id -> en kısa yürüme m
    val varisUclari = HashMap<String, Double>()
    val durakKonumlari = HashMap<String, MutableList<Pair<Int, Int>>>() // durak id -> (hat, durak) listesi

    seciliHatlar.forEachIndexed { hi, hat ->
        hat.duraklar.forEachIndexed { di, durak ->
            val bm = haversineM(baslangicLat, baslangicLng, durak.lat, durak.lng)
            if (bm <= YEREL_MAKS_YURUME_M) {
                val mevcut = kalkisUclari[durak.id]
                if (mevcut == null || bm < mevcut) kalkisUclari[durak.id] = bm
            }
            val vm = haversineM(varisLat, varisLng, durak.lat, durak.lng)
            if (vm <= YEREL_MAKS_YURUME_M) {
                val mevcut = varisUclari[durak.id]
                if (mevcut == null || vm < mevcut) varisUclari[durak.id] = vm
            }
            durakKonumlari.getOrPut(durak.id) { ArrayList() }.add(hi to di)
        }
    }
    // Uçlardan biri 400 m içinde durak bulamıyorsa rota yok (yürüme sınırı reddi).
    if (kalkisUclari.isEmpty() || varisUclari.isEmpty()) return null

    val onEkler = seciliHatlar.map { hat ->
        val prefix = DoubleArray(hat.duraklar.size)
        for (i in 1 until hat.duraklar.size) {
            val a = hat.duraklar[i - 1]
            val b = hat.duraklar[i]
            prefix[i] = prefix[i - 1] + haversineM(a.lat, a.lng, b.lat, b.lng)
        }
        prefix
    }
    val beklemeOnbellek = HashMap<Int, Double>()
    fun bekle(hi: Int): Double =
        beklemeOnbellek.getOrPut(hi) { beklemeDk(seciliHatlar[hi]).coerceAtLeast(0.0) }

    var enIyiSkor = Double.MAX_VALUE
    var enIyiRota: YerelRota? = null
    fun aday(rota: YerelRota, skor: Double) {
        if (skor < enIyiSkor) {
            enIyiSkor = skor
            enIyiRota = rota
        }
    }

    for ((hi, hatA) in seciliHatlar.withIndex()) {
        val bekleA = bekle(hi)
        for (bi in hatA.duraklar.indices) {
            val binis = hatA.duraklar[bi]
            val kalkisM = kalkisUclari[binis.id] ?: continue
            val kalkisDk = kalkisM / YEREL_YURUME_HIZ_M_DK
            for (ai in (bi + 1) until hatA.duraklar.size) {
                val inis = hatA.duraklar[ai]
                val mesafeA = onEkler[hi][ai] - onEkler[hi][bi]
                val sureA = mesafeA / YEREL_OTOBUS_HIZ_M_DK
                val varisM = varisUclari[inis.id]
                if (varisM != null) {
                    val toplam = kalkisDk + bekleA + sureA + varisM / YEREL_YURUME_HIZ_M_DK
                    val bacak = YerelBacak(
                        lineId = hatA.id,
                        kod = hatA.kod,
                        ad = hatA.ad,
                        yon = hatA.yon,
                        binis = binis,
                        inis = inis,
                        durakSayisi = ai - bi,
                        mesafeM = mesafeA.roundToInt().coerceAtLeast(0),
                        sureDk = max(1, ceil(sureA).toInt()),
                    )
                    aday(
                        YerelRota(
                            bacaklar = listOf(bacak),
                            yurumeBaslangicM = kalkisM.roundToInt().coerceAtLeast(0),
                            yurumeVarisM = varisM.roundToInt().coerceAtLeast(0),
                            toplamSureDk = ceil(toplam).toInt().coerceAtLeast(1),
                            aktarma = 0,
                            beklemeDk = ceil(bekleA).toInt(),
                        ),
                        toplam,
                    )
                }
                // 1 aktarma: aynı durak id'sine sahip başka hatta geç.
                for ((hj, aj) in durakKonumlari[inis.id].orEmpty()) {
                    if (hj == hi) continue
                    val hatB = seciliHatlar[hj]
                    val bekleB = bekle(hj)
                    for (bj in (aj + 1) until hatB.duraklar.size) {
                        val son = hatB.duraklar[bj]
                        val varisMB = varisUclari[son.id] ?: continue
                        val mesafeB = onEkler[hj][bj] - onEkler[hj][aj]
                        val sureB = mesafeB / YEREL_OTOBUS_HIZ_M_DK
                        val toplam = kalkisDk + bekleA + sureA + bekleB + sureB +
                            varisMB / YEREL_YURUME_HIZ_M_DK
                        val bacakA = YerelBacak(
                            lineId = hatA.id,
                            kod = hatA.kod,
                            ad = hatA.ad,
                            yon = hatA.yon,
                            binis = binis,
                            inis = inis,
                            durakSayisi = ai - bi,
                            mesafeM = mesafeA.roundToInt().coerceAtLeast(0),
                            sureDk = max(1, ceil(sureA).toInt()),
                        )
                        val bacakB = YerelBacak(
                            lineId = hatB.id,
                            kod = hatB.kod,
                            ad = hatB.ad,
                            yon = hatB.yon,
                            binis = hatB.duraklar[aj],
                            inis = son,
                            durakSayisi = bj - aj,
                            mesafeM = mesafeB.roundToInt().coerceAtLeast(0),
                            sureDk = max(1, ceil(sureB).toInt()),
                        )
                        aday(
                            YerelRota(
                                bacaklar = listOf(bacakA, bacakB),
                                yurumeBaslangicM = kalkisM.roundToInt().coerceAtLeast(0),
                                yurumeVarisM = varisMB.roundToInt().coerceAtLeast(0),
                                toplamSureDk = ceil(toplam).toInt().coerceAtLeast(1),
                                aktarma = 1,
                                beklemeDk = ceil(bekleA + bekleB).toInt(),
                            ),
                            toplam,
                        )
                    }
                }
            }
        }
    }
    return enIyiRota
}

internal fun lineStoplariYerelHatYap(
    lineId: Int,
    direction: Int,
    kod: String,
    ad: String,
    duraklar: List<LineStop>,
): YerelHat? {
    val yerelDuraklar = duraklar.mapIndexedNotNull { i, s ->
        val lat = s.location.latitude
        val lng = s.location.longitude
        if (!gecerliKonum(lat, lng)) return@mapIndexedNotNull null
        YerelDurak(
            id = s.id.trim(),
            ad = s.name.ifBlank { s.code },
            lat = lat,
            lng = lng,
            sira = if (s.sequenceNo > 0) s.sequenceNo else i,
        )
    }.sortedBy { it.sira }
    if (yerelDuraklar.size < 2) return null
    return YerelHat(id = lineId, kod = kod, ad = ad, yon = direction, duraklar = yerelDuraklar)
}

/** Yerel graf sonucunu UI'daki standart alternatif kartına çevirir (yürüme bacakları dahil). */
internal fun yerelRotayiAlternatifeCevir(
    rota: YerelRota,
    baslangicAdi: String = "",
    baslangicLat: Double = 0.0,
    baslangicLng: Double = 0.0,
    varisAdi: String = "",
    varisLat: Double = 0.0,
    varisLng: Double = 0.0,
): YolAlternatifi {
    val ilk = rota.bacaklar.first().binis
    val son = rota.bacaklar.last().inis
    val bacaklar = ArrayList<YolBacagi>()
    if (rota.yurumeBaslangicM > 0) {
        bacaklar.add(
            yurumeBacagiOlustur(
                baslangicAdi, baslangicLat, baslangicLng,
                ilk.ad, ilk.lat, ilk.lng,
                rota.yurumeBaslangicM,
            ),
        )
    }
    for (bacak in rota.bacaklar) {
        bacaklar.add(
            YolBacagi(
                distance = bacak.mesafeM,
                duration = bacak.sureDk,
                fromStop = YolDurak(
                    id = bacak.binis.id.toIntOrNull() ?: 0,
                    display = bacak.binis.ad,
                    name = bacak.binis.ad,
                    lat = bacak.binis.lat,
                    lng = bacak.binis.lng,
                ),
                toStop = YolDurak(
                    id = bacak.inis.id.toIntOrNull() ?: 0,
                    display = bacak.inis.ad,
                    name = bacak.inis.ad,
                    lat = bacak.inis.lat,
                    lng = bacak.inis.lng,
                ),
                line = YolHatti(
                    code = bacak.kod,
                    name = bacak.ad,
                    type = 0,
                    stationCount = bacak.durakSayisi,
                ),
            ),
        )
    }
    if (rota.yurumeVarisM > 0) {
        bacaklar.add(
            yurumeBacagiOlustur(
                son.ad, son.lat, son.lng,
                varisAdi, varisLat, varisLng,
                rota.yurumeVarisM,
            ),
        )
    }
    val toplamMesafe = bacaklar.sumOf { max(0, it.distance) }
    return YolAlternatifi(
        distance = toplamMesafe,
        duration = rota.toplamSureDk,
        legs = bacaklar,
        waiting = rota.beklemeDk,
        walkingDistance = rota.yurumeBaslangicM + rota.yurumeVarisM,
    )
}

/**
 * API'den yerel rota için sınırlı veri toplar: seçili noktaların hat kodlarından
 * en fazla 8 tanesini search ile çözer, lineStops'u (ağ -> disk son-veri fallback)
 * çeker, yerel graf aramasını çalıştırır. Bulunamazsa null.
 */
internal suspend fun yerelRotaAra(
    api: DurakApi,
    context: Context,
    baslangic: YolNoktasi,
    varis: YolNoktasi,
): YolAlternatifi? {
    val kodlar = (baslangic.lines + varis.lines)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { hatKoduNormalle(it) }
        .take(YEREL_MAKS_HAT_SAYISI * 2)
    if (kodlar.isEmpty()) return null

    val hatlar = ArrayList<YerelHat>()
    val gorulenHatlar = HashSet<String>()
    for (kod in kodlar) {
        if (hatlar.size >= YEREL_MAKS_HAT_SAYISI) break
        // search aynı kod için birden fazla yön (LineSummary) dönebilir; ikisini de dene.
        val bulunanlar = withTimeoutOrNull(2_500L) {
            try {
                api.search(kod).data.busLines
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }.orEmpty()
        val eslesenler = bulunanlar
            .filter { hatKoduNormalle(it.code) == hatKoduNormalle(kod) }
            .ifEmpty { bulunanlar }
            .distinctBy { "${it.id}/${it.direction}" }
            .take(2)
        for (satir in eslesenler) {
            if (hatlar.size >= YEREL_MAKS_HAT_SAYISI) break
            val anahtar = "${satir.id}/${satir.direction}"
            if (!gorulenHatlar.add(anahtar)) continue
            val duraklar = withTimeoutOrNull(3_000L) {
                try {
                    val canli = api.lineStops(satir.id, satir.direction).data
                    if (canli.isNotEmpty()) {
                        canli
                    } else {
                        api.lineStopsSnapshot(satir.id, satir.direction)?.data.orEmpty()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    try {
                        api.lineStopsSnapshot(satir.id, satir.direction)?.data.orEmpty()
                    } catch (e2: CancellationException) {
                        throw e2
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.orEmpty()
            val yerel = lineStoplariYerelHatYap(
                lineId = satir.id,
                direction = satir.direction,
                kod = satir.code.ifBlank { kod },
                ad = satir.name,
                duraklar = duraklar,
            ) ?: continue
            hatlar.add(yerel)
        }
    }
    if (hatlar.isEmpty()) return null

    val simdiMs = System.currentTimeMillis()
    val bekleme = HashMap<String, Double>()
    for (hat in hatlar) {
        val anahtar = "${hat.kod}|${hat.yon}"
        if (anahtar in bekleme) continue
        val tahmin = try {
            OfflineModelDeposu.tarifeTahmini(
                context = context,
                lineCode = hat.kod,
                direction = hat.yon,
                nowMs = simdiMs,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val kalkis = tahmin?.kalkisEpochMs
        bekleme[anahtar] = if (kalkis != null) {
            ((kalkis - simdiMs) / 60_000.0).coerceIn(0.0, 120.0)
        } else {
            YEREL_VARSAYILAN_BEKLEME_DK
        }
    }
    val rota = yerelRotaBul(
        baslangicLat = baslangic.lat,
        baslangicLng = baslangic.lng,
        varisLat = varis.lat,
        varisLng = varis.lng,
        hatlar = hatlar,
        beklemeDk = { hat -> bekleme["${hat.kod}|${hat.yon}"] ?: YEREL_VARSAYILAN_BEKLEME_DK },
    ) ?: return null
    return yerelRotayiAlternatifeCevir(
        rota = rota,
        baslangicAdi = baslangic.name,
        baslangicLat = baslangic.lat,
        baslangicLng = baslangic.lng,
        varisAdi = varis.name,
        varisLat = varis.lat,
        varisLng = varis.lng,
    )
}
