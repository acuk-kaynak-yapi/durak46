package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime
import java.util.Locale
import java.util.TimeZone

class BicimPollTest {
    @Test
    fun mesafeMetniBicimleri() {
        val eskiDil = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("—", mesafeMetni(-1))
            assertEquals("0 m", mesafeMetni(0))
            assertEquals("999 m", mesafeMetni(999))
            assertEquals("1.0 km", mesafeMetni(1000))
            assertEquals("1.5 km", mesafeMetni(1499))
            assertEquals("15.0 km", mesafeMetni(15000))
        } finally {
            Locale.setDefault(eskiDil)
        }
    }

    @Test
    fun saatMetniBicimi() {
        val eskiDil = Locale.getDefault()
        val eskiSaatDilimi = TimeZone.getDefault()
        try {
            Locale.setDefault(Locale.US)
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals("00:00:00", saatMetni(0L))
            assertEquals("01:02:03", saatMetni(3_723_000L))
        } finally {
            Locale.setDefault(eskiDil)
            TimeZone.setDefault(eskiSaatDilimi)
        }
    }

    @Test
    fun pollBekleme_429RetryAfterYoksaAralik() {
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(429, null, "429")))
    }

    @Test
    fun pollBekleme_429RetryAfterAltSinirinAltindaKalirsaAralik() {
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(429, 5L, "429")))
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(429, 15L, "429")))
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(429, 0L, "429")))
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(429, -3L, "429")))
    }

    @Test
    fun pollBekleme_429RetryAfterAraliklaAraliktaKullanilir() {
        assertEquals(20_000L, pollBeklemeMs(DurakHttpException(429, 20L, "429")))
        assertEquals(60_000L, pollBeklemeMs(DurakHttpException(429, 60L, "429")))
    }

    @Test
    fun pollBekleme_429RetryAfterUstSinirda60SaniyeyeKisilir() {
        assertEquals(60_000L, pollBeklemeMs(DurakHttpException(429, 61L, "429")))
        assertEquals(60_000L, pollBeklemeMs(DurakHttpException(429, 999L, "429")))
    }

    @Test
    fun pollBekleme_429DisiHatalardaAralik() {
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(500, null, "500")))
        assertEquals(15_000L, pollBeklemeMs(DurakHttpException(403, 60L, "403")))
    }

    @Test
    fun zamanMs_gecerliIsoTarihiCozer() {
        val beklenen = OffsetDateTime.parse("2026-12-25T10:15:30Z").toInstant().toEpochMilli()
        assertEquals(beklenen, ApiMeta(fetchedAt = "2026-12-25T10:15:30Z").zamanMs())
        val ofsetli = OffsetDateTime.parse("2026-12-25T13:15:30+03:00").toInstant().toEpochMilli()
        assertEquals(ofsetli, ApiMeta(fetchedAt = "2026-12-25T13:15:30+03:00").zamanMs())
    }

    @Test
    fun zamanMs_bosVeyaBozukDegerdeCihazSaatineDuser() {
        val once = System.currentTimeMillis()
        val bos = ApiMeta(fetchedAt = "").zamanMs()
        val bozuk = ApiMeta(fetchedAt = "bozuk-tarih").zamanMs()
        val sonra = System.currentTimeMillis()
        assertTrue(bos in once..sonra)
        assertTrue(bozuk in once..sonra)
    }

    @Test
    fun c30AliasFormatlari() {
        assertEquals("B/30C", cFallbackSorgusu("C30"))
        assertEquals("B/30C", cFallbackSorgusu("C/30"))
        assertEquals("B/30C", cFallbackSorgusu("c30"))
        assertEquals("B/30C", cFallbackSorgusu("c/30"))
        assertNull(cFallbackSorgusu("C30A"))
        assertNull(cFallbackSorgusu("C 30"))
        assertNull(cFallbackSorgusu("C/30A"))
        assertNull(cFallbackSorgusu("30"))
        assertNull(cFallbackSorgusu(""))
    }
}
