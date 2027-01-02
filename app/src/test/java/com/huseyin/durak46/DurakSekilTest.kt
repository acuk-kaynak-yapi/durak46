package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DurakSekilTest {

    private fun arac(
        lat: Double,
        lng: Double,
        oncekiId: String = "",
        sonrakiId: String = "",
        oncekiAd: String = "",
        sonrakiAd: String = "",
    ) = Vehicle(
        plate = "46AB123",
        busNo = "7",
        location = LineStopLocation(latitude = lat, longitude = lng),
        previousStopId = oncekiId,
        nextStopId = sonrakiId,
        previousStopName = oncekiAd,
        nextStopName = sonrakiAd,
    )

    private val duzSekil = listOf(
        ShapePoint(37.50, 36.90),
        ShapePoint(37.50, 36.92),
    )

    private val lSekli = listOf(
        ShapePoint(37.50, 36.90),
        ShapePoint(37.50, 36.91),
        ShapePoint(37.51, 36.91),
    )

    @Test
    fun `haversine metre ve kumulatif mesafe`() {
        assertEquals(0.0, haversineMetre(37.50, 36.90, 37.50, 36.90), 1e-6)
        // 0.01 derece enlem ~1112 m
        assertEquals(1111.95, haversineMetre(37.50, 36.90, 37.51, 36.90), 2.0)
        val kumulatif = sekilKumulatifMesafe(lSekli)
        assertEquals(3, kumulatif.size)
        assertEquals(0.0, kumulatif[0], 1e-9)
        assertTrue(kumulatif[1] > 800.0 && kumulatif[1] < 900.0)
        assertTrue(kumulatif[2] > kumulatif[1])
        assertTrue(sekilKumulatifMesafe(emptyList()).isEmpty())
    }

    @Test
    fun `sekil noktasi arc length boyunca interpolasyon ve kirpma`() {
        val kumulatif = sekilKumulatifMesafe(duzSekil)
        val orta = sekilNoktasi(duzSekil, kumulatif, kumulatif.last() / 2.0)
        assertNotNull(orta)
        assertEquals(37.50, orta!!.latitude, 1e-6)
        assertEquals(36.91, orta.longitude, 1e-5)

        val bas = sekilNoktasi(duzSekil, kumulatif, -500.0)
        assertEquals(36.90, bas!!.longitude, 1e-6)
        val son = sekilNoktasi(duzSekil, kumulatif, kumulatif.last() + 500.0)
        assertEquals(36.92, son!!.longitude, 1e-6)
        assertNull(sekilNoktasi(emptyList(), DoubleArray(0), 10.0))
    }

    @Test
    fun `L kosede arac en yakin segmente izdusurulur`() {
        val yatay = araciSekleYerlestir(arac(37.5002, 36.905), lSekli)
        assertEquals(37.50, yatay.location!!.latitude, 1e-6)
        assertEquals(36.905, yatay.location!!.longitude, 1e-4)

        val dikey = araciSekleYerlestir(arac(37.505, 36.9102), lSekli)
        assertEquals(37.505, dikey.location!!.latitude, 1e-4)
        assertEquals(36.91, dikey.location!!.longitude, 1e-6)

        val koseYakin = araciSekleYerlestir(arac(37.5003, 36.9103), lSekli)
        assertEquals(37.5003, koseYakin.location!!.latitude, 1e-4)
        assertEquals(36.91, koseYakin.location!!.longitude, 1e-5)
    }

    @Test
    fun `onceki ve sonraki durak araligina kelepceler`() {
        val duraklar = listOf(
            LineStop(
                id = "1",
                name = "A",
                location = LineStopLocation(37.50, 36.90),
                sequenceNo = 1,
            ),
            LineStop(
                id = "2",
                name = "B",
                location = LineStopLocation(37.50, 36.91),
                sequenceNo = 2,
            ),
        )
        // Sonraki durağı geçmiş araç sonraki durakta tutulur.
        val ileride = araciSekleYerlestir(
            arac(37.50, 36.915, oncekiId = "1", sonrakiId = "2"),
            duzSekil,
            duraklar,
        )
        assertEquals(37.50, ileride.location!!.latitude, 1e-6)
        assertEquals(36.91, ileride.location!!.longitude, 1e-5)

        // Önceki duraktan geride kalan araç önceki durakta tutulur.
        val geride = araciSekleYerlestir(
            arac(37.50, 36.895, oncekiId = "1", sonrakiId = "2"),
            duzSekil,
            duraklar,
        )
        assertEquals(36.90, geride.location!!.longitude, 1e-5)

        // Aralık içindeki araç kendi izdüşümünde kalır.
        val aralikta = araciSekleYerlestir(
            arac(37.50, 36.905, oncekiId = "1", sonrakiId = "2"),
            duzSekil,
            duraklar,
        )
        assertEquals(36.905, aralikta.location!!.longitude, 1e-5)

        // Durak sırası şekille uyuşmuyorsa (döngü) kelepçeleme atlanır.
        val ters = araciSekleYerlestir(
            arac(37.50, 36.915, oncekiId = "2", sonrakiId = "1"),
            duzSekil,
            duraklar,
        )
        assertEquals(36.915, ters.location!!.longitude, 1e-5)
    }

    @Test
    fun `durak kimligi yoksa ada gore eslesir`() {
        val duraklar = listOf(
            LineStop(
                id = "",
                name = "A",
                location = LineStopLocation(37.50, 36.90),
                sequenceNo = 1,
            ),
            LineStop(
                id = "",
                name = "B",
                location = LineStopLocation(37.50, 36.91),
                sequenceNo = 2,
            ),
        )
        val sonuc = araciSekleYerlestir(
            arac(37.50, 36.915, oncekiAd = "A", sonrakiAd = "B"),
            duzSekil,
            duraklar,
        )
        assertEquals(36.91, sonuc.location!!.longitude, 1e-5)
    }

    @Test
    fun `durak sinirini gecen aracta ara degerleme eski snapped konumdan baslar`() {
        val duraklar = listOf(
            LineStop(
                id = "1",
                name = "A",
                location = LineStopLocation(37.50, 36.90),
                sequenceNo = 1,
            ),
            LineStop(
                id = "2",
                name = "B",
                location = LineStopLocation(37.50, 36.91),
                sequenceNo = 2,
            ),
            LineStop(
                id = "3",
                name = "C",
                location = LineStopLocation(37.50, 36.92),
                sequenceNo = 3,
            ),
        )
        // Eski araç A-B aralığında, yeni araç B durağını geçmiş (B-C aralığında).
        val eski = arac(37.50, 36.905, oncekiId = "1", sonrakiId = "2")
        val yeni = arac(37.50, 36.915, oncekiId = "2", sonrakiId = "3")

        // Ham nokta yeni aracın [B,C] aralığına kelepçelenseydi ilk kare B'ye (36.91) zıplardı.
        val ilkKare = araciSekildeAraDegerle(eski, yeni, 0.0, duzSekil, duraklar)
        assertEquals(37.50, ilkKare.location!!.latitude, 1e-6)
        assertEquals(36.905, ilkKare.location!!.longitude, 1e-5)

        val sonKare = araciSekildeAraDegerle(eski, yeni, 1.0, duzSekil, duraklar)
        assertEquals(36.915, sonKare.location!!.longitude, 1e-5)

        val orta = araciSekildeAraDegerle(eski, yeni, 0.5, duzSekil, duraklar)
        assertEquals(36.910, orta.location!!.longitude, 1e-5)
    }

    @Test
    fun `sekil yoksa ara degerleme dogrusal fallback kullanir`() {
        val eski = arac(37.50, 36.90)
        val yeni = arac(37.60, 37.00)
        val sonuc = araciSekildeAraDegerle(eski, yeni, 0.5, null)
        assertEquals(araciAraDegerle(eski, yeni, 0.5), sonuc)
        val gecersiz = listOf(ShapePoint(Double.NaN, 36.90), ShapePoint(37.50, 36.92))
        assertEquals(
            araciAraDegerle(eski, yeni, 0.5),
            araciSekildeAraDegerle(eski, yeni, 0.5, gecersiz),
        )
    }

    @Test
    fun `gecersiz sekil veya konumda ham konum korunur`() {
        val ham = arac(37.5002, 36.905)
        assertEquals(ham, araciSekleYerlestir(ham, null))
        assertEquals(ham, araciSekleYerlestir(ham, listOf(ShapePoint(37.50, 36.90))))
        assertEquals(
            ham,
            araciSekleYerlestir(
                ham,
                listOf(ShapePoint(37.50, 36.90), ShapePoint(Double.NaN, 36.91)),
            ),
        )
        val konumsuz = Vehicle(plate = "46AB123")
        assertEquals(konumsuz, araciSekleYerlestir(konumsuz, duzSekil))
        val bozukKonum = arac(Double.NaN, 36.905)
        assertEquals(bozukKonum, araciSekleYerlestir(bozukKonum, duzSekil))
        assertNull(sekilEnYakinMesafe(37.5, 36.9, emptyList(), DoubleArray(0)))
    }
}
