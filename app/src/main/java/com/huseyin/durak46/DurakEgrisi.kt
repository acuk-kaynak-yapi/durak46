package com.huseyin.durak46

/**
 * Hat detayı ilerleme şeması için saf Kotlin eğri matematiği.
 * Koordinatlar coğrafi değil, ekran/şema koordinatıdır; nokta sırası durak sırasını korur.
 */
internal data class EgriNoktasi(val x: Float, val y: Float)

/** Kübik Bézier segmenti. */
internal data class KubikSegment(
    val baslangic: EgriNoktasi,
    val kontrol1: EgriNoktasi,
    val kontrol2: EgriNoktasi,
    val bitis: EgriNoktasi,
)

/**
 * Catmull-Rom nokta dizisini kübik Bézier segmentlerine çevirir.
 * Kontrol noktaları her eksende segmentin iki ucu arasındaki aralığa kırpılır;
 * böylece eğri taşma (overshoot) yapmaz ve nokta sırası korunur.
 */
internal fun catmullRomSegmentleri(noktalar: List<EgriNoktasi>): List<KubikSegment> {
    if (noktalar.size < 2) return emptyList()
    val segmentler = ArrayList<KubikSegment>(noktalar.size - 1)
    for (i in 0 until noktalar.size - 1) {
        val p1 = noktalar[i]
        val p2 = noktalar[i + 1]
        // Uçlarda sanal komşu, en yakın segmentin aynasıdır.
        val p0 = if (i > 0) {
            noktalar[i - 1]
        } else {
            EgriNoktasi(2f * p1.x - p2.x, 2f * p1.y - p2.y)
        }
        val p3 = if (i + 2 < noktalar.size) {
            noktalar[i + 2]
        } else {
            EgriNoktasi(2f * p2.x - p1.x, 2f * p2.y - p1.y)
        }
        val hamKontrol1 = EgriNoktasi(
            x = p1.x + (p2.x - p0.x) / 6f,
            y = p1.y + (p2.y - p0.y) / 6f,
        )
        val hamKontrol2 = EgriNoktasi(
            x = p2.x - (p3.x - p1.x) / 6f,
            y = p2.y - (p3.y - p1.y) / 6f,
        )
        segmentler.add(
            KubikSegment(
                baslangic = p1,
                kontrol1 = araligaKirp(hamKontrol1, p1, p2),
                kontrol2 = araligaKirp(hamKontrol2, p1, p2),
                bitis = p2,
            ),
        )
    }
    return segmentler
}

private fun araligaKirp(nokta: EgriNoktasi, a: EgriNoktasi, b: EgriNoktasi): EgriNoktasi =
    EgriNoktasi(
        x = nokta.x.coerceIn(minOf(a.x, b.x), maxOf(a.x, b.x)),
        y = nokta.y.coerceIn(minOf(a.y, b.y), maxOf(a.y, b.y)),
    )

/** Tek kübik Bézier segmenti üzerinde t∈[0,1] noktası. */
internal fun kubikNokta(segment: KubikSegment, tHam: Float): EgriNoktasi {
    val t = tHam.coerceIn(0f, 1f)
    val u = 1f - t
    val uu = u * u
    val tt = t * t
    return EgriNoktasi(
        x = uu * u * segment.baslangic.x +
            3f * uu * t * segment.kontrol1.x +
            3f * u * tt * segment.kontrol2.x +
            tt * t * segment.bitis.x,
        y = uu * u * segment.baslangic.y +
            3f * uu * t * segment.kontrol1.y +
            3f * u * tt * segment.kontrol2.y +
            tt * t * segment.bitis.y,
    )
}

/**
 * Segment listesi üzerinde t∈[0,1] noktası; t segmentlere eşit paylaştırılır.
 * Segment yoksa null döner.
 */
@JvmName("egriNoktasiSegment")
internal fun egriNoktasi(segmentler: List<KubikSegment>, tHam: Float): EgriNoktasi? {
    if (segmentler.isEmpty()) return null
    val t = tHam.coerceIn(0f, 1f)
    if (t >= 1f) return segmentler.last().bitis
    val olcekli = t * segmentler.size
    val indeks = olcekli.toInt().coerceIn(0, segmentler.size - 1)
    val yerel = (olcekli - indeks).coerceIn(0f, 1f)
    return kubikNokta(segmentler[indeks], yerel)
}

/**
 * Nokta dizisi üzerinde t∈[0,1] noktası. Boş liste null, tek nokta her t için
 * o noktanın kendisidir; iki ve daha fazla noktada Catmull-Rom eğrisi kullanılır.
 */
internal fun egriNoktasi(noktalar: List<EgriNoktasi>, tHam: Float): EgriNoktasi? {
    if (noktalar.isEmpty()) return null
    if (noktalar.size == 1) return noktalar[0]
    return egriNoktasi(catmullRomSegmentleri(noktalar), tHam)
}
