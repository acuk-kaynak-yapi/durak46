package com.huseyin.durak46

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Uygulama dili. Bilinmeyen değerler her zaman Türkçe'ye düşer. */
enum class Dil(val kod: String) {
    TR("tr"),
    EN("en");

    fun locale(): Locale = when (this) {
        TR -> Locale.forLanguageTag("tr-TR")
        EN -> Locale.forLanguageTag("en-US")
    }

    companion object {
        fun fromString(ham: String?): Dil {
            val temiz = ham?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                temiz == "en" || temiz.startsWith("en-") || temiz.startsWith("en_") -> EN
                else -> TR
            }
        }
    }
}

/** Tema paleti: Compose renkleri + harita stil/renkleri + widget renkleri. */
data class TemaPaleti(
    val koyu: Boolean,
    val arkaPlan: Color,
    val ustBar: Color,
    val yuzey: Color,
    val panel: Color,
    val birincil: Color,
    val birincilUzeri: Color,
    val ikincilMetin: Color,
    val vurguMetin: Color,
    val solukMetin: Color,
    val metin: Color,
    val metinYumusak: Color,
    val cizgi: Color,
    val uyari: Color,
    val uyariArkaPlan: Color,
    val hata: Color,
    val hataArkaPlan: Color,
    val haritaStilUri: String,
    val haritaArkaPlan: Color,
    val haritaHat: Color,
    val haritaHatHalo: Color,
    val haritaDurak: Color,
    val haritaDurakHalka: Color,
    val haritaHatDurak: Color,
    val haritaKume: Color,
    val haritaKumeCizgi: Color,
    val haritaArac: Color,
    val haritaAracOk: Color,
    val widgetArkaPlan: Color,
    val widgetKenar: Color,
    val widgetMetin: Color,
    val widgetSoluk: Color,
    val widgetVurgu: Color,
    val widgetVurguYazi: Color,
    /** Üst başlık gradyanı ve yazısı; verilmezse ustBar/birincil/metin'den türetilir. */
    val heroBas: Color? = null,
    val heroSon: Color? = null,
    val heroMetin: Color? = null,
    /** Durak simgesi ve hat rozetlerinde dönüşümlü renkler (beyaz yazıya uygun). */
    val renkler: List<Color> = emptyList(),
) {
    /** Aynı anahtar (hat kodu, durak kimliği) her zaman aynı rengi alır. */
    fun rozetRengi(anahtar: String): Color =
        if (renkler.isEmpty()) birincil else renkler[Math.floorMod(anahtar.trim().hashCode(), renkler.size)]

    fun rozetYazisi(): Color = if (renkler.isEmpty()) birincilUzeri else Color.White

    val renkSemasi: ColorScheme
        get() = if (koyu) {
            darkColorScheme(
                primary = birincil,
                onPrimary = birincilUzeri,
                secondary = ikincilMetin,
                onSecondary = arkaPlan,
                background = arkaPlan,
                onBackground = metin,
                surface = yuzey,
                onSurface = metin,
                surfaceVariant = panel,
                onSurfaceVariant = metinYumusak,
                outline = cizgi,
                error = hata,
                onError = Color.White,
            )
        } else {
            lightColorScheme(
                primary = birincil,
                onPrimary = birincilUzeri,
                secondary = vurguMetin,
                onSecondary = Color.White,
                background = arkaPlan,
                onBackground = metin,
                surface = yuzey,
                onSurface = metin,
                surfaceVariant = panel,
                onSurfaceVariant = metinYumusak,
                outline = cizgi,
                error = hata,
                onError = Color.White,
            )
        }
}

private const val HARITA_STIL_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val HARITA_STIL_LIBERTY = "https://tiles.openfreemap.org/styles/liberty"

private val MARAS_RENKLI_PALET = TemaPaleti(
    koyu = false,
    arkaPlan = Color(0xFFF7F4EE),
    ustBar = Color(0xFFFFFFFF),
    yuzey = Color(0xFFFFFFFF),
    panel = Color(0xFFE6F0F2),
    birincil = Color(0xFF17678F),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF15607F),
    vurguMetin = Color(0xFF17678F),
    solukMetin = Color(0xFF5B6670),
    metin = Color(0xFF17252F),
    metinYumusak = Color(0xFF2A3B47),
    cizgi = Color(0xFFDDD6C8),
    uyari = Color(0xFF9A5B00),
    uyariArkaPlan = Color(0xFFFDEFD3),
    hata = Color(0xFFB3382C),
    hataArkaPlan = Color(0xFFFBE3DF),
    haritaStilUri = HARITA_STIL_LIBERTY,
    haritaArkaPlan = Color(0xFFE8E4DA),
    haritaHat = Color(0xFF17678F),
    haritaHatHalo = Color(0xFFFFFFFF),
    haritaDurak = Color(0xFFC0482F),
    haritaDurakHalka = Color(0xFFF2A93B),
    haritaHatDurak = Color(0xFF1F7A63),
    haritaKume = Color(0xFF1F7A63),
    haritaKumeCizgi = Color(0xFFBFE3D7),
    haritaArac = Color(0xFFD9820F),
    haritaAracOk = Color(0xFFFFFFFF),
    widgetArkaPlan = Color(0xFFFFFFFF),
    widgetKenar = Color(0xFFDDD6C8),
    widgetMetin = Color(0xFF17252F),
    widgetSoluk = Color(0xFF5B6670),
    widgetVurgu = Color(0xFF17678F),
    widgetVurguYazi = Color(0xFFFFFFFF),
    heroBas = Color(0xFF155A85),
    heroSon = Color(0xFF1B7A80),
    heroMetin = Color(0xFFFFFFFF),
    renkler = listOf(
        Color(0xFF17678F), // okyanus mavisi
        Color(0xFFC0482F), // mercan
        Color(0xFF1F7A63), // çam yeşili
        Color(0xFF9A5B00), // bakır / safran
        Color(0xFF7A4A82), // mürdüm
    ),
)

private val LACIVERT_GECE_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF0B1220),
    ustBar = Color(0xFF0F1B33),
    yuzey = Color(0xFF111B2E),
    panel = Color(0xFF1B2740),
    birincil = Color(0xFF2563EB),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF93C5FD),
    vurguMetin = Color(0xFF60A5FA),
    solukMetin = Color(0xFF94A3B8),
    metin = Color(0xFFF8FAFC),
    metinYumusak = Color(0xFFE2E8F0),
    cizgi = Color(0xFF1E293B),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF33280F),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF2A1518),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF0B1220),
    haritaHat = Color(0xFF60A5FA),
    haritaHatHalo = Color(0xFFF8FAFC),
    haritaDurak = Color(0xFF2563EB),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFF60A5FA),
    haritaKume = Color(0xFF1D4ED8),
    haritaKumeCizgi = Color(0xFF93C5FD),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF0B1220),
    widgetArkaPlan = Color(0xFF0F1B33),
    widgetKenar = Color(0xFF1E293B),
    widgetMetin = Color(0xFFF8FAFC),
    widgetSoluk = Color(0xFF94A3B8),
    widgetVurgu = Color(0xFF2563EB),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val SAF_GECE_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF000000),
    ustBar = Color(0xFF0A0A0A),
    yuzey = Color(0xFF080808),
    panel = Color(0xFF141414),
    birincil = Color(0xFF3B82F6),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF93C5FD),
    vurguMetin = Color(0xFF60A5FA),
    solukMetin = Color(0xFFA1A1AA),
    metin = Color(0xFFF8FAFC),
    metinYumusak = Color(0xFFE4E4E7),
    cizgi = Color(0xFF27272A),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF2E2308),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF2A1518),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF000000),
    haritaHat = Color(0xFF60A5FA),
    haritaHatHalo = Color(0xFFF8FAFC),
    haritaDurak = Color(0xFF3B82F6),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFF60A5FA),
    haritaKume = Color(0xFF1D4ED8),
    haritaKumeCizgi = Color(0xFF93C5FD),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF000000),
    widgetArkaPlan = Color(0xFF000000),
    widgetKenar = Color(0xFF27272A),
    widgetMetin = Color(0xFFF8FAFC),
    widgetSoluk = Color(0xFFA1A1AA),
    widgetVurgu = Color(0xFF2563EB),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val ACIK_MAVI_PALET = TemaPaleti(
    koyu = false,
    arkaPlan = Color(0xFFF4F7FB),
    ustBar = Color(0xFFFFFFFF),
    yuzey = Color(0xFFFFFFFF),
    panel = Color(0xFFEAF2FB),
    birincil = Color(0xFF1D4ED8),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF1E40AF),
    vurguMetin = Color(0xFF1D4ED8),
    solukMetin = Color(0xFF475569),
    metin = Color(0xFF0F172A),
    metinYumusak = Color(0xFF1E293B),
    cizgi = Color(0xFFCBD5E1),
    uyari = Color(0xFFB45309),
    uyariArkaPlan = Color(0xFFFEF3C7),
    hata = Color(0xFFB91C1C),
    hataArkaPlan = Color(0xFFFEE2E2),
    haritaStilUri = HARITA_STIL_LIBERTY,
    haritaArkaPlan = Color(0xFFD9E2EC),
    haritaHat = Color(0xFF1D4ED8),
    haritaHatHalo = Color(0xFFF8FAFC),
    haritaDurak = Color(0xFF1D4ED8),
    haritaDurakHalka = Color(0xFFB45309),
    haritaHatDurak = Color(0xFF1E40AF),
    haritaKume = Color(0xFF1E40AF),
    haritaKumeCizgi = Color(0xFFBFD3F7),
    haritaArac = Color(0xFFC2410C),
    haritaAracOk = Color(0xFFFFFFFF),
    widgetArkaPlan = Color(0xFFFFFFFF),
    widgetKenar = Color(0xFFCBD5E1),
    widgetMetin = Color(0xFF0F172A),
    widgetSoluk = Color(0xFF475569),
    widgetVurgu = Color(0xFF1D4ED8),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val TURKUAZ_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF042F2E),
    ustBar = Color(0xFF083B38),
    yuzey = Color(0xFF063431),
    panel = Color(0xFF0F4C4A),
    birincil = Color(0xFF2DD4BF),
    birincilUzeri = Color(0xFF042F2E),
    ikincilMetin = Color(0xFF99F6E4),
    vurguMetin = Color(0xFF5EEAD4),
    solukMetin = Color(0xFFA9BCCB),
    metin = Color(0xFFF0FDFA),
    metinYumusak = Color(0xFFD1FAE5),
    cizgi = Color(0xFF115E59),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF3A2C0A),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF2A1518),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF042F2E),
    haritaHat = Color(0xFF5EEAD4),
    haritaHatHalo = Color(0xFFF0FDFA),
    haritaDurak = Color(0xFF0F766E),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFF5EEAD4),
    haritaKume = Color(0xFF115E59),
    haritaKumeCizgi = Color(0xFF5EEAD4),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF042F2E),
    widgetArkaPlan = Color(0xFF083B38),
    widgetKenar = Color(0xFF115E59),
    widgetMetin = Color(0xFFF0FDFA),
    widgetSoluk = Color(0xFF94A3B8),
    widgetVurgu = Color(0xFF0F766E),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val MOR_AKSAM_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF1A1025),
    ustBar = Color(0xFF241633),
    yuzey = Color(0xFF21142F),
    panel = Color(0xFF2D1B40),
    birincil = Color(0xFF9333EA),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFFD8B4FE),
    vurguMetin = Color(0xFFC084FC),
    solukMetin = Color(0xFFA1A1AA),
    metin = Color(0xFFFAF5FF),
    metinYumusak = Color(0xFFEDE9FE),
    cizgi = Color(0xFF3B2A4F),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF33280F),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF2A1518),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF1A1025),
    haritaHat = Color(0xFFC084FC),
    haritaHatHalo = Color(0xFFFAF5FF),
    haritaDurak = Color(0xFF7E22CE),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFFC084FC),
    haritaKume = Color(0xFF6B21A8),
    haritaKumeCizgi = Color(0xFFD8B4FE),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF1A1025),
    widgetArkaPlan = Color(0xFF241633),
    widgetKenar = Color(0xFF3B2A4F),
    widgetMetin = Color(0xFFFAF5FF),
    widgetSoluk = Color(0xFFA1A1AA),
    widgetVurgu = Color(0xFF9333EA),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val ORMAN_YESILI_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF061A12),
    ustBar = Color(0xFF0A241A),
    yuzey = Color(0xFF0A2118),
    panel = Color(0xFF0E3224),
    birincil = Color(0xFF22C55E),
    birincilUzeri = Color(0xFF052E16),
    ikincilMetin = Color(0xFF86EFAC),
    vurguMetin = Color(0xFF86EFAC),
    solukMetin = Color(0xFFA7B8AE),
    metin = Color(0xFFF0FDF4),
    metinYumusak = Color(0xFFDCFCE7),
    cizgi = Color(0xFF1B4332),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF33280F),
    hata = Color(0xFFFCA5A5),
    hataArkaPlan = Color(0xFF3B1A1A),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF061A12),
    haritaHat = Color(0xFF86EFAC),
    haritaHatHalo = Color(0xFFF0FDF4),
    haritaDurak = Color(0xFF15803D),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFF86EFAC),
    haritaKume = Color(0xFF166534),
    haritaKumeCizgi = Color(0xFF86EFAC),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF052E16),
    widgetArkaPlan = Color(0xFF0A1F16),
    widgetKenar = Color(0xFF1B4332),
    widgetMetin = Color(0xFFF0FDF4),
    widgetSoluk = Color(0xFFA7B8AE),
    widgetVurgu = Color(0xFF15803D),
    widgetVurguYazi = Color(0xFFFFFFFF),
)


private val GUN_BATIMI_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF1C0F08),
    ustBar = Color(0xFF26160B),
    yuzey = Color(0xFF22130A),
    panel = Color(0xFF3A2213),
    birincil = Color(0xFFF97316),
    birincilUzeri = Color(0xFF1C0F08),
    ikincilMetin = Color(0xFFFDBA74),
    vurguMetin = Color(0xFFFB923C),
    solukMetin = Color(0xFFD6B8A0),
    metin = Color(0xFFFFF7ED),
    metinYumusak = Color(0xFFFFE4CC),
    cizgi = Color(0xFF4A2C18),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF3A2A0C),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF3A1A18),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF1C0F08),
    haritaHat = Color(0xFFFB923C),
    haritaHatHalo = Color(0xFFFFF7ED),
    haritaDurak = Color(0xFFEA580C),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFFFB923C),
    haritaKume = Color(0xFF9A3412),
    haritaKumeCizgi = Color(0xFFFDBA74),
    haritaArac = Color(0xFFFACC15),
    haritaAracOk = Color(0xFF1C0F08),
    widgetArkaPlan = Color(0xFF26160B),
    widgetKenar = Color(0xFF4A2C18),
    widgetMetin = Color(0xFFFFF7ED),
    widgetSoluk = Color(0xFFD6B8A0),
    widgetVurgu = Color(0xFFC2410C),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val ALTIN_GECE_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF070D1C),
    ustBar = Color(0xFF0B1428),
    yuzey = Color(0xFF0A1222),
    panel = Color(0xFF13203A),
    birincil = Color(0xFFD4AF37),
    birincilUzeri = Color(0xFF070D1C),
    ikincilMetin = Color(0xFFE7D08A),
    vurguMetin = Color(0xFFF0C75E),
    solukMetin = Color(0xFFA8B0C0),
    metin = Color(0xFFFDFBF3),
    metinYumusak = Color(0xFFF3E9C9),
    cizgi = Color(0xFF233252),
    uyari = Color(0xFFFBBF24),
    uyariArkaPlan = Color(0xFF33280F),
    hata = Color(0xFFF87171),
    hataArkaPlan = Color(0xFF2A1518),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF070D1C),
    haritaHat = Color(0xFFE7C35B),
    haritaHatHalo = Color(0xFFFDFBF3),
    haritaDurak = Color(0xFFB8860B),
    haritaDurakHalka = Color(0xFFFBBF24),
    haritaHatDurak = Color(0xFFE7C35B),
    haritaKume = Color(0xFF8A6A1F),
    haritaKumeCizgi = Color(0xFFE7D08A),
    haritaArac = Color(0xFFF59E0B),
    haritaAracOk = Color(0xFF070D1C),
    widgetArkaPlan = Color(0xFF0B1428),
    widgetKenar = Color(0xFF233252),
    widgetMetin = Color(0xFFFDFBF3),
    widgetSoluk = Color(0xFFA8B0C0),
    widgetVurgu = Color(0xFFB8860B),
    widgetVurguYazi = Color(0xFF070D1C),
)

private val MONOKROM_PALET = TemaPaleti(
    koyu = true,
    arkaPlan = Color(0xFF0E0E0E),
    ustBar = Color(0xFF161616),
    yuzey = Color(0xFF131313),
    panel = Color(0xFF222222),
    birincil = Color(0xFFA3A3A3),
    birincilUzeri = Color(0xFF0E0E0E),
    ikincilMetin = Color(0xFFD4D4D4),
    vurguMetin = Color(0xFFE5E5E5),
    solukMetin = Color(0xFF9A9A9A),
    metin = Color(0xFFFAFAFA),
    metinYumusak = Color(0xFFE5E5E5),
    cizgi = Color(0xFF2E2E2E),
    uyari = Color(0xFFE5C07B),
    uyariArkaPlan = Color(0xFF2E2818),
    hata = Color(0xFFE88A8A),
    hataArkaPlan = Color(0xFF2E1A1A),
    haritaStilUri = HARITA_STIL_DARK,
    haritaArkaPlan = Color(0xFF0E0E0E),
    haritaHat = Color(0xFFD4D4D4),
    haritaHatHalo = Color(0xFFFAFAFA),
    haritaDurak = Color(0xFFA3A3A3),
    haritaDurakHalka = Color(0xFFE5C07B),
    haritaHatDurak = Color(0xFFD4D4D4),
    haritaKume = Color(0xFF525252),
    haritaKumeCizgi = Color(0xFFD4D4D4),
    haritaArac = Color(0xFFE5C07B),
    haritaAracOk = Color(0xFF0E0E0E),
    widgetArkaPlan = Color(0xFF161616),
    widgetKenar = Color(0xFF2E2E2E),
    widgetMetin = Color(0xFFFAFAFA),
    widgetSoluk = Color(0xFF9A9A9A),
    widgetVurgu = Color(0xFF525252),
    widgetVurguYazi = Color(0xFFFAFAFA),
)

private val TOPRAK_KAHVE_PALET = TemaPaleti(
    koyu = false,
    arkaPlan = Color(0xFFF7F1E8),
    ustBar = Color(0xFFFFFBF5),
    yuzey = Color(0xFFFFFDF9),
    panel = Color(0xFFEFE2D2),
    birincil = Color(0xFF7C4A21),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF6B3F1D),
    vurguMetin = Color(0xFF8B5A2B),
    solukMetin = Color(0xFF5E4B3A),
    metin = Color(0xFF2B1D12),
    metinYumusak = Color(0xFF3D2A1A),
    cizgi = Color(0xFFD8C3AC),
    uyari = Color(0xFF9A5B00),
    uyariArkaPlan = Color(0xFFFCEBD0),
    hata = Color(0xFFB3261E),
    hataArkaPlan = Color(0xFFFBE3E1),
    haritaStilUri = HARITA_STIL_LIBERTY,
    haritaArkaPlan = Color(0xFFE6D8C6),
    haritaHat = Color(0xFF7C4A21),
    haritaHatHalo = Color(0xFFFFFDF9),
    haritaDurak = Color(0xFF7C4A21),
    haritaDurakHalka = Color(0xFF9A5B00),
    haritaHatDurak = Color(0xFF6B3F1D),
    haritaKume = Color(0xFF5C3617),
    haritaKumeCizgi = Color(0xFFD8BEA0),
    haritaArac = Color(0xFFB45309),
    haritaAracOk = Color(0xFFFFFFFF),
    widgetArkaPlan = Color(0xFFFFFBF5),
    widgetKenar = Color(0xFFD8C3AC),
    widgetMetin = Color(0xFF2B1D12),
    widgetSoluk = Color(0xFF5E4B3A),
    widgetVurgu = Color(0xFF7C4A21),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val SEKER_PEMBE_PALET = TemaPaleti(
    koyu = false,
    arkaPlan = Color(0xFFFDF2F6),
    ustBar = Color(0xFFFFF8FB),
    yuzey = Color(0xFFFFFBFD),
    panel = Color(0xFFFAE1EB),
    birincil = Color(0xFFBE185D),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF9D174D),
    vurguMetin = Color(0xFFDB2777),
    solukMetin = Color(0xFF7A5A67),
    metin = Color(0xFF3B1422),
    metinYumusak = Color(0xFF5A2438),
    cizgi = Color(0xFFF3C9DA),
    uyari = Color(0xFF9A5B00),
    uyariArkaPlan = Color(0xFFFCEBD0),
    hata = Color(0xFFB3261E),
    hataArkaPlan = Color(0xFFFBE3E1),
    haritaStilUri = HARITA_STIL_LIBERTY,
    haritaArkaPlan = Color(0xFFF3DCE5),
    haritaHat = Color(0xFFBE185D),
    haritaHatHalo = Color(0xFFFFFBFD),
    haritaDurak = Color(0xFFBE185D),
    haritaDurakHalka = Color(0xFF9A5B00),
    haritaHatDurak = Color(0xFF9D174D),
    haritaKume = Color(0xFF9D174D),
    haritaKumeCizgi = Color(0xFFF3C9DA),
    haritaArac = Color(0xFFC2410C),
    haritaAracOk = Color(0xFFFFFFFF),
    widgetArkaPlan = Color(0xFFFFF8FB),
    widgetKenar = Color(0xFFF3C9DA),
    widgetMetin = Color(0xFF3B1422),
    widgetSoluk = Color(0xFF7A5A67),
    widgetVurgu = Color(0xFFBE185D),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

private val MERCAN_PALET = TemaPaleti(
    koyu = false,
    arkaPlan = Color(0xFFFFF8F1),
    ustBar = Color(0xFFFFFCF7),
    yuzey = Color(0xFFFFFDFB),
    panel = Color(0xFFFFE6D9),
    birincil = Color(0xFFB93C2E),
    birincilUzeri = Color(0xFFFFFFFF),
    ikincilMetin = Color(0xFF9C3A2E),
    vurguMetin = Color(0xFFB93C2E),
    solukMetin = Color(0xFF6B4A3E),
    metin = Color(0xFF2E1A14),
    metinYumusak = Color(0xFF44261E),
    cizgi = Color(0xFFF2CDBE),
    uyari = Color(0xFF9A5B00),
    uyariArkaPlan = Color(0xFFFCEBD0),
    hata = Color(0xFFB3261E),
    hataArkaPlan = Color(0xFFFBE3E1),
    haritaStilUri = HARITA_STIL_LIBERTY,
    haritaArkaPlan = Color(0xFFF2DDD2),
    haritaHat = Color(0xFFB93C2E),
    haritaHatHalo = Color(0xFFFFFDFB),
    haritaDurak = Color(0xFFB93C2E),
    haritaDurakHalka = Color(0xFF9A5B00),
    haritaHatDurak = Color(0xFF9C3A2E),
    haritaKume = Color(0xFF8E2F24),
    haritaKumeCizgi = Color(0xFFF2CDBE),
    haritaArac = Color(0xFFB45309),
    haritaAracOk = Color(0xFFFFFFFF),
    widgetArkaPlan = Color(0xFFFFFCF7),
    widgetKenar = Color(0xFFF2CDBE),
    widgetMetin = Color(0xFF2E1A14),
    widgetSoluk = Color(0xFF6B4A3E),
    widgetVurgu = Color(0xFFB93C2E),
    widgetVurguYazi = Color(0xFFFFFFFF),
)

enum class DurakTemasi(val anahtar: String) {
    MARAS_RENKLI("maras_renkli"),
    LACIVERT_GECE("lacivert_gece"),
    SAF_GECE("saf_gece"),
    ACIK_MAVI("acik_mavi"),
    TURKUAZ("turkuaz"),
    MOR_AKSAM("mor_aksam"),
    ORMAN_YESILI("orman_yesili"),
    GUN_BATIMI("gun_batimi"),
    ALTIN_GECE("altin_gece"),
    MONOKROM("monokrom"),
    TOPRAK_KAHVE("toprak_kahve"),
    SEKER_PEMBE("seker_pembe"),
    MERCAN("mercan");

    val palet: TemaPaleti
        get() = when (this) {
            MARAS_RENKLI -> MARAS_RENKLI_PALET
            LACIVERT_GECE -> LACIVERT_GECE_PALET
            SAF_GECE -> SAF_GECE_PALET
            ACIK_MAVI -> ACIK_MAVI_PALET
            TURKUAZ -> TURKUAZ_PALET
            MOR_AKSAM -> MOR_AKSAM_PALET
            ORMAN_YESILI -> ORMAN_YESILI_PALET
            GUN_BATIMI -> GUN_BATIMI_PALET
            ALTIN_GECE -> ALTIN_GECE_PALET
            MONOKROM -> MONOKROM_PALET
            TOPRAK_KAHVE -> TOPRAK_KAHVE_PALET
            SEKER_PEMBE -> SEKER_PEMBE_PALET
            MERCAN -> MERCAN_PALET
        }

    companion object {
        val varsayilan: DurakTemasi = MARAS_RENKLI

        fun fromString(ham: String?): DurakTemasi {
            val temiz = ham?.trim()?.lowercase(Locale.ROOT)
            return entries.firstOrNull { it.anahtar == temiz } ?: varsayilan
        }
    }
}

internal val LocalDurakPalet = staticCompositionLocalOf { DurakTemasi.varsayilan.palet }
internal val LocalDurakDil = staticCompositionLocalOf { Dil.TR }

/**
 * Görsel yenileme ölçek sabitleri (dp). Tema paletleri (taupe) aynen korunur;
 * ekranlar yalnızca bu sabitleri kullanır. Hap şekli için %50 köşe kullanılır.
 */
internal object DurakOlcek {
    // Yarıçaplar
    const val koseKucuk = 12
    const val koseKart = 20
    const val koseBuyuk = 24
    const val koseHero = 28
    const val koseHapYuzde = 50

    // Aralıklar
    const val boslukXs = 4
    const val boslukS = 8
    const val boslukM = 12
    const val boslukL = 16
    const val boslukXl = 24
}

@Composable
internal fun DurakTemaSaglayici(
    tema: DurakTemasi,
    dil: Dil,
    icerik: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDurakPalet provides tema.palet,
        LocalDurakDil provides dil,
        content = icerik,
    )
}

// Eski isimlerin composable karşılıkları (mevcut ekran koduyla uyum için).
internal val Palet: TemaPaleti
    @Composable get() = LocalDurakPalet.current

internal val Lacivert: Color
    @Composable get() = Palet.arkaPlan
internal val UstBarRengi: Color
    @Composable get() = Palet.ustBar
internal val PanelRengi: Color
    @Composable get() = Palet.panel
internal val Mavi: Color
    @Composable get() = Palet.birincil
internal val AcikMavi: Color
    @Composable get() = Palet.ikincilMetin
internal val MaviMetin: Color
    @Composable get() = Palet.vurguMetin
internal val SolukMetin: Color
    @Composable get() = Palet.solukMetin
internal val CizgiRengi: Color
    @Composable get() = Palet.cizgi
internal val UyariSari: Color
    @Composable get() = Palet.uyari
internal val HataKirmizi: Color
    @Composable get() = Palet.hata
internal val MetinRengi: Color
    @Composable get() = Palet.metin
internal val DugmeYazi: Color
    @Composable get() = Palet.birincilUzeri

/** Tema anahtarına göre string kaynağı (İngilizce adı values-en'den gelir). */
internal fun temaAdRes(tema: DurakTemasi): Int = when (tema) {
    DurakTemasi.MARAS_RENKLI -> R.string.tema_maras_renkli
    DurakTemasi.LACIVERT_GECE -> R.string.tema_lacivert_gece
    DurakTemasi.SAF_GECE -> R.string.tema_saf_gece
    DurakTemasi.ACIK_MAVI -> R.string.tema_acik_mavi
    DurakTemasi.TURKUAZ -> R.string.tema_turkuaz
    DurakTemasi.MOR_AKSAM -> R.string.tema_mor_aksam
    DurakTemasi.ORMAN_YESILI -> R.string.tema_orman_yesili
    DurakTemasi.GUN_BATIMI -> R.string.tema_gun_batimi
    DurakTemasi.ALTIN_GECE -> R.string.tema_altin_gece
    DurakTemasi.MONOKROM -> R.string.tema_monokrom
    DurakTemasi.TOPRAK_KAHVE -> R.string.tema_toprak_kahve
    DurakTemasi.SEKER_PEMBE -> R.string.tema_seker_pembe
    DurakTemasi.MERCAN -> R.string.tema_mercan
}

/** Ayarların kalıcı deposu: SharedPreferences("durak46_ayarlar"). */
internal object AyarlarDeposu {
    const val PREFS = "durak46_ayarlar"
    private const val ANAHTAR_TEMA = "tema"
    private const val ANAHTAR_DIL = "dil"
    private const val ANAHTAR_OFFLINE_OTO = "offline_oto"
    private const val ANAHTAR_HAVA_OTO = "hava_oto"
    private const val ANAHTAR_SESLI_ALARM = "sesli_alarm"
    private const val ANAHTAR_YOLCU_TIPI = "yolcu_tipi"

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun tema(context: Context): DurakTemasi =
        runCatching { DurakTemasi.fromString(prefs(context).getString(ANAHTAR_TEMA, null)) }
            .getOrDefault(DurakTemasi.varsayilan)

    fun temaKaydet(context: Context, tema: DurakTemasi) {
        runCatching { prefs(context).edit().putString(ANAHTAR_TEMA, tema.anahtar).apply() }
    }

    fun dil(context: Context): Dil =
        runCatching { Dil.fromString(prefs(context).getString(ANAHTAR_DIL, null)) }
            .getOrDefault(Dil.TR)

    fun dilKaydet(context: Context, dil: Dil) {
        runCatching { prefs(context).edit().putString(ANAHTAR_DIL, dil.kod).apply() }
    }

    /** Çevrimdışı model meta kontrolü otomatik çalışsın mı? (varsayılan açık) */
    fun cevrimdisiOto(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(ANAHTAR_OFFLINE_OTO, true) }.getOrDefault(true)

    fun cevrimdisiOtoKaydet(context: Context, acik: Boolean) {
        runCatching { prefs(context).edit().putBoolean(ANAHTAR_OFFLINE_OTO, acik).apply() }
    }

    /** Hava durumu pazar 04:00 otomatik indirilsin mi? (varsayılan açık) */
    fun havaOto(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(ANAHTAR_HAVA_OTO, true) }.getOrDefault(true)

    fun havaOtoKaydet(context: Context, acik: Boolean) {
        runCatching { prefs(context).edit().putBoolean(ANAHTAR_HAVA_OTO, acik).apply() }
    }

    /** "Yaklaşınca bildir" alarmında sesli okuma; varsayılan kapalı (kullanıcı kontrolünde). */
    fun sesliAlarm(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(ANAHTAR_SESLI_ALARM, false) }.getOrDefault(false)

    fun sesliAlarmKaydet(context: Context, acik: Boolean) {
        runCatching { prefs(context).edit().putBoolean(ANAHTAR_SESLI_ALARM, acik).apply() }
    }

    /** Yolculuk ücreti için kişi tipi; ana ekrandaki çiplerden seçilir, varsayılan Tam. */
    fun yolcuTipi(context: Context): YolcuTipi =
        runCatching {
            YolcuTipi.fromString(prefs(context).getString(ANAHTAR_YOLCU_TIPI, null))
        }.getOrDefault(YolcuTipi.TAM)

    fun yolcuTipiKaydet(context: Context, tip: YolcuTipi) {
        runCatching { prefs(context).edit().putString(ANAHTAR_YOLCU_TIPI, tip.anahtar).apply() }
    }
}

/** Yerel ayar (dil) uygulama yardımcıları: AppCompat yok, updateConfiguration kullanılmaz. */
internal object DurakDilYardimcisi {
    private const val IKON = "com.huseyin.durak46.dil"

    /**
     * createConfigurationContext ile yeni bir Context üretir; mevcut context zaten istenen
     * dildeyse aynı nesneyi döner. Global Configuration.updateConfiguration çağrılmaz.
     */
    fun yerellestirilmisContext(context: Context, dil: Dil = AyarlarDeposu.dil(context)): Context {
        val istenen = dil.locale()
        val mevcut = context.resources.configuration.locales[0]
        if (mevcut != null && mevcut.language == istenen.language) return context
        return runCatching {
            val yeni = Configuration(context.resources.configuration)
            yeni.setLocale(istenen)
            yeni.setLayoutDirection(istenen)
            context.createConfigurationContext(yeni)
        }.getOrDefault(context)
    }

    fun metin(context: Context, kaynakId: Int, vararg args: Any): String {
        val c = yerellestirilmisContext(context)
        return try {
            if (args.isEmpty()) c.getString(kaynakId) else c.getString(kaynakId, *args)
        } catch (_: Throwable) {
            c.getString(kaynakId)
        }
    }
}

internal val Dil.lokal: Locale get() = locale()

/** Pazar 04:00 (Europe/Istanbul) hedefine kalan milisaniye; hedef geçmişteyse sonraki pazar. */
internal fun pazar0400KalanMs(
    nowMs: Long,
    bolge: ZoneId = ZoneId.of("Europe/Istanbul"),
): Long {
    val simdi = Instant.ofEpochMilli(nowMs).atZone(bolge)
    var hedef = simdi.toLocalDate()
        .with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        .atTime(LocalTime.of(4, 0))
        .atZone(bolge)
    if (!hedef.isAfter(simdi)) {
        hedef = hedef.plusWeeks(1)
    }
    return Duration.between(simdi, hedef).toMillis().coerceAtLeast(0L)
}

internal fun Color.argbInt(): Int = toArgb()
