package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DurakYerelRotaTest {

    // ~37.91, 40.23 civarında; 1 derece lat ~ 111_320 m.
    private val tabanLat = 37.9100
    private val tabanLng = 40.2300
    private fun lat(m: Double) = tabanLat + m / 111_320.0
    private fun lng(m: Double) = tabanLng + m / (111_320.0 * 0.79)

    private fun durak(id: String, ad: String, kuzeyM: Double, doguM: Double = 0.0, sira: Int) =
        YerelDurak(id = id, ad = ad, lat = lat(kuzeyM), lng = lng(doguM), sira = sira)

    private fun hat(id: Int, kod: String, duraklar: List<YerelDurak>, yon: Int = 0) =
        YerelHat(id = id, kod = kod, ad = "Hat $kod", yon = yon, duraklar = duraklar)

    private fun hat1() = hat(
        1,
        "1",
        listOf(
            durak("a", "A", 0.0, sira = 1),
            durak("b", "B", 500.0, sira = 2),
            durak("c", "C", 1000.0, sira = 3),
        ),
    )

    private fun hat2() = hat(
        2,
        "2",
        listOf(
            durak("c", "C", 1000.0, sira = 1),
            durak("d", "D", 1500.0, sira = 2),
            durak("e", "E", 2000.0, sira = 3),
        ),
    )

    @Test
    fun direktRotaTekBacak() {
        val rota = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(950.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1()),
        )
        assertNotNull(rota)
        assertEquals(1, rota?.bacaklar?.size)
        assertEquals(1, rota?.bacaklar?.first()?.lineId)
        assertEquals("a", rota?.bacaklar?.first()?.binis?.id)
        assertEquals("c", rota?.bacaklar?.first()?.inis?.id)
        assertEquals(0, rota?.aktarma)
        assertEquals(2, rota?.bacaklar?.first()?.durakSayisi)
        assertTrue((rota?.yurumeBaslangicM ?: 999) <= 60)
        assertTrue((rota?.yurumeVarisM ?: 999) <= 60)
        assertTrue((rota?.toplamSureDk ?: 0) > 0)
    }

    @Test
    fun birAktarmaliRota() {
        val rota = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(1950.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1(), hat2()),
        )
        assertNotNull(rota)
        assertEquals(2, rota?.bacaklar?.size)
        assertEquals(1, rota?.aktarma)
        assertEquals(1, rota?.bacaklar?.first()?.lineId)
        assertEquals(2, rota?.bacaklar?.last()?.lineId)
        // Aktarma durağı ortak "c" durağı olmalı.
        assertEquals("c", rota?.bacaklar?.first()?.inis?.id)
        assertEquals("c", rota?.bacaklar?.last()?.binis?.id)
        assertTrue((rota?.toplamSureDk ?: 0) > 0)
    }

    @Test
    fun rotaBulunamazsaNull() {
        // Bağlantısız iki hat: aktarma durağı ortak değil.
        val ayrik1 = hat(1, "1", listOf(durak("a", "A", 0.0, sira = 1), durak("b", "B", 500.0, sira = 2)))
        val ayrik2 = hat(2, "2", listOf(durak("x", "X", 1000.0, sira = 1), durak("y", "Y", 1500.0, sira = 2)))
        val rota = yerelRotaBul(
            baslangicLat = lat(20.0),
            baslangicLng = lng(0.0),
            varisLat = lat(1450.0),
            varisLng = lng(0.0),
            hatlar = listOf(ayrik1, ayrik2),
        )
        assertNull(rota)
        // Hiç hat yoksa null.
        assertNull(
            yerelRotaBul(
                baslangicLat = lat(0.0),
                baslangicLng = lng(0.0),
                varisLat = lat(500.0),
                varisLng = lng(0.0),
                hatlar = emptyList(),
            ),
        )
        // Geçersiz koordinat null.
        assertNull(
            yerelRotaBul(
                baslangicLat = Double.NaN,
                baslangicLng = lng(0.0),
                varisLat = lat(500.0),
                varisLng = lng(0.0),
                hatlar = listOf(hat1()),
            ),
        )
    }

    @Test
    fun dortYuzMetredenUzakYurumeReddedilir() {
        // Başlangıç en yakın durağa ~600 m; 400 m sınırı aşıldığı için rota yok.
        val rota = yerelRotaBul(
            baslangicLat = lat(-600.0),
            baslangicLng = lng(0.0),
            varisLat = lat(950.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1()),
        )
        assertNull(rota)
        // Varış 600 m uzaksa da reddedilir.
        val rota2 = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(1600.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1()),
        )
        assertNull(rota2)
        // 400 m sınırının hemen içi kabul edilir.
        val rota3 = yerelRotaBul(
            baslangicLat = lat(-350.0),
            baslangicLng = lng(0.0),
            varisLat = lat(950.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1()),
        )
        assertNotNull(rota3)
        assertTrue((rota3?.yurumeBaslangicM ?: 0) in 300..400)
    }

    @Test
    fun beklemeSuresiVeTarifeAgirligiSkoraYansir() {
        val hatlar = listOf(hat1(), hat2())
        val hizliBekleme = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(950.0),
            varisLng = lng(0.0),
            hatlar = hatlar,
            beklemeDk = { 1.0 },
        )
        val yavasBekleme = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(950.0),
            varisLng = lng(0.0),
            hatlar = hatlar,
            beklemeDk = { 30.0 },
        )
        assertNotNull(hizliBekleme)
        assertNotNull(yavasBekleme)
        assertTrue((yavasBekleme?.toplamSureDk ?: 0) > (hizliBekleme?.toplamSureDk ?: 0))
        assertTrue((yavasBekleme?.beklemeDk ?: 0) >= 29)
    }

    @Test
    fun yerelRotaAlternatifeCevrilirVeYurumeBacaklariEklenir() {
        val rota = yerelRotaBul(
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisLat = lat(1950.0),
            varisLng = lng(0.0),
            hatlar = listOf(hat1(), hat2()),
        )
        assertNotNull(rota)
        val alternatif = yerelRotayiAlternatifeCevir(
            rota = rota!!,
            baslangicAdi = "Başlangıç Yeri",
            baslangicLat = lat(50.0),
            baslangicLng = lng(0.0),
            varisAdi = "Varış Yeri",
            varisLat = lat(1950.0),
            varisLng = lng(0.0),
        )
        assertEquals(2, topluTasimaBacakSayisi(alternatif))
        assertEquals(1, aktarmaSayisi(alternatif))
        assertTrue(alternatif.walkingDistance > 0)
        // İlk/son bacak yürüme olmalı ve "Y" kodu/tipi ile işaretlenmeli.
        assertTrue(yolBacagiYurumeMi(alternatif.legs.first()))
        assertTrue(yolBacagiYurumeMi(alternatif.legs.last()))
        assertEquals("Başlangıç Yeri", alternatif.legs.first().fromStop.name)
        assertEquals("Varış Yeri", alternatif.legs.last().toStop.name)
    }

    @Test
    fun lineStoplariYerelHattaDonusur() {
        val lineStops = listOf(
            LineStop(id = "a", name = "A", location = LineStopLocation(lat(0.0), lng(0.0)), sequenceNo = 1),
            LineStop(id = "b", name = "B", location = LineStopLocation(lat(500.0), lng(0.0)), sequenceNo = 2),
        )
        val yerel = lineStoplariYerelHatYap(1, 0, "1", "Hat 1", lineStops)
        assertNotNull(yerel)
        assertEquals(2, yerel?.duraklar?.size)
        assertEquals("a", yerel?.duraklar?.first()?.id)
        // Tek duraklı/geçersiz konumlu veri hattı oluşturmaz.
        assertNull(lineStoplariYerelHatYap(1, 0, "1", "Hat 1", lineStops.take(1)))
        assertNull(lineStoplariYerelHatYap(1, 0, "1", "Hat 1", emptyList()))
    }
}
