package com.huseyin.durak46

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemaTest {
    @Test
    fun herTemaGecerliPaletDondurur() {
        assertEquals(13, DurakTemasi.entries.size)
        for (tema in DurakTemasi.entries) {
            val p = tema.palet
            assertTrue("${tema.anahtar} haritaStilUri bos", p.haritaStilUri.isNotBlank())
            val beklenenStil = if (p.koyu) {
                "https://tiles.openfreemap.org/styles/dark"
            } else {
                "https://tiles.openfreemap.org/styles/liberty"
            }
            assertEquals(
                "${tema.anahtar} harita stili koyu/acik bayragiyla uyusmali",
                beklenenStil,
                p.haritaStilUri,
            )
            listOf(
                p.arkaPlan, p.ustBar, p.yuzey, p.panel, p.birincil, p.birincilUzeri,
                p.metin, p.metinYumusak, p.haritaArkaPlan, p.haritaHat, p.haritaDurak,
                p.widgetArkaPlan, p.widgetMetin, p.widgetVurgu, p.widgetVurguYazi,
            ).forEach { renk ->
                assertTrue("${tema.anahtar} renk alfa 1 olmali", renk.alpha == 1f)
            }
        }
    }

    @Test
    fun temaFromStringTumAnahtarlarlaRoundtrip() {
        for (tema in DurakTemasi.entries) {
            assertEquals(tema, DurakTemasi.fromString(tema.anahtar))
            assertEquals(tema, DurakTemasi.fromString(" ${tema.anahtar.uppercase()} "))
        }
        assertEquals(DurakTemasi.varsayilan, DurakTemasi.fromString("yok_boyle_tema"))
    }

    @Test
    fun birincilRenklerBirbirindenFarkli() {
        val renkler = DurakTemasi.entries.map { it.palet.birincil }
        assertEquals(DurakTemasi.entries.size, renkler.toSet().size)
    }

    @Test
    fun metinArkaPlanKontrastiOkunabilir() {
        // Esik: WCAG AA normal metin 4.5:1 (metin/arkaPlan, metin/yuzey, metinYumusak/panel);
        // birincil buton yazisi icin WCAG AA buyuk/kalin metin esigi 3.0:1.
        for (tema in DurakTemasi.entries) {
            val p = tema.palet
            assertTrue(
                "${tema.anahtar} metin/arkaPlan kontrasti < 4.5",
                kontrast(p.metin, p.arkaPlan) >= 4.5,
            )
            assertTrue(
                "${tema.anahtar} metin/yuzey kontrasti < 4.5",
                kontrast(p.metin, p.yuzey) >= 4.5,
            )
            assertTrue(
                "${tema.anahtar} metinYumusak/panel kontrasti < 4.5",
                kontrast(p.metinYumusak, p.panel) >= 4.5,
            )
            assertTrue(
                "${tema.anahtar} birincilUzeri/birincil kontrasti < 3.0",
                kontrast(p.birincilUzeri, p.birincil) >= 3.0,
            )
        }
    }

    @Test
    fun uyariSolukVeRozetKontrastiOkunabilir() {
        for (tema in DurakTemasi.entries) {
            val p = tema.palet
            assertTrue("${tema.anahtar} uyari < 4.5", kontrast(p.uyari, p.uyariArkaPlan) >= 4.5)
            assertTrue("${tema.anahtar} solukMetin/panel < 4.5", kontrast(p.solukMetin, p.panel) >= 4.5)
            assertTrue(
                "${tema.anahtar} widget rozeti < 4.5",
                kontrast(p.widgetVurguYazi, p.widgetVurgu) >= 4.5,
            )
        }
    }

    private fun kontrast(a: Color, b: Color): Double {
        val la = bagilParlaklik(a)
        val lb = bagilParlaklik(b)
        val acik = maxOf(la, lb)
        val koyu = minOf(la, lb)
        return (acik + 0.05) / (koyu + 0.05)
    }

    private fun bagilParlaklik(c: Color): Double {
        fun kanal(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.04045) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * kanal(c.red) + 0.7152 * kanal(c.green) + 0.0722 * kanal(c.blue)
    }
}
