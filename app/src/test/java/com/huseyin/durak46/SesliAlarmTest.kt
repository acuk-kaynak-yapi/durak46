package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SesliAlarmTest {
    @Test
    fun sesliAlarmCumlesiTrHatli() {
        assertEquals(
            "H/1 hattı Ulu Cami durağına yaklaşıyor, 2 dakika kaldı.",
            sesliAlarmCumlesi("H/1", "Ulu Cami", 2, Dil.TR),
        )
    }

    @Test
    fun sesliAlarmCumlesiEnHatli() {
        assertEquals(
            "Line H/1 is approaching Ulu Cami stop, 2 min left.",
            sesliAlarmCumlesi("H/1", "Ulu Cami", 2, Dil.EN),
        )
    }

    @Test
    fun sesliAlarmCumlesiHatKoduYokken() {
        assertEquals(
            "Ulu Cami durağına yaklaşıyor, 1 dakika kaldı.",
            sesliAlarmCumlesi("  ", " Ulu Cami ", 1, Dil.TR),
        )
        assertEquals(
            "Approaching Ulu Cami stop, 5 min left.",
            sesliAlarmCumlesi(null, "Ulu Cami", 5, Dil.EN),
        )
    }

    @Test
    fun sesliAlarmCumlesiKaynakSablonuylaAyni() {
        val tr = SesliAlarmSablonu(
            hatli = "%1\$s hattı %2\$s durağına yaklaşıyor, %3\$d dakika kaldı.",
            hatsiz = "%1\$s durağına yaklaşıyor, %2\$d dakika kaldı.",
        )
        assertEquals(
            sesliAlarmCumlesi("C30", "Şehir Hastanesi", 3, Dil.TR),
            sesliAlarmCumlesi("C30", "Şehir Hastanesi", 3, Dil.TR, tr),
        )
    }

    @Test
    fun sesliAlarmTekSeferOkunur() {
        assertEquals(1, SESLI_ALARM_TEKRAR_SAYISI)
    }

    @Test
    fun ttsDilZinciriIstenenDestekliyseIstenenSecilir() {
        val istenen = Locale.forLanguageTag("tr-TR")
        val secim = ttsDilSecimi(
            istenen = istenen,
            varsayilan = Locale.US,
            destekliDiller = listOf("tr", "en"),
        )
        assertEquals(TtsDilSecimi.Dil(istenen), secim)
    }

    @Test
    fun ttsDilZinciriIstenenYoksaVarsayilanSecilir() {
        val varsayilan = Locale.forLanguageTag("tr-TR")
        val secim = ttsDilSecimi(
            istenen = Locale.GERMAN,
            varsayilan = varsayilan,
            destekliDiller = listOf("tr", "en"),
        )
        assertEquals(TtsDilSecimi.Dil(varsayilan), secim)
    }

    @Test
    fun ttsDilZinciriIstenenVeVarsayilanYoksaUsSecilir() {
        val secim = ttsDilSecimi(
            istenen = Locale.GERMAN,
            varsayilan = Locale.FRENCH,
            destekliDiller = listOf("en"),
        )
        assertEquals(TtsDilSecimi.Dil(Locale.US), secim)
    }

    @Test
    fun ttsDilZinciriHicbiriYoksaSesListesindenUygunSesSecilir() {
        val secim = ttsDilSecimi(
            istenen = Locale.forLanguageTag("tr-TR"),
            varsayilan = Locale.US,
            destekliDiller = emptyList(),
            kullanilabilirSesler = listOf("de-DE", "tr-TR"),
        )
        assertEquals(TtsDilSecimi.Ses("tr"), secim)
    }

    @Test
    fun ttsDilZinciriHicbiriYoksaFallbackDoner() {
        val secim = ttsDilSecimi(
            istenen = Locale.GERMAN,
            varsayilan = Locale.FRENCH,
            destekliDiller = emptyList(),
            kullanilabilirSesler = emptyList(),
        )
        assertEquals(TtsDilSecimi.Yok, secim)
    }

    @Test
    fun ttsZamanAsimlariGoAsyncButcesineSigar() {
        assertTrue(TTS_BASLATMA_ZAMAN_ASIMI_MS + TTS_KONUSMA_ZAMAN_ASIMI_MS <= 10_000L)
        assertTrue(TTS_BASLATMA_ZAMAN_ASIMI_MS + SES_FALLBACK_SURESI_MS <= 10_000L)
    }
}
