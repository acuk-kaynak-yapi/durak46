package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V13OzelliklerTest {

    // --- B1: paylaşım metinleri (ETA/konum yok) ---

    private val sablon = PaylasimSablonu(
        durakKodlu = "%1\$s (Kod: %2\$s) — %3\$s",
        durakKodsuz = "%1\$s — %2\$s",
        hat = "%1\$s hattı: %2\$s — %3\$s",
        uygulamaAdi = "Durak46",
    )

    @Test
    fun durakPaylasimMetniKodlu() {
        assertEquals(
            "Ulu Cami (Kod: 10101) — Durak46",
            durakPaylasimMetni(" Ulu Cami ", " 10101 ", sablon),
        )
    }

    @Test
    fun durakPaylasimMetniKodsuz() {
        assertEquals("Ulu Cami — Durak46", durakPaylasimMetni("Ulu Cami", "  ", sablon))
        assertEquals("— — Durak46", durakPaylasimMetni("  ", "", sablon))
    }

    @Test
    fun hatPaylasimMetni() {
        assertEquals(
            "H/44 hattı: H/44 — Durak46",
            hatPaylasimMetni(" H/44 ", "H/44", sablon),
        )
        assertEquals("— hattı: — — Durak46", hatPaylasimMetni("", "  ", sablon))
    }

    @Test
    fun paylasimMetinleriEtaVeKonumIcerMez() {
        val durak = durakPaylasimMetni("Ulu Cami", "10101", sablon)
        val hat = hatPaylasimMetni("H/44", "H/44", sablon)
        listOf(durak, hat).forEach { metin ->
            assertFalse(metin.contains("ETA"))
            assertFalse(metin.contains("dakika"))
            assertFalse(metin.contains("37."))
            assertFalse(metin.contains("36."))
            assertFalse(metin.contains("km"))
        }
        assertEquals(1, Regex("Durak46").findAll(durak).count())
    }

    // --- B2: favori grupları + eski JSON göçü ---

    @Test
    fun eskiV1KayittaGrupYoksaFavoriKaybolmazGenelOlur() {
        val ham = """{"version":1,"stops":[{"id":"4732","code":"10101","name":"ULUCAMII","yaklasinBildirimDk":3}],"lines":[]}"""
        val cozum = favoriVerisiniCoz(ham)
        assertTrue(cozum is FavoriCozum.Ok)
        val veri = (cozum as FavoriCozum.Ok).veri
        assertEquals(1, veri.stops.size)
        val durak = veri.stops.single()
        assertEquals("4732", durak.id)
        assertNull(durak.grup)
        assertEquals(3, durak.yaklasinBildirimDk)
        assertTrue(favoriDurakFiltreyeUyar(durak, FavoriGrupFiltresi.TUMU))
        assertTrue(favoriDurakFiltreyeUyar(durak, FavoriGrupFiltresi.GENEL))
        assertFalse(favoriDurakFiltreyeUyar(durak, FavoriGrupFiltresi.EV))
        assertFalse(favoriDurakFiltreyeUyar(durak, FavoriGrupFiltresi.OKUL))
    }

    @Test
    fun favoriGruplariNormallesirBilinmeyenGenelOlur() {
        val ham = """{"version":1,"stops":[
            {"id":"1","code":"a","name":"A","grup":" EV "},
            {"id":"2","code":"b","name":"B","grup":"okul"},
            {"id":"3","code":"c","name":"C","grup":"bilinmeyen"},
            {"id":"4","code":"d","name":"D","grup":null}
        ],"lines":[]}"""
        val veri = (favoriVerisiniCoz(ham) as FavoriCozum.Ok).veri
        assertEquals(listOf("ev", "okul", null, null), veri.stops.map { it.grup })
        assertEquals(listOf("1"), favoriDuraklariFiltrele(veri.stops, FavoriGrupFiltresi.EV).map { it.id })
        assertEquals(listOf("2"), favoriDuraklariFiltrele(veri.stops, FavoriGrupFiltresi.OKUL).map { it.id })
        assertEquals(listOf("3", "4"), favoriDuraklariFiltrele(veri.stops, FavoriGrupFiltresi.GENEL).map { it.id })
        assertEquals(4, favoriDuraklariFiltrele(veri.stops, FavoriGrupFiltresi.TUMU).size)
    }

    @Test
    fun favoriBilinmeyenYeniSurumdeEzilmez() {
        assertEquals(
            FavoriCozum.Sifirla(yeniSurum = true),
            favoriVerisiniCoz("""{"version":2,"stops":[{"id":"1"}],"lines":[]}"""),
        )
    }

    @Test
    fun favoriBozukJsonVeTekBozukEleman() {
        assertEquals(FavoriCozum.Sifirla(), favoriVerisiniCoz("bozuk-json"))
        assertEquals(FavoriCozum.Sifirla(), favoriVerisiniCoz("""{"version":0,"stops":[]}"""))
        val karisik = """{"version":1,"stops":[
            {"id":"1","code":"a","name":"A","grup":"ev"},
            {"id":"2","code":"b","name":"B","grup":{"x":1}},
            {"id":"3","code":"c","name":"C"}
        ],"lines":[]}"""
        val veri = (favoriVerisiniCoz(karisik) as FavoriCozum.Ok).veri
        assertEquals(listOf("1", "3"), veri.stops.map { it.id })
        assertEquals("ev", veri.stops[0].grup)
        assertNull(veri.stops[1].grup)
    }

    @Test
    fun favoriGrupNormalleDegerleri() {
        assertEquals("ev", favoriGrupNormalle(" EV "))
        assertEquals("okul", favoriGrupNormalle("Okul"))
        assertNull(favoriGrupNormalle("genel"))
        assertNull(favoriGrupNormalle(""))
        assertNull(favoriGrupNormalle(null))
    }

    // --- B3: veri durumu tazelik eşikleri ---

    @Test
    fun veriDurumuKayitYoksaYok() {
        val ozet = veriDurumuTuret(simdiMs = 1_000_000L, sonBasariliVeriMs = null, apiSaglik = true)
        assertEquals(VeriTazeligi.YOK, ozet.tazelik)
        assertNull(ozet.yasMs)
        assertTrue(ozet.apiSaglik)
    }

    @Test
    fun veriDurumu45SnEsigi() {
        val simdi = 1_000_000L
        val tamEsik = veriDurumuTuret(simdi, simdi - 45_000L, apiSaglik = true)
        assertEquals(VeriTazeligi.TAZE, tamEsik.tazelik)
        assertEquals(45_000L, tamEsik.yasMs)

        val bayat = veriDurumuTuret(simdi, simdi - 45_001L, apiSaglik = true)
        assertEquals(VeriTazeligi.BAYAT, bayat.tazelik)
        assertEquals(45_001L, bayat.yasMs)

        val esik = veriDurumuTuret(simdi, simdi - 45_001L, apiSaglik = true, bayatEsikMs = 60_000L)
        assertEquals(VeriTazeligi.TAZE, esik.tazelik)
    }

    @Test
    fun veriDurumuNegatifYasSifirSayilirVeApiBayragiTasinir() {
        val simdi = 1_000_000L
        val ileri = veriDurumuTuret(simdi, simdi + 5_000L, apiSaglik = false)
        assertEquals(0L, ileri.yasMs)
        assertEquals(VeriTazeligi.TAZE, ileri.tazelik)
        assertFalse(ileri.apiSaglik)
    }

    // --- B4: çoklu hat araç birleştirme/anahtar ---

    private val anaHat = HaritaHatBaglami(944, "H/44", "Hat 44", 1, "Gidiş")
    private val ekHat = HaritaHatBaglami(9621, "H/44", "Hat 44", 2, "Dönüş")

    @Test
    fun haritaAraclariBirlestirAyniPlakayiFarkliHatlardaKorurAyniHattaTekrarlamaz() {
        val a = Vehicle(plate = "46AB123", busNo = "7")
        val gruplar = listOf(
            HatAracGrubu(anaHat, listOf(a, a.copy())),
            HatAracGrubu(ekHat, listOf(a)),
        )
        val sonuc = haritaAraclariBirlestir(gruplar)
        assertEquals(2, sonuc.size)
        assertEquals("H/44", sonuc[0].hat.code)
        assertEquals("944/1", ekHatAnahtari(sonuc[0].hat))
        assertEquals("9621/2", ekHatAnahtari(sonuc[1].hat))
        assertEquals("H/44", sonuc[0].arac.lineCode)
        assertEquals("H/44", sonuc[1].arac.lineCode)
        assertNotEquals(haritaAracAnahtari(sonuc[0]), haritaAracAnahtari(sonuc[1]))
    }

    @Test
    fun haritaAraclariBirlestirBosVeSirayiKorur() {
        assertTrue(haritaAraclariBirlestir(emptyList()).isEmpty())
        val a1 = Vehicle(plate = "46A1", busNo = "1", lineCode = "H/44")
        val a2 = Vehicle(plate = "46A2", busNo = "2", lineCode = "H/44")
        val sonuc = haritaAraclariBirlestir(
            listOf(
                HatAracGrubu(anaHat, listOf(a1)),
                HatAracGrubu(ekHat, listOf(a2)),
            ),
        )
        assertEquals(listOf("46A1", "46A2"), sonuc.map { it.arac.plate })
        assertEquals(listOf("944/1", "9621/2"), sonuc.map { ekHatAnahtari(it.hat) })
    }

    @Test
    fun haritaAracAnahtariHatYonuVeKoduIcerir() {
        val arac = Vehicle(plate = "46AB123", busNo = "7")
        val ayniKodFarkliYon = HaritaHatBaglami(9621, "H/44", "", 1, "Gidiş")
        val farkliKod = HaritaHatBaglami(944, "C30", "", 1, "Gidiş")
        assertNotEquals(
            haritaAracAnahtari(anaHat, arac),
            haritaAracAnahtari(ekHat, arac),
        )
        assertNotEquals(
            haritaAracAnahtari(anaHat, arac),
            haritaAracAnahtari(farkliKod, arac),
        )
        assertNotEquals(
            haritaAracAnahtari(anaHat, arac),
            haritaAracAnahtari(ayniKodFarkliYon, arac),
        )
        assertNotEquals(
            haritaAracAnahtari(anaHat, arac),
            haritaAracAnahtari(anaHat, Vehicle(plate = "46AB123", busNo = "8")),
        )
    }
}
