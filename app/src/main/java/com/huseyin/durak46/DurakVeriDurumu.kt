package com.huseyin.durak46

/** Son başarılı verinin yaşına göre tazelik; eşik canlı ekranlardaki 45 sn bayat kuralıyla aynı. */
enum class VeriTazeligi { YOK, TAZE, BAYAT }

internal data class VeriDurumuOzet(
    val apiSaglik: Boolean,
    val tazelik: VeriTazeligi,
    /** Son başarılı veri kaydının yaşı (ms); kayıt yoksa null. */
    val yasMs: Long?,
)

/**
 * SAF durum türetimi: API sağlığı + son başarılı veri zamanı + şimdi.
 * - Kayıt yoksa YOK.
 * - Yaş > BAYAT_VERI_ESIK_MS (45 sn) ise BAYAT, aksi halde TAZE.
 * Gelecekteki/negatif yaş (saat kayması) 0 kabul edilir.
 */
internal fun veriDurumuTuret(
    simdiMs: Long,
    sonBasariliVeriMs: Long?,
    apiSaglik: Boolean,
    bayatEsikMs: Long = BAYAT_VERI_ESIK_MS,
): VeriDurumuOzet {
    val yas = sonBasariliVeriMs?.let { (simdiMs - it).coerceAtLeast(0L) }
    val tazelik = when {
        yas == null -> VeriTazeligi.YOK
        yas > bayatEsikMs -> VeriTazeligi.BAYAT
        else -> VeriTazeligi.TAZE
    }
    return VeriDurumuOzet(apiSaglik = apiSaglik, tazelik = tazelik, yasMs = yas)
}
