package com.huseyin.durak46

import java.util.Locale
import kotlin.math.abs

/** Hedef çapalama: bu farka kadar (dahil) sunucu hedefi %50 yumuşatılır. */
internal const val HEDEF_YUMUSATMA_ESIK_MS = 30_000L

/** Hedef çapalama: bu farkın üzeri büyük sıçrama sayılır ve yeni hedefe snap edilir. */
internal const val HEDEF_SNAP_ESIK_MS = 60_000L

/** Kaybolan otobüsün "az önce geçti" satırı olarak kalma süresi. */
internal const val HAYALET_OTOBUS_SURE_MS = 60_000L

/** Son başarılı çekimden bu süreden fazla geçtiyse veri bayat sayılır. */
internal const val BAYAT_VERI_ESIK_MS = 45_000L

/**
 * Sunucudan gelen hedef varış zamanını (epoch ms) önceki çapalı hedefe göre yumuşatır.
 *
 * Kurallar (`fark = yeniHedefMs - eskiHedefMs`, mutlak değer üzerinden):
 * - `eskiHedefMs == null`: ilk çapa; yeni hedef aynen alınır.
 * - `|fark| <= 30 sn`: hedef, farkın %50'si kadar kaydırılır (`eski + fark / 2`, tam sayı bölme
 *   sıfıra doğru). Poll'lar arası küçük sunucu dalgalanmaları ekranda sıçrama gibi görünmez.
 * - `30 sn < |fark| <= 60 sn`: ara bant; yeni hedef doğrudan kabul edilir (tam düzeltme).
 * - `|fark| > 60 sn`: büyük sıçrama (farklı sefer/araç veya saat kayması); yeni hedefe anında snap edilir.
 *
 * [simdiMs] çağıranın çekim anıdır; sonuç yalnız hedef farkına bağlıdır (imza bütünlüğü için alınır).
 */
@Suppress("UNUSED_PARAMETER")
internal fun hedefEpochHesapla(eskiHedefMs: Long?, yeniHedefMs: Long, simdiMs: Long): Long {
    if (eskiHedefMs == null) return yeniHedefMs
    val fark = yeniHedefMs - eskiHedefMs
    val mutlakFark = abs(fark)
    return when {
        mutlakFark <= HEDEF_YUMUSATMA_ESIK_MS -> eskiHedefMs + fark / 2L
        mutlakFark <= HEDEF_SNAP_ESIK_MS -> yeniHedefMs
        else -> yeniHedefMs
    }
}

/**
 * Sunucu yanıtındaki her öğe için hedef epoch'u hesaplar: `tabanMs + sureSn * 1000`
 * (negatif süre 0'a çekilir) ve aynı anahtarın önceki hedefi varsa [hedefEpochHesapla] ile çapalar.
 * Yeni listede olmayan anahtarlar state'ten düşer; hayalet satırlar geri sayım taşımaz,
 * geri dönen araç taze hedefle başlar.
 */
internal fun <T> hedefleriCapala(
    eskiHedefler: Map<String, Long>,
    ogeler: List<T>,
    tabanMs: Long,
    simdiMs: Long,
    anahtar: (T) -> String,
    sureSn: (T) -> Int,
): Map<String, Long> {
    val sonuc = HashMap<String, Long>(ogeler.size)
    for (oge in ogeler) {
        val eskiHedef = eskiHedefler[anahtar(oge)]
        val yeniHedef = tabanMs + sureSn(oge).coerceAtLeast(0).toLong() * 1000L
        sonuc[anahtar(oge)] = hedefEpochHesapla(eskiHedef, yeniHedef, simdiMs)
    }
    return sonuc
}

/**
 * Hedef epoch ile cihaz saatinden kalan süreyi biçimler.
 * TR: "şimdi", "45 sn", "2 dk 05 sn"; EN: "now", "45 sec", "2 min 05 sec".
 * - Kalan <= 0: şimdi/now
 * - 1..59 sn: 45 sn / 45 sec
 * - >= 60 sn: saniye iki haneli; süre yukarı yuvarlanır, 0 sn gösterilmez.
 */
internal fun kalanSureMetni(hedefEpochMs: Long, simdiMs: Long, dil: Dil = Dil.TR): String {
    val kalanMs = hedefEpochMs - simdiMs
    if (kalanMs <= 0L) return if (dil == Dil.EN) "now" else "şimdi"
    val toplamSn = (kalanMs + 999L) / 1000L
    return if (dil == Dil.EN) {
        if (toplamSn < 60L) "$toplamSn sec"
        else String.format(Locale.US, "%d min %02d sec", toplamSn / 60L, toplamSn % 60L)
    } else {
        if (toplamSn < 60L) "$toplamSn sn"
        else String.format(Locale.US, "%d dk %02d sn", toplamSn / 60L, toplamSn % 60L)
    }
}

/** Widget/liste gibi dakika yuvarlanan kısa kalan metni (TR "5 dk", EN "5 min"). */
internal fun kalanDakikaMetni(hedefEpochMs: Long, simdiMs: Long, dil: Dil = Dil.TR): String {
    val kalanSn = ((hedefEpochMs - simdiMs).coerceAtLeast(0L) + 999L) / 1000L
    if (kalanSn <= 0L) return if (dil == Dil.EN) "now" else "şimdi"
    val dk = (kalanSn + 59L) / 60L
    return if (dil == Dil.EN) "$dk min" else "$dk dk"
}

/** Saniye cinsinden süre metni (TR "45 sn"/"2 dk 05 sn", EN "45 sec"/"2 min 05 sec"). */
internal fun sureMetni(saniye: Int, dil: Dil = Dil.TR): String {
    val sn = saniye.coerceAtLeast(0)
    return if (dil == Dil.EN) {
        if (sn < 60) "$sn sec" else String.format(Locale.US, "%d min %02d sec", sn / 60, sn % 60)
    } else {
        if (sn < 60) "$sn sn" else String.format(Locale.US, "%d dk %02d sn", sn / 60, sn % 60)
    }
}

/** Son başarılı çekimden bu yana kesin olarak 45 sn'den fazla geçtiyse true. */
internal fun bayatMi(sonBasariCekimMs: Long?, simdiMs: Long): Boolean =
    sonBasariCekimMs != null && simdiMs - sonBasariCekimMs > BAYAT_VERI_ESIK_MS

/** Poll'dan düşen otobüsün, kaybolduğu andaki verisi ve zaman damgasıyla hayalet kaydı. */
internal data class HayaletOtobus(
    val anahtar: String,
    val bus: ApproachingBus,
    val kaybolmaMs: Long,
)

/** Hayalet satır, kaybolma anından itibaren [sureMs] boyunca (o an dahil, bitiş anı hariç) geçerlidir. */
internal fun hayaletGecerliMi(
    hayalet: HayaletOtobus,
    simdiMs: Long,
    sureMs: Long = HAYALET_OTOBUS_SURE_MS,
): Boolean = simdiMs >= hayalet.kaybolmaMs && simdiMs - hayalet.kaybolmaMs < sureMs

/**
 * Hayalet listesini bir sonraki başarılı poll'a göre günceller:
 * - Yeni canlıda aynı anahtar varsa hayalet düşer (canlıya döner; çift satır olmaz).
 * - Süresi dolan hayalet atılır.
 * - Önceki canlıda olup yeni canlıda olmayan otobüs, kaybolma zamanı [simdiMs] ile hayalete eklenir.
 * - Zaten hayalet olan anahtarın kaybolma zamanı korunur (poll başına süre sıfırlanmaz).
 */
internal fun hayaletOtobusleriGuncelle(
    mevcutHayaletler: List<HayaletOtobus>,
    oncekiCanli: List<ApproachingBus>,
    yeniCanli: List<ApproachingBus>,
    simdiMs: Long,
    anahtar: (ApproachingBus) -> String,
    sureMs: Long = HAYALET_OTOBUS_SURE_MS,
): List<HayaletOtobus> {
    val yeniAnahtarlar = yeniCanli.mapTo(HashSet()) { anahtar(it) }
    val sonuc = LinkedHashMap<String, HayaletOtobus>()
    for (hayalet in mevcutHayaletler) {
        if (hayalet.anahtar in yeniAnahtarlar) continue
        if (!hayaletGecerliMi(hayalet, simdiMs, sureMs)) continue
        sonuc[hayalet.anahtar] = hayalet
    }
    for (bus in oncekiCanli) {
        val k = anahtar(bus)
        if (k in yeniAnahtarlar || k in sonuc) continue
        sonuc[k] = HayaletOtobus(anahtar = k, bus = bus, kaybolmaMs = simdiMs)
    }
    return sonuc.values.toList()
}
