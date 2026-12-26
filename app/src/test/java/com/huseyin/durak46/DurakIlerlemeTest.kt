package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DurakIlerlemeTest {
    private val duraklar = listOf(
        LineStop(id = "1", name = "Birinci", sequenceNo = 1),
        LineStop(id = "2", name = "İkinci", sequenceNo = 2),
        LineStop(id = "3", name = "Üçüncü", sequenceNo = 3),
        LineStop(id = "4", name = "Dördüncü", sequenceNo = 4),
    )

    @Test
    fun bosDurakListesiNullDoner() {
        assertNull(hatIlerlemesiHesapla(emptyList(), Vehicle(nextStopId = "1")))
    }

    @Test
    fun eslesmeYoksaNullDoner() {
        val arac = Vehicle(
            nextStopId = "999",
            nextStopName = "Olmayan Durak",
            previousStopId = "",
            previousStopName = "Başka Durak",
        )
        assertNull(hatIlerlemesiHesapla(duraklar, arac))
    }

    @Test
    fun nextIdEslesirseSiradakiIndexBulunur() {
        val sonuc = hatIlerlemesiHesapla(duraklar, Vehicle(nextStopId = "2"))
        assertEquals(HatIlerlemesi(gecenSayisi = 1, siradakiIndex = 1), sonuc)
    }

    @Test
    fun nextVePreviousIdEslesirseGecenPreviousDahilSayilir() {
        val sonuc = hatIlerlemesiHesapla(
            duraklar,
            Vehicle(nextStopId = "3", previousStopId = "1"),
        )
        assertEquals(HatIlerlemesi(gecenSayisi = 1, siradakiIndex = 2), sonuc)
    }

    @Test
    fun previousVeNextArasindaBirdenFazlaDurakVarsaSonrakiIndexKorunur() {
        val sonuc = hatIlerlemesiHesapla(
            duraklar,
            Vehicle(nextStopId = "4", previousStopId = "2"),
        )
        assertEquals(HatIlerlemesi(gecenSayisi = 2, siradakiIndex = 3), sonuc)
    }

    @Test
    fun yalnizPreviousEslesirseSiradakiSonrakiDuraktir() {
        val sonuc = hatIlerlemesiHesapla(duraklar, Vehicle(previousStopId = "1"))
        assertEquals(HatIlerlemesi(gecenSayisi = 1, siradakiIndex = 1), sonuc)
    }

    @Test
    fun yalnizSonDurakPreviousEslesirseSiradakiYoktur() {
        val sonuc = hatIlerlemesiHesapla(duraklar, Vehicle(previousStopId = "4"))
        assertEquals(HatIlerlemesi(gecenSayisi = 4, siradakiIndex = -1), sonuc)
    }

    @Test
    fun nextSonDurakEslesirseSiradakiSonIndexOlur() {
        val sonuc = hatIlerlemesiHesapla(duraklar, Vehicle(nextStopId = "4"))
        assertEquals(HatIlerlemesi(gecenSayisi = 3, siradakiIndex = 3), sonuc)
    }

    @Test
    fun idEslesmezseIsimYedegiKullanilir() {
        val sonuc = hatIlerlemesiHesapla(
            duraklar,
            Vehicle(nextStopId = "999", nextStopName = "üçüncü"),
        )
        assertEquals(HatIlerlemesi(gecenSayisi = 2, siradakiIndex = 2), sonuc)
    }

    @Test
    fun idOnceliklidirIsimFarkliOlsaBile() {
        val sonuc = hatIlerlemesiHesapla(
            duraklar,
            Vehicle(nextStopId = "2", nextStopName = "Üçüncü"),
        )
        assertEquals(HatIlerlemesi(gecenSayisi = 1, siradakiIndex = 1), sonuc)
    }

    @Test
    fun idBosluklariTemizlenerekKarsilastirilir() {
        val sonuc = hatIlerlemesiHesapla(duraklar, Vehicle(nextStopId = " 3 "))
        assertEquals(HatIlerlemesi(gecenSayisi = 2, siradakiIndex = 2), sonuc)
    }
}
