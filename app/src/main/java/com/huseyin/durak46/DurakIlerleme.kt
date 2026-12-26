package com.huseyin.durak46

import java.util.Locale

/**
 * Hat detayındaki yatay ilerleme çubuğu için seçili canlı aracın durak listesindeki konumu.
 * Konum yalnızca canlı aracın nextStopId/previousStopId (öncelik) veya nextStopName/previousStopName
 * (isim yedeği) alanlarıyla hesaplanır; eşleşme yoksa null döner ve çubuk gösterilmez.
 */
internal data class HatIlerlemesi(
    /** Durak listesinin başından itibaren geçilmiş kabul edilen durak sayısı (0..duraklar.size). */
    val gecenSayisi: Int,
    /** Sıradaki (vurgulanacak) durağın sıfır tabanlı indeksi; liste sonundaysa -1. */
    val siradakiIndex: Int,
)

internal fun hatIlerlemesiHesapla(duraklar: List<LineStop>, arac: Vehicle): HatIlerlemesi? {
    if (duraklar.isEmpty()) return null
    val siradaki = eslesenDurakIndexi(duraklar, arac.nextStopId, arac.nextStopName)
    val onceki = eslesenDurakIndexi(duraklar, arac.previousStopId, arac.previousStopName)
    if (siradaki < 0 && onceki < 0) return null
    if (siradaki >= 0) {
        // Önceki durak eşleşiyorsa ve sıradaki duraktan önceyse geçilenler önceki dahildir.
        val gecen = if (onceki in 0 until siradaki) onceki + 1 else siradaki
        return HatIlerlemesi(
            gecenSayisi = gecen.coerceIn(0, duraklar.size),
            siradakiIndex = siradaki,
        )
    }
    // Yalnızca önceki durak eşleşti: sıradaki durak listedeki bir sonraki duraktır.
    val gecen = (onceki + 1).coerceIn(0, duraklar.size)
    return HatIlerlemesi(
        gecenSayisi = gecen,
        siradakiIndex = if (onceki + 1 < duraklar.size) onceki + 1 else -1,
    )
}

private fun eslesenDurakIndexi(duraklar: List<LineStop>, idHam: String, adHam: String): Int {
    val id = idHam.trim()
    if (id.isNotEmpty()) {
        val indeks = duraklar.indexOfFirst { it.id.trim() == id }
        if (indeks >= 0) return indeks
    }
    val ad = adHam.trim()
    if (ad.isNotEmpty()) {
        val tam = duraklar.indexOfFirst { it.name.trim().equals(ad, ignoreCase = true) }
        if (tam >= 0) return tam
        val trAd = ad.uppercase(Locale("tr"))
        val tr = duraklar.indexOfFirst { it.name.trim().uppercase(Locale("tr")) == trAd }
        if (tr >= 0) return tr
    }
    return -1
}
