package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DurakZamanTest {
    private val busAnahtari: (ApproachingBus) -> String = { "${it.plate.trim()}|${it.lineId.trim()}" }

    private fun bus(plaka: String, hat: String = "1", sureSn: Int = 60) = ApproachingBus(
        plate = plaka,
        lineId = hat,
        busCode = "K$hat",
        busName = "Hat $hat",
        timeToStop = sureSn,
    )

    // --- hedefEpochHesapla ---

    @Test
    fun eskiHedefYoksaYeniHedefAynenAlinir() {
        assertEquals(1_010_000L, hedefEpochHesapla(null, 1_010_000L, 1_000_000L))
    }

    @Test
    fun farkSifirsaEskiHedefKorunur() {
        assertEquals(1_000_000L, hedefEpochHesapla(1_000_000L, 1_000_000L, 1_000_000L))
    }

    @Test
    fun kucukPozitifFarkYarisiKadarKaydirilir() {
        assertEquals(1_005_000L, hedefEpochHesapla(1_000_000L, 1_010_000L, 1_000_000L))
    }

    @Test
    fun kucukNegatifFarkYarisiKadarKaydirilir() {
        assertEquals(995_000L, hedefEpochHesapla(1_000_000L, 990_000L, 1_000_000L))
    }

    @Test
    fun tekSayiliNegatifFarkSifiraDogruYuvarlanir() {
        assertEquals(999_998L, hedefEpochHesapla(1_000_000L, 999_995L, 1_000_000L))
    }

    @Test
    fun otuzSaniyeSiniriDahilYumusatilir() {
        assertEquals(1_015_000L, hedefEpochHesapla(1_000_000L, 1_030_000L, 1_000_000L))
        assertEquals(985_000L, hedefEpochHesapla(1_000_000L, 970_000L, 1_000_000L))
    }

    @Test
    fun otuzSaniyeUstuAraBanttaYeniHedefeGecilir() {
        assertEquals(1_030_001L, hedefEpochHesapla(1_000_000L, 1_030_001L, 1_000_000L))
        assertEquals(1_045_000L, hedefEpochHesapla(1_000_000L, 1_045_000L, 1_000_000L))
        assertEquals(969_999L, hedefEpochHesapla(1_000_000L, 969_999L, 1_000_000L))
    }

    @Test
    fun altmisSaniyeSiniriVeUstuSnapEdilir() {
        assertEquals(1_060_000L, hedefEpochHesapla(1_000_000L, 1_060_000L, 1_000_000L))
        assertEquals(1_060_001L, hedefEpochHesapla(1_000_000L, 1_060_001L, 1_000_000L))
        assertEquals(940_001L, hedefEpochHesapla(1_000_000L, 940_001L, 1_000_000L))
    }

    @Test
    fun buyukSicramadaYeniHedefeSnapEdilir() {
        assertEquals(1_600_000L, hedefEpochHesapla(1_000_000L, 1_600_000L, 1_000_000L))
        assertEquals(400_000L, hedefEpochHesapla(1_000_000L, 400_000L, 1_000_000L))
    }

    @Test
    fun simdiParametresiSonucuDegistirmez() {
        assertEquals(
            hedefEpochHesapla(1_000_000L, 1_010_000L, 1_000_000L),
            hedefEpochHesapla(1_000_000L, 1_010_000L, 9_000_000L),
        )
    }

    // --- kalanSureMetni ---

    @Test
    fun sifirVeNegatifKalandaSimdiYazilir() {
        assertEquals("şimdi", kalanSureMetni(1_000_000L, 1_000_000L))
        assertEquals("şimdi", kalanSureMetni(999_999L, 1_000_000L))
        assertEquals("şimdi", kalanSureMetni(0L, 60_000L))
    }

    @Test
    fun saniyeSinirlariYukariYuvarlanir() {
        assertEquals("1 sn", kalanSureMetni(1_000_001L, 1_000_000L))
        assertEquals("1 sn", kalanSureMetni(1_000_999L, 1_000_000L))
        assertEquals("1 sn", kalanSureMetni(1_001_000L, 1_000_000L))
        assertEquals("45 sn", kalanSureMetni(1_045_000L, 1_000_000L))
        assertEquals("59 sn", kalanSureMetni(1_059_000L, 1_000_000L))
    }

    @Test
    fun dakikaSinirlariVeIkiHaneSaniye() {
        assertEquals("1 dk 00 sn", kalanSureMetni(1_059_999L, 1_000_000L))
        assertEquals("1 dk 00 sn", kalanSureMetni(1_060_000L, 1_000_000L))
        assertEquals("1 dk 01 sn", kalanSureMetni(1_060_001L, 1_000_000L))
        assertEquals("1 dk 05 sn", kalanSureMetni(1_065_000L, 1_000_000L))
        assertEquals("2 dk 05 sn", kalanSureMetni(1_125_000L, 1_000_000L))
        assertEquals("59 dk 59 sn", kalanSureMetni(4_599_000L, 1_000_000L))
        assertEquals("60 dk 00 sn", kalanSureMetni(4_600_000L, 1_000_000L))
    }

    // --- bayatMi ---

    @Test
    fun sonBasariYoksaBayatDegil() {
        assertFalse(bayatMi(null, 1_000_000L))
    }

    @Test
    fun kirkBesSaniyeSiniriDahilBayatDegil() {
        assertFalse(bayatMi(1_000_000L, 1_000_000L))
        assertFalse(bayatMi(1_000_000L, 1_045_000L))
    }

    @Test
    fun kirkBesSaniyedenFazlaGecinceBayat() {
        assertTrue(bayatMi(1_000_000L, 1_045_001L))
        assertTrue(bayatMi(1_000_000L, 1_100_000L))
    }

    @Test
    fun saatGeriGidinceBayatSayilmaz() {
        assertFalse(bayatMi(1_000_000L, 999_000L))
    }

    // --- hayalet ---

    @Test
    fun hayaletSifirVeElliDokuzSaniyeSonraGecerli() {
        val h = HayaletOtobus("A", bus("A"), kaybolmaMs = 1_000L)
        assertTrue(hayaletGecerliMi(h, 1_000L))
        assertTrue(hayaletGecerliMi(h, 60_999L))
    }

    @Test
    fun hayaletAltmisSaniyeVeSonrasindaGecersiz() {
        val h = HayaletOtobus("A", bus("A"), kaybolmaMs = 1_000L)
        assertFalse(hayaletGecerliMi(h, 61_000L))
        assertFalse(hayaletGecerliMi(h, 61_001L))
    }

    @Test
    fun hayaletKaybolmaAnindanOnceGecersiz() {
        val h = HayaletOtobus("A", bus("A"), kaybolmaMs = 1_000L)
        assertFalse(hayaletGecerliMi(h, 999L))
    }

    @Test
    fun yeniTurdaOlmayanOncekiCanliHayaletOlur() {
        val a = bus("A", sureSn = 10)
        val b = bus("B", sureSn = 20)
        val hayaletler = hayaletOtobusleriGuncelle(
            mevcutHayaletler = emptyList(),
            oncekiCanli = listOf(a, b),
            yeniCanli = listOf(a),
            simdiMs = 5_000L,
            anahtar = busAnahtari,
        )
        assertEquals(1, hayaletler.size)
        assertEquals("B|1", hayaletler[0].anahtar)
        assertEquals(b, hayaletler[0].bus)
        assertEquals(5_000L, hayaletler[0].kaybolmaMs)
    }

    @Test
    fun hayaletPollBasinaSuresiniSifirlamaz() {
        val b = bus("B")
        val mevcut = listOf(HayaletOtobus("B|1", b, kaybolmaMs = 1_000L))
        val hayaletler = hayaletOtobusleriGuncelle(
            mevcutHayaletler = mevcut,
            oncekiCanli = listOf(bus("A")),
            yeniCanli = listOf(bus("A")),
            simdiMs = 20_000L,
            anahtar = busAnahtari,
        )
        assertEquals(1, hayaletler.size)
        assertEquals(1_000L, hayaletler[0].kaybolmaMs)
    }

    @Test
    fun ayniAnahtarGeriGelinceHayaletDuser() {
        val a = bus("A")
        val b = bus("B")
        val mevcut = listOf(HayaletOtobus("B|1", b, kaybolmaMs = 1_000L))
        val hayaletler = hayaletOtobusleriGuncelle(
            mevcutHayaletler = mevcut,
            oncekiCanli = listOf(a),
            yeniCanli = listOf(a, b),
            simdiMs = 10_000L,
            anahtar = busAnahtari,
        )
        assertTrue(hayaletler.isEmpty())
    }

    @Test
    fun suresiDolanHayaletAtilir() {
        val b = bus("B")
        val mevcut = listOf(HayaletOtobus("B|1", b, kaybolmaMs = 1_000L))
        val suresiDolmamis = hayaletOtobusleriGuncelle(
            mevcutHayaletler = mevcut,
            oncekiCanli = listOf(bus("A")),
            yeniCanli = listOf(bus("A")),
            simdiMs = 60_999L,
            anahtar = busAnahtari,
        )
        assertEquals(1, suresiDolmamis.size)
        val suresiDolan = hayaletOtobusleriGuncelle(
            mevcutHayaletler = mevcut,
            oncekiCanli = listOf(bus("A")),
            yeniCanli = listOf(bus("A")),
            simdiMs = 61_000L,
            anahtar = busAnahtari,
        )
        assertTrue(suresiDolan.isEmpty())
    }

    @Test
    fun hayaletListesindeCiftKayitOlmaz() {
        val a = bus("A")
        val b = bus("B")
        val mevcut = listOf(HayaletOtobus("B|1", b, kaybolmaMs = 1_000L))
        val hayaletler = hayaletOtobusleriGuncelle(
            mevcutHayaletler = mevcut,
            oncekiCanli = listOf(a, b, b),
            yeniCanli = listOf(a),
            simdiMs = 10_000L,
            anahtar = busAnahtari,
        )
        assertEquals(1, hayaletler.size)
        assertEquals("B|1", hayaletler[0].anahtar)
        assertEquals(1_000L, hayaletler[0].kaybolmaMs)
    }

    @Test
    fun bosYeniCanliTumOncekiCanliyiHayaleteCevirir() {
        val hayaletler = hayaletOtobusleriGuncelle(
            mevcutHayaletler = emptyList(),
            oncekiCanli = listOf(bus("A"), bus("B", hat = "2")),
            yeniCanli = emptyList(),
            simdiMs = 7_000L,
            anahtar = busAnahtari,
        )
        assertEquals(setOf("A|1", "B|2"), hayaletler.map { it.anahtar }.toSet())
        assertTrue(hayaletler.all { it.kaybolmaMs == 7_000L })
    }

    // --- hedefleriCapala ---

    @Test
    fun yeniOgelerIcinHedefTabanArtiSaniyedir() {
        val hedefler = hedefleriCapala(
            eskiHedefler = emptyMap(),
            ogeler = listOf(bus("A", sureSn = 65), bus("B", sureSn = 5)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(1_065_000L, hedefler["A|1"])
        assertEquals(1_005_000L, hedefler["B|1"])
    }

    @Test
    fun eskiHedefKucukFarktaYumusatilir() {
        val hedefler = hedefleriCapala(
            eskiHedefler = mapOf("A|1" to 1_010_000L),
            ogeler = listOf(bus("A", sureSn = 12)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(1_011_000L, hedefler["A|1"])
    }

    @Test
    fun eskiHedefBuyukFarktaSnapEdilir() {
        val hedefler = hedefleriCapala(
            eskiHedefler = mapOf("A|1" to 1_000_000L),
            ogeler = listOf(bus("A", sureSn = 120)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(1_120_000L, hedefler["A|1"])
    }

    @Test
    fun yeniListedeOlmayanAnahtarStateTenDuser() {
        val hedefler = hedefleriCapala(
            eskiHedefler = mapOf("A|1" to 1_010_000L, "B|1" to 1_020_000L),
            ogeler = listOf(bus("A", sureSn = 10)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(setOf("A|1"), hedefler.keys)
    }

    @Test
    fun negatifSureSifiraCekilir() {
        val hedefler = hedefleriCapala(
            eskiHedefler = emptyMap(),
            ogeler = listOf(bus("A", sureSn = -30)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(1_000_000L, hedefler["A|1"])
    }

    @Test
    fun farkliAnahtarlarBagimsizHesaplanir() {
        val hedefler = hedefleriCapala(
            eskiHedefler = mapOf("A|1" to 1_010_000L, "B|1" to 1_000_000L),
            ogeler = listOf(bus("A", sureSn = 12), bus("B", sureSn = 120)),
            tabanMs = 1_000_000L,
            simdiMs = 1_000_000L,
            anahtar = busAnahtari,
            sureSn = { it.timeToStop },
        )
        assertEquals(1_011_000L, hedefler["A|1"])
        assertEquals(1_120_000L, hedefler["B|1"])
    }
}
