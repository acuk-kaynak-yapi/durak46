package com.huseyin.durak46

import java.time.Duration
import java.time.OffsetDateTime
import java.util.Locale

/**
 * Yolculuk ücreti hesabı (saf fonksiyonlar; ağ/Android bağımlılığı yok).
 *
 * Resmî tarife (Durak46 / Kahramanmaraş, yürürlük 26.10.2026):
 * - Tam: 38,00 TL
 * - İndirimli / Öğrenci: 18,00 TL
 * - Temassız: 40,50 TL
 * Öğretmen için ayrı bir fiyat tanımlı olmadığından uydurulmaz.
 *
 * Ücretsiz aktarma: yalnız Tam ve İndirimli KahramanKart'ta; temassız (NFC/kredi
 * kartı/QR) her biniş ücretlidir. Aşağıdaki hat çiftleri arasında, iki yolculuğun
 * kalkış (DT) zamanları arasındaki fark 0..70 dk içindeyse ikinci biniş ücretsizdir.
 * Zaman ayrıştırılamazsa veya fark negatifse güvenli taraf olarak ücretlidir.
 * Yürüme bacakları (type 1000 / kod "Y") hiç ücretlendirilmez ve aktarma
 * zincirini bölmez.
 */
internal const val UCRETSIZ_AKTARMA_SURESI_DK = 70

internal enum class YolcuTipi(val anahtar: String, val ucretKurus: Int) {
    TAM("tam", 3800),
    INDIRIMLI("indirimli", 1800),
    TEMASSIZ("temassiz", 4050);

    companion object {
        fun fromString(ham: String?): YolcuTipi {
            val aranan = ham?.trim()?.lowercase(Locale.ROOT) ?: return TAM
            return entries.firstOrNull { it.anahtar == aranan } ?: TAM
        }
    }
}

internal data class BacakUcreti(
    val bacakIndex: Int,
    val tutarKurus: Int,
    val ucretsizAktarma: Boolean,
)

internal data class YolUcreti(
    val toplamKurus: Int,
    val binenBacakSayisi: Int,
    val ucretsizAktarmaSayisi: Int,
    val bacaklar: List<BacakUcreti>,
)

/**
 * API hat kodları işletme öneki taşıyabilir ("E/253", "B/63"). Ücret/aktarma
 * eşleştirmesi için '/' öncesi atılır, kalan kırpılır ve büyük harfe çevrilir.
 */
internal fun hatKoduNormalle(ham: String): String {
    val kirpilmis = ham.trim()
    val egikSonrasi = kirpilmis.substringAfter('/', kirpilmis)
    return egikSonrasi.trim().uppercase(Locale.ROOT)
}

internal fun yolBacagiYurumeMi(bacak: YolBacagi): Boolean =
    bacak.line.type == 1000 || bacak.line.code.trim().equals("Y", ignoreCase = true)

private fun aktarmaCiftiAnahtari(a: String, b: String): String {
    val x = hatKoduNormalle(a)
    val y = hatKoduNormalle(b)
    return if (x <= y) "$x|$y" else "$y|$x"
}

private val UCRETSIZ_AKTARMA_CIFTLERI: Set<String> = setOf(
    aktarmaCiftiAnahtari("7", "8"),
    aktarmaCiftiAnahtari("3", "18"),
    aktarmaCiftiAnahtari("11", "18"),
    aktarmaCiftiAnahtari("12", "18"),
    aktarmaCiftiAnahtari("33", "18"),
    aktarmaCiftiAnahtari("35", "16"),
    aktarmaCiftiAnahtari("30B", "18"),
    aktarmaCiftiAnahtari("36B", "18"),
    aktarmaCiftiAnahtari("39B", "37"),
    aktarmaCiftiAnahtari("32B", "37"),
)

internal fun zamanCoz(ham: String): OffsetDateTime? {
    val kirpilmis = ham.trim()
    if (kirpilmis.isEmpty()) return null
    return runCatching { OffsetDateTime.parse(kirpilmis) }.getOrNull()
}

private fun aktarmaUcretsizMi(
    tip: YolcuTipi,
    onceki: YolBacagi,
    oncekiZaman: OffsetDateTime?,
    simdiki: YolBacagi,
    simdikiZaman: OffsetDateTime?,
): Boolean {
    if (tip == YolcuTipi.TEMASSIZ) return false
    if (oncekiZaman == null || simdikiZaman == null) return false
    val anahtar = aktarmaCiftiAnahtari(onceki.line.code, simdiki.line.code)
    if (anahtar !in UCRETSIZ_AKTARMA_CIFTLERI) return false
    val farkSn = Duration.between(oncekiZaman, simdikiZaman).seconds
    return farkSn in 0..(UCRETSIZ_AKTARMA_SURESI_DK * 60L)
}

internal fun yolUcretiHesapla(bacaklar: List<YolBacagi>, tip: YolcuTipi): YolUcreti {
    var toplamKurus = 0
    var binenBacakSayisi = 0
    var ucretsizAktarmaSayisi = 0
    var onceki: YolBacagi? = null
    var oncekiZaman: OffsetDateTime? = null
    val bacaklarSonuc = ArrayList<BacakUcreti>()
    bacaklar.forEachIndexed { index, bacak ->
        if (yolBacagiYurumeMi(bacak)) return@forEachIndexed
        binenBacakSayisi++
        val simdikiZaman = zamanCoz(bacak.departureTime)
        val ucretsiz = onceki?.let { eski ->
            aktarmaUcretsizMi(tip, eski, oncekiZaman, bacak, simdikiZaman)
        } ?: false
        val tutar = if (ucretsiz) {
            ucretsizAktarmaSayisi++
            0
        } else {
            tip.ucretKurus
        }
        toplamKurus += tutar
        bacaklarSonuc.add(
            BacakUcreti(
                bacakIndex = index,
                tutarKurus = tutar,
                ucretsizAktarma = ucretsiz,
            ),
        )
        onceki = bacak
        oncekiZaman = simdikiZaman
    }
    return YolUcreti(
        toplamKurus = toplamKurus,
        binenBacakSayisi = binenBacakSayisi,
        ucretsizAktarmaSayisi = ucretsizAktarmaSayisi,
        bacaklar = bacaklarSonuc,
    )
}

internal fun ucretMetni(kurus: Int, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.2f", kurus / 100.0)

/**
 * Yolculuk ekranındaki tıklanamaz ücret bilgi çubuğu metni.
 * Tutarlar YolcuTipi enum'undan gelir; etiketler çağıranın sağladığı yerelleştirilmiş metinlerdir.
 */
internal fun ucretCubuguMetni(
    etiketler: Map<YolcuTipi, String>,
    locale: Locale = Locale.forLanguageTag("tr-TR"),
): String = YolcuTipi.entries.joinToString(" • ") { tip ->
    val etiket = etiketler[tip] ?: tip.anahtar
    "$etiket ₺${ucretMetni(tip.ucretKurus, locale)}"
}

// --- Transfer riski (<3 dk) ve rota imzası (canlı yeniden rota karşılaştırması) ---

internal const val AKTARMA_RISK_ESIGI_DK = 3

/**
 * Ardışık toplu taşıma bacakları arasındaki en kısa aktarma süresini (dakika, aşağı yuvarlanmış)
 * döndürür; yalnızca 3 dakikanın altındaysa dolu döner. Yürüme bacakları atlanır.
 * Zaman ayrıştırılamıyorsa veya aktarma yoksa null (etiket gösterilmez).
 */
internal fun enKisaAktarmaDk(alternatif: YolAlternatifi): Int? {
    val toplu = alternatif.legs.filterNot { yolBacagiYurumeMi(it) }
    if (toplu.size < 2) return null
    var enKisaSn: Long? = null
    for (i in 0 until toplu.lastIndex) {
        val inis = zamanCoz(toplu[i].arrivalTime) ?: continue
        val binis = zamanCoz(toplu[i + 1].departureTime) ?: continue
        val sn = Duration.between(inis, binis).seconds
        val mevcut = enKisaSn
        if (mevcut == null || sn < mevcut) enKisaSn = sn
    }
    val en = enKisaSn ?: return null
    if (en >= AKTARMA_RISK_ESIGI_DK * 60L) return null
    return (en / 60L).coerceAtLeast(0L).toInt()
}

private fun zamanImzasi(ham: String): String =
    zamanCoz(ham)?.toInstant()?.epochSecond?.toString() ?: ham.trim()

/** Alternatiflerin rota/zaman içeriğini karşılaştırmak için deterministik imza. */
internal fun yolImzasi(alternatifler: List<YolAlternatifi>): String =
    alternatifler.joinToString("||") { alternatif ->
        val ozet = listOf(
            alternatif.duration.toString(),
            alternatif.waiting.toString(),
            alternatif.walkingDistance.toString(),
            alternatif.distance.toString(),
        ).joinToString(",")
        val bacaklar = alternatif.legs.joinToString("|") { bacak ->
            listOf(
                hatKoduNormalle(bacak.line.code),
                bacak.line.type.toString(),
                bacak.fromStop.id.toString(),
                bacak.toStop.id.toString(),
                zamanImzasi(bacak.departureTime),
                zamanImzasi(bacak.arrivalTime),
            ).joinToString("~")
        }
        "$ozet#$bacaklar"
    }
