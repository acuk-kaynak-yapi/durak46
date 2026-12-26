package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HaritaAraDegerTest {

    private fun arac(lat: Double, lng: Double) = Vehicle(
        plate = "46AB123",
        busNo = "7",
        location = LineStopLocation(latitude = lat, longitude = lng),
    )

    @Test
    fun `araciAraDegerle baslangic ve bitis noktalari`() {
        val eski = arac(37.50, 36.90)
        val yeni = arac(37.60, 37.00)
        assertEquals(37.50, araciAraDegerle(eski, yeni, 0.0).location!!.latitude, 1e-9)
        assertEquals(37.60, araciAraDegerle(eski, yeni, 1.0).location!!.latitude, 1e-9)
        assertEquals(37.00, araciAraDegerle(eski, yeni, 1.0).location!!.longitude, 1e-9)
    }

    @Test
    fun `araciAraDegerle orta nokta interpolasyonu`() {
        val orta = araciAraDegerle(arac(37.50, 36.90), arac(37.60, 37.00), 0.5)
        assertEquals(37.55, orta.location!!.latitude, 1e-9)
        assertEquals(36.95, orta.location!!.longitude, 1e-9)
    }

    @Test
    fun `araciAraDegerle oran sinirlari kirpilir`() {
        val eski = arac(37.50, 36.90)
        val yeni = arac(37.60, 37.00)
        assertEquals(37.60, araciAraDegerle(eski, yeni, 2.5).location!!.latitude, 1e-9)
        assertEquals(37.50, araciAraDegerle(eski, yeni, -1.0).location!!.latitude, 1e-9)
    }

    @Test
    fun `araciAraDegerle gecersiz konumda yeni konumu doner`() {
        val yeni = arac(37.60, 37.00)
        val eskiGecersiz = arac(Double.NaN, 36.90)
        assertEquals(yeni, araciAraDegerle(eskiGecersiz, yeni, 0.5))
        val konumsuz = Vehicle(plate = "46AB123")
        assertEquals(konumsuz, araciAraDegerle(arac(37.5, 36.9), konumsuz, 0.5))
    }

    @Test
    fun `araciAraDegerle diger alanlari korur`() {
        val eski = arac(37.50, 36.90)
        val yeni = arac(37.60, 37.00).copy(speed = 42.0, nextStopName = "Durak X")
        val sonuc = araciAraDegerle(eski, yeni, 0.25)
        assertEquals("46AB123", sonuc.plate)
        assertEquals(42.0, sonuc.speed, 1e-9)
        assertEquals("Durak X", sonuc.nextStopName)
        assertTrue(sonuc.location!!.latitude in 37.50..37.60)
    }

    @Test
    fun `ekHatAnahtari hat ve yonu ayirir`() {
        val gidis = HaritaHatBaglami(944, "H/44", "", 1, "Gidiş")
        val donus = HaritaHatBaglami(9621, "H/44", "", 2, "Dönüş")
        assertEquals("944/1", ekHatAnahtari(gidis))
        assertEquals("9621/2", ekHatAnahtari(donus))
    }
}
