package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime
import java.util.Locale

class YolculukSafTest {

    // --- journeys URL ve parametreleri ---

    @Test
    fun `journeys url tum zorunlu parametreleri tasir`() {
        val url = yolculukUrl(
            baseUrl = "https://mithrixa.com/ulasim-api",
            fromStopId = 4732,
            toStopId = 4609,
            walkingMeters = 1500,
            waitingMinutes = 20,
            zaman = YolZamani(day = 4, hour = 21, minute = 7),
        )
        assertEquals(
            "https://mithrixa.com/ulasim-api/v1/journeys" +
                "?from_stop_id=4732&to_stop_id=4609&walking_meters=1500" +
                "&waiting_minutes=20&day=4&hour=21&minute=7",
            url,
        )
    }

    @Test
    fun `journeys url yedek yurume mesafesini de degistirir`() {
        val url = yolculukUrl(
            baseUrl = "https://mithrixa.com/ulasim-api",
            fromStopId = 1,
            toStopId = 2,
            walkingMeters = 3000,
            waitingMinutes = 20,
            zaman = YolZamani(day = 0, hour = 0, minute = 59),
        )
        assertTrue(url.contains("walking_meters=3000"))
        assertTrue(url.contains("day=0&hour=0&minute=59"))
    }

    // --- epoch -> Europe/Istanbul ---

    private fun epoch(zaman: String): Long = OffsetDateTime.parse(zaman).toInstant().toEpochMilli()

    @Test
    fun `yol zamani epochu istanbul saatine cevirir`() {
        // UTC 22:30 = Istanbul ertesi gun 01:30 (UTC+3 sabit)
        val z = yolZamani(epoch("2026-12-31T22:30:00Z"))
        assertEquals(5, z.day) // 1 Ocak 2027 Cuma
        assertEquals(1, z.hour)
        assertEquals(30, z.minute)
    }

    @Test
    fun `yol zamani pazar gunu sifir dondurur`() {
        assertEquals(0, yolZamani(epoch("2026-12-27T12:00:00+03:00")).day)
        assertEquals(1, yolZamani(epoch("2026-12-28T00:00:00+03:00")).day)
        assertEquals(6, yolZamani(epoch("2027-01-02T23:59:00+03:00")).day)
    }

    @Test
    fun `yol zamani bolge parametresiyle degisir`() {
        val ms = epoch("2026-12-31T22:30:00Z")
        val ist = yolZamani(ms)
        val utc = yolZamani(ms, java.time.ZoneOffset.UTC)
        assertEquals(5, ist.day)
        assertEquals(1, ist.hour)
        assertEquals(4, utc.day)
        assertEquals(22, utc.hour)
    }

    // --- hata zarfı: {code:0,"",""} hata degil ---

    @Test
    fun `bos hata zarfi gercek hata sayilmaz`() {
        val bos = YolHatasi(code = 0, detail = "", message = "")
        assertFalse(yolHatasiGecerliMi(bos))
        assertFalse(yolHatasiGecerliMi(null))
        assertFalse(yolHatasiGecerliMi(YolHatasi(0, "   ", "  ")))
        assertFalse(YolSonucu(emptyList(), bos).hataVar)
        assertEquals("", YolSonucu(emptyList(), bos).hataMesaji)
    }

    @Test
    fun `kod veya mesaj doluysa gercek hatadir`() {
        assertTrue(yolHatasiGecerliMi(YolHatasi(code = 404, detail = "", message = "")))
        assertTrue(yolHatasiGecerliMi(YolHatasi(code = 0, detail = "", message = "hata")))
        assertTrue(yolHatasiGecerliMi(YolHatasi(code = 0, detail = "ayrinti", message = "")))
        assertTrue(YolSonucu(emptyList(), YolHatasi(0, "x", "")).hataVar)
    }

    @Test
    fun `gercek hata yoksa hata mesaji bostur`() {
        assertEquals("", YolSonucu(emptyList(), null).hataMesaji)
        assertEquals("", YolSonucu(emptyList(), YolHatasi()).hataMesaji)
    }

    // --- 3000 m tekrari yalniz bos sonuc + gercek hata yokken ---

    @Test
    fun `bos alternatif ve hata yoksa 3000 m tekrari gerekir`() {
        assertTrue(yolRetryGerekliMi(YolSonucu(emptyList(), null)))
        assertTrue(yolRetryGerekliMi(YolSonucu(emptyList(), YolHatasi(0, "", ""))))
    }

    @Test
    fun `alternatif veya gercek hata varsa 3000 m tekrari yapilmaz`() {
        assertFalse(yolRetryGerekliMi(YolSonucu(listOf(YolAlternatifi()), null)))
        assertFalse(yolRetryGerekliMi(YolSonucu(listOf(YolAlternatifi()), YolHatasi(0, "", ""))))
        assertFalse(yolRetryGerekliMi(YolSonucu(emptyList(), YolHatasi(404, "", "yok"))))
        assertFalse(yolRetryGerekliMi(YolSonucu(emptyList(), YolHatasi(0, "detay", ""))))
    }

    // --- direkt hat ortaklik ---

    @Test
    fun `ortak hat kodu isletme onekinden bagimsiz bulunur`() {
        assertEquals(
            "H/44",
            ortakHatKodu(listOf("H/3", "H/44", "H/22"), listOf("h/44", "B/63")),
        )
        assertEquals("7", ortakHatKodu(listOf("7"), listOf("E/7")))
        assertNull(ortakHatKodu(listOf("H/3"), listOf("H/22")))
        assertNull(ortakHatKodu(emptyList(), listOf("H/44")))
        assertNull(ortakHatKodu(listOf("H/44"), emptyList()))
    }

    // --- ucret bilgi cubugu (enum degerlerinden) ---

    @Test
    fun `ucret bilgi cubugu tam indirimli temassiz sirasini korur`() {
        val etiketler = mapOf(
            YolcuTipi.TAM to "Tam",
            YolcuTipi.INDIRIMLI to "İndirimli",
            YolcuTipi.TEMASSIZ to "Temassız",
        )
        assertEquals(
            "Tam ₺38,00 • İndirimli ₺18,00 • Temassız ₺40,50",
            ucretCubuguMetni(etiketler, Locale.forLanguageTag("tr-TR")),
        )
    }
}
