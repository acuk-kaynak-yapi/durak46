package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DurakYolculukYardimciTest {

    private fun topluBacak(code: String, from: String = "A", to: String = "B"): YolBacagi =
        YolBacagi(
            distance = 1200,
            duration = 5,
            fromStop = YolDurak(name = from, lat = 37.900, lng = 40.200),
            toStop = YolDurak(name = to, lat = 37.910, lng = 40.210),
            line = YolHatti(code = code, name = "Hat $code", type = 0, stationCount = 4),
        )

    private fun alternatif(
        duration: Int,
        walking: Int,
        topluHatlar: List<String>,
    ): YolAlternatifi = YolAlternatifi(
        duration = duration,
        walkingDistance = walking,
        legs = topluHatlar.map { topluBacak(it) },
    )

    @Test
    fun siralamaEnErkenVarisSureseGore() {
        val a = alternatif(duration = 30, walking = 100, topluHatlar = listOf("1"))
        val b = alternatif(duration = 20, walking = 500, topluHatlar = listOf("1", "2"))
        val c = alternatif(duration = 25, walking = 200, topluHatlar = listOf("3"))
        val sirali = yolAlternatifleriniSirala(listOf(a, b, c), YolSiralama.EN_ERKEN_VARIS)
        assertEquals(listOf(20, 25, 30), sirali.map { it.duration })
    }

    @Test
    fun siralamaEnAzYurumeYurumeMesafesineGore() {
        val a = alternatif(duration = 30, walking = 100, topluHatlar = listOf("1"))
        val b = alternatif(duration = 20, walking = 500, topluHatlar = listOf("1", "2"))
        val c = alternatif(duration = 25, walking = 200, topluHatlar = listOf("3"))
        val sirali = yolAlternatifleriniSirala(listOf(a, b, c), YolSiralama.EN_AZ_YURUME)
        assertEquals(listOf(100, 200, 500), sirali.map { it.walkingDistance })
    }

    @Test
    fun siralamaEnAzAktarmaTopluBacakEksiBir() {
        val a = alternatif(duration = 30, walking = 100, topluHatlar = listOf("1"))
        val b = alternatif(duration = 20, walking = 500, topluHatlar = listOf("1", "2"))
        val c = alternatif(duration = 25, walking = 200, topluHatlar = listOf("3", "4", "5"))
        assertEquals(0, aktarmaSayisi(a))
        assertEquals(1, aktarmaSayisi(b))
        assertEquals(2, aktarmaSayisi(c))
        val sirali = yolAlternatifleriniSirala(listOf(c, b, a), YolSiralama.EN_AZ_AKTARMA)
        assertEquals(listOf(0, 1, 2), sirali.map { aktarmaSayisi(it) })
    }

    @Test
    fun aktarmaSayisiYurumeBacaklariniSaymaz() {
        val yurume = yurumeBacagiOlustur("Yer", 37.9, 40.2, "Durak", 37.901, 40.201, 150)
        val a = YolAlternatifi(
            duration = 20,
            walkingDistance = 150,
            legs = listOf(yurume, topluBacak("1"), topluBacak("2")),
        )
        assertTrue(yolBacagiYurumeMi(yurume))
        assertEquals(2, topluTasimaBacakSayisi(a))
        assertEquals(1, aktarmaSayisi(a))
    }

    @Test
    fun yurumeBacagiOlusturVeSusle() {
        val bacak = yurumeBacagiOlustur("ULU CAMİİ", 37.910, 40.230, "Durak 1", 37.911, 40.231, 180)
        assertTrue(yolBacagiYurumeMi(bacak))
        assertEquals(180, bacak.distance)
        assertEquals(3, bacak.duration) // 180 / 80 = 2.25 -> 3 dk
        assertEquals("Y", bacak.line.code)
        assertEquals(1000, bacak.line.type)
        val orijinal = YolAlternatifi(
            duration = 20,
            walkingDistance = 50,
            legs = listOf(topluBacak("1")),
        )
        val suslu = yolAlternatifiniSusle(orijinal, bacak, null)
        assertEquals(2, suslu.legs.size)
        assertEquals(1, topluTasimaBacakSayisi(suslu))
        assertEquals(230, suslu.walkingDistance)
        assertEquals(23, suslu.duration)
        assertTrue(yolBacagiYurumeMi(suslu.legs.first()))
        // Yürüme yoksa aynı nesne döner.
        assertEquals(orijinal, yolAlternatifiniSusle(orijinal, null, null))
    }

    @Test
    fun enYakinDurakSecSadece400MIcindekiniAlir() {
        val duraklar = listOf(
            NearbyStop(busStopId = "101", busStopCode = "A", busStopName = "Uzak", distance = 450, latitude = 37.91, longitude = 40.21),
            NearbyStop(busStopId = "102", busStopCode = "B", busStopName = "Orta", distance = 380, latitude = 37.91, longitude = 40.22),
            NearbyStop(busStopId = "103", busStopCode = "C", busStopName = "Yakin", distance = 120, latitude = 37.91, longitude = 40.23),
        )
        val secili = enYakinDurakSec(duraklar, 400)
        assertNotNull(secili)
        assertEquals("103", secili?.busStopId)
        assertEquals(120, secili?.distance)
        // Hiçbiri 400 m içinde değilse null.
        val uzaklar = duraklar.map { it.copy(distance = 450) }
        assertNull(enYakinDurakSec(uzaklar, 400))
    }

    @Test
    fun nearbyStopToYolNoktasiDonusumu() {
        val nokta = nearbyStopToYolNoktasi(
            NearbyStop(
                busStopId = " 123 ",
                busStopCode = "K1",
                busStopName = "Test Durağı",
                distance = 80,
                latitude = 37.91,
                longitude = 40.23,
            ),
        )
        assertNotNull(nokta)
        assertEquals(123, nokta?.id)
        assertEquals("K1", nokta?.code)
        assertEquals("Test Durağı", nokta?.name)
        assertEquals(37.91, nokta?.lat ?: 0.0, 1e-9)
        // Sayısal olmayan durak kimliği çözülemez.
        assertNull(nearbyStopToYolNoktasi(NearbyStop(busStopId = "ABC")))
    }

    @Test
    fun noktaPlacMiKodBosluguHeuristigi() {
        assertTrue(noktaPlacMi(YolNoktasi(id = 5, code = "", name = "Üniversite")))
        assertTrue(noktaPlacMi(YolNoktasi(id = 5, code = "   ", name = "Üniversite")))
        assertFalse(noktaPlacMi(YolNoktasi(id = 5, code = "K1", name = "Durak")))
    }

    @Test
    fun ortakHatKodlariKesisimVeNormalizasyon() {
        val bas = YolNoktasi(id = 1, code = "K1", lines = listOf("7", " 33 ", "18", "7"))
        val hedef = YolNoktasi(id = 2, code = "K2", lines = listOf("33", "18/18", "99"))
        val ortak = ortakHatKodlari(bas, hedef)
        assertEquals(listOf("33", "18"), ortak)
        assertTrue(ortakHatKodlari(emptyList(), listOf("1")).isEmpty())
        assertTrue(ortakHatKodlari(listOf("1"), emptyList()).isEmpty())
        assertEquals(listOf("7"), ortakHatKodlari(listOf("7", "7/7"), listOf("7")))
    }
}
