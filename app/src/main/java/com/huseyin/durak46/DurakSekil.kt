package com.huseyin.durak46

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hat şekli (GeoJSON LineString) üzerinde araç konumu sağlaması.
 * Tüm fonksiyonlar saf/test edilebilir; geçersiz şekil veya konumda araç ham
 * konumuyla döner (haritada görünmeye devam eder).
 */
private const val DUNYA_YARICAP_M = 6_371_000.0
private const val DERECE_BASINA_METRE = 111_320.0

internal fun haversineMetre(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val sinLat = sin(dLat / 2.0)
    val sinLng = sin(dLng / 2.0)
    val a = (sinLat * sinLat +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sinLng * sinLng)
        .coerceIn(0.0, 1.0)
    return 2.0 * DUNYA_YARICAP_M * atan2(sqrt(a), sqrt(1.0 - a))
}

/** Şekil noktalarının başlangıçtan itibaren kümülatif mesafesi (metre); nokta sayısıyla aynı boyut. */
internal fun sekilKumulatifMesafe(noktalar: List<ShapePoint>): DoubleArray {
    if (noktalar.isEmpty()) return DoubleArray(0)
    val kumulatif = DoubleArray(noktalar.size)
    for (i in 1 until noktalar.size) {
        val a = noktalar[i - 1]
        val b = noktalar[i]
        kumulatif[i] = kumulatif[i - 1] +
            haversineMetre(a.latitude, a.longitude, b.latitude, b.longitude)
    }
    return kumulatif
}

private fun noktaGecerli(nokta: ShapePoint): Boolean =
    nokta.latitude.isFinite() && nokta.longitude.isFinite() &&
        nokta.latitude in -90.0..90.0 && nokta.longitude in -180.0..180.0

private fun sekilGecerli(noktalar: List<ShapePoint>): Boolean =
    noktalar.size >= 2 && noktalar.all(::noktaGecerli)

/**
 * Konumun şekle en yakın izdüşümünün başlangıçtan itibaren mesafesi (arc-length, metre).
 * Yerel düzlem yaklaşımı (equirectangular) kısa şehir içi segmentlerde yeterlidir.
 * Geçersiz girdide null.
 */
internal fun sekilEnYakinMesafe(
    lat: Double,
    lng: Double,
    noktalar: List<ShapePoint>,
    kumulatif: DoubleArray,
): Double? {
    if (!sekilGecerli(noktalar) || kumulatif.size != noktalar.size) return null
    if (!lat.isFinite() || !lng.isFinite() || lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
    val kx = DERECE_BASINA_METRE * cos(Math.toRadians(lat))
    val ky = DERECE_BASINA_METRE
    var enIyiMesafe2 = Double.MAX_VALUE
    var enIyiMesafe = kumulatif[0]
    for (i in 0 until noktalar.lastIndex) {
        val a = noktalar[i]
        val b = noktalar[i + 1]
        val ax = (a.longitude - lng) * kx
        val ay = (a.latitude - lat) * ky
        val bx = (b.longitude - lng) * kx
        val by = (b.latitude - lat) * ky
        val dx = bx - ax
        val dy = by - ay
        val uzunluk2 = dx * dx + dy * dy
        val t = if (uzunluk2 <= 1e-12) {
            0.0
        } else {
            (-(ax * dx + ay * dy) / uzunluk2).coerceIn(0.0, 1.0)
        }
        val cx = ax + t * dx
        val cy = ay + t * dy
        val mesafe2 = cx * cx + cy * cy
        if (mesafe2 < enIyiMesafe2) {
            enIyiMesafe2 = mesafe2
            enIyiMesafe = kumulatif[i] + t * (kumulatif[i + 1] - kumulatif[i])
        }
    }
    return enIyiMesafe
}

/** Şekil üzerinde verilen arc-length (metre) konumundaki nokta; s [0, toplam] aralığına kelepçelenir. */
internal fun sekilNoktasi(
    noktalar: List<ShapePoint>,
    kumulatif: DoubleArray,
    sMesafe: Double,
): ShapePoint? {
    if (!sekilGecerli(noktalar) || kumulatif.size != noktalar.size) return null
    val toplam = kumulatif.last()
    if (!sMesafe.isFinite() || toplam <= 0.0) return noktalar.first()
    val s = sMesafe.coerceIn(0.0, toplam)
    for (i in 0 until noktalar.lastIndex) {
        val bas = kumulatif[i]
        val son = kumulatif[i + 1]
        if (s <= son || i == noktalar.lastIndex - 1) {
            val uzunluk = son - bas
            val t = if (uzunluk <= 1e-9) 0.0 else ((s - bas) / uzunluk).coerceIn(0.0, 1.0)
            val a = noktalar[i]
            val b = noktalar[i + 1]
            return ShapePoint(
                latitude = a.latitude + (b.latitude - a.latitude) * t,
                longitude = a.longitude + (b.longitude - a.longitude) * t,
            )
        }
    }
    return noktalar.last()
}

private fun durakBul(duraklar: List<LineStop>, idHam: String, adHam: String): LineStop? {
    val id = idHam.trim()
    if (id.isNotEmpty()) {
        duraklar.firstOrNull { it.id.trim() == id }?.let { return it }
    }
    val ad = adHam.trim()
    if (ad.isNotEmpty()) {
        duraklar.firstOrNull { it.name.trim().equals(ad, ignoreCase = true) }?.let { return it }
        val trAd = ad.uppercase(Locale("tr"))
        duraklar.firstOrNull { it.name.trim().uppercase(Locale("tr")) == trAd }?.let { return it }
    }
    return null
}

/**
 * Aracın ham konumunu hat şekline izdüşürür. Durak listesi verilmişse vehicle'ın
 * önceki/sonraki duraklarının şekil üzerindeki arc-length konumlarına kelepçeler;
 * böylece GPS sapması aracı başka segmente/durak aralığına atlatmaz.
 * Şekil yoksa/geçersizse veya durak sırası şekille uyuşmuyorsa ham konum korunur.
 */
private fun aracS(
    arac: Vehicle,
    noktalar: List<ShapePoint>,
    kumulatif: DoubleArray,
    duraklar: List<LineStop>,
): Double? {
    val konum = arac.location ?: return null
    if (!konum.latitude.isFinite() || !konum.longitude.isFinite() ||
        konum.latitude !in -90.0..90.0 || konum.longitude !in -180.0..180.0
    ) {
        return null
    }
    val hamS = sekilEnYakinMesafe(konum.latitude, konum.longitude, noktalar, kumulatif) ?: return null
    var s = hamS
    if (duraklar.isNotEmpty()) {
        val oncekiDurak = durakBul(duraklar, arac.previousStopId, arac.previousStopName)
        val sonrakiDurak = durakBul(duraklar, arac.nextStopId, arac.nextStopName)
        val oncekiS = oncekiDurak?.location?.let { d ->
            if (!d.latitude.isFinite() || !d.longitude.isFinite()) {
                null
            } else {
                sekilEnYakinMesafe(d.latitude, d.longitude, noktalar, kumulatif)
            }
        }
        val sonrakiS = sonrakiDurak?.location?.let { d ->
            if (!d.latitude.isFinite() || !d.longitude.isFinite()) {
                null
            } else {
                sekilEnYakinMesafe(d.latitude, d.longitude, noktalar, kumulatif)
            }
        }
        if (oncekiS != null && sonrakiS != null && oncekiS > sonrakiS) {
            // Durak sırası şekille uyuşmuyor (ör. döngü hattı); kelepçeleme atlanır.
        } else {
            if (oncekiS != null) s = maxOf(s, oncekiS)
            if (sonrakiS != null) s = minOf(s, sonrakiS)
        }
    }
    return s
}

internal fun araciSekleYerlestir(
    arac: Vehicle,
    sekil: List<ShapePoint>?,
    duraklar: List<LineStop> = emptyList(),
): Vehicle {
    val noktalar = sekil ?: return arac
    if (!sekilGecerli(noktalar)) return arac
    val kumulatif = sekilKumulatifMesafe(noktalar)
    if (kumulatif.last() <= 0.0) return arac
    val s = aracS(arac, noktalar, kumulatif, duraklar) ?: return arac
    val yeni = sekilNoktasi(noktalar, kumulatif, s) ?: return arac
    return arac.copy(location = LineStopLocation(latitude = yeni.latitude, longitude = yeni.longitude))
}

/**
 * İki ardışık araç konumunu ara değerler: önce eski ve yeni aracı kendi durak
 * aralıklarıyla şekle yerleştirir (snap), ardından şekil üzerindeki arc-length s
 * değerleri arasında interpolasyon yapar. Böylece durak aralığı değiştiğinde oran=0
 * karesi eski snap'li konumda başlar, yeni durağa zıplamaz. Şekil yoksa/geçersizse
 * ham doğrusal fallback (araciAraDegerle) korunur; şekil geçerli ama iki taraftan biri
 * yerleştirilemezse fallback sonucu şekle yerleştirilir.
 */
internal fun araciSekildeAraDegerle(
    eski: Vehicle,
    yeni: Vehicle,
    oran: Double,
    sekil: List<ShapePoint>?,
    duraklar: List<LineStop> = emptyList(),
): Vehicle {
    val o = oran.coerceIn(0.0, 1.0)
    if (sekil != null && sekilGecerli(sekil)) {
        val kumulatif = sekilKumulatifMesafe(sekil)
        if (kumulatif.last() > 0.0) {
            val eskiS = aracS(eski, sekil, kumulatif, duraklar)
            val yeniS = aracS(yeni, sekil, kumulatif, duraklar)
            if (eskiS != null && yeniS != null) {
                val s = eskiS + (yeniS - eskiS) * o
                val nokta = sekilNoktasi(sekil, kumulatif, s)
                if (nokta != null) {
                    return yeni.copy(
                        location = LineStopLocation(
                            latitude = nokta.latitude,
                            longitude = nokta.longitude,
                        ),
                    )
                }
            }
        }
    }
    val ara = araciAraDegerle(eski, yeni, o)
    return if (sekil != null && sekilGecerli(sekil)) {
        araciSekleYerlestir(ara, sekil, duraklar)
    } else {
        ara
    }
}
