package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime

class YeniOzelliklerTest {

    // --- Tema ---

    @Test
    fun temaAltiTemaVarsayilaniLacivertGece() {
        assertEquals(13, DurakTemasi.entries.size)
        assertEquals(DurakTemasi.MARAS_RENKLI, DurakTemasi.varsayilan)
        assertEquals(DurakTemasi.MARAS_RENKLI, DurakTemasi.fromString(null))
        assertEquals(DurakTemasi.MARAS_RENKLI, DurakTemasi.fromString(""))
        assertEquals(DurakTemasi.MARAS_RENKLI, DurakTemasi.fromString("bilinmeyen"))
    }

    @Test
    fun temaFromStringTumAnahtarlariCozer() {
        assertEquals(DurakTemasi.LACIVERT_GECE, DurakTemasi.fromString("lacivert_gece"))
        assertEquals(DurakTemasi.SAF_GECE, DurakTemasi.fromString("saf_gece"))
        assertEquals(DurakTemasi.ACIK_MAVI, DurakTemasi.fromString(" acik_mavi "))
        assertEquals(DurakTemasi.TURKUAZ, DurakTemasi.fromString("TURKUAZ"))
        assertEquals(DurakTemasi.MOR_AKSAM, DurakTemasi.fromString("mor_aksam"))
        assertEquals(DurakTemasi.ORMAN_YESILI, DurakTemasi.fromString("orman_yesili"))
    }

    @Test
    fun temaPaletleriKoyuAcikBayragiDogru() {
        assertTrue(DurakTemasi.LACIVERT_GECE.palet.koyu)
        assertTrue(DurakTemasi.SAF_GECE.palet.koyu)
        assertTrue(DurakTemasi.TURKUAZ.palet.koyu)
        assertTrue(DurakTemasi.MOR_AKSAM.palet.koyu)
        assertTrue(DurakTemasi.ORMAN_YESILI.palet.koyu)
        assertEquals(false, DurakTemasi.ACIK_MAVI.palet.koyu)
    }

    @Test
    fun journeysErrorAlaniCozulurVeMesajiTasinir() {
        val govde = """
            {"data":{"data":[],"error":{"code":404,"detail":"rota_yok","message":"Uygun rota bulunamadı"}},"meta":{"fetched_at":"2026-12-28T10:00:00Z"}}
        """.trimIndent()
        val veri = yolYanitiniCoz(govde)
        assertEquals(0, veri.items.size)
        assertNotNull(veri.error)
        val sonuc = YolSonucu(veri.items, veri.error)
        assertEquals("Uygun rota bulunamadı", sonuc.hataMesaji)
    }

    @Test
    fun journeysErrorYoksaHataMesajiBos() {
        val veri = yolYanitiniCoz("""{"data":{"data":[]},"meta":{}}""")
        assertNull(veri.error)
        assertEquals("", YolSonucu(veri.items, veri.error).hataMesaji)
        val detayli = yolYanitiniCoz("""{"data":{"error":{"code":1,"detail":"ayrinti","message":"  "}},"meta":{}}""")
        assertEquals("ayrinti", YolSonucu(detayli.items, detayli.error).hataMesaji)
    }

    @Test
    fun journeysCode0BosErrorHataSayilmaz() {
        val govde = """
            {"data":{"data":[],"error":{"code":0,"detail":"","message":""}},"meta":{}}
        """.trimIndent()
        val veri = yolYanitiniCoz(govde)
        assertNotNull(veri.error)
        assertNull(yolHatasiNormalize(veri.error))
        val sonuc = YolSonucu(veri.items, yolHatasiNormalize(veri.error))
        assertNull(sonuc.hata)
        assertEquals("", sonuc.hataMesaji)
        // code 0 olsa bile message/detail doluysa hata korunur.
        val dolu = yolHatasiNormalize(YolHatasi(code = 0, detail = "detay", message = "mesaj"))
        assertNotNull(dolu)
        assertEquals("mesaj", YolSonucu(emptyList(), dolu).hataMesaji)
        // code != 0 ve mesajlar bos olsa da hata sayilir.
        assertNotNull(yolHatasiNormalize(YolHatasi(code = 500, detail = "", message = "")))
        // Tamamen bos zarf hatasi yok sayilir.
        assertNull(yolHatasiNormalize(null))
    }

    // --- Dil ---

    @Test
    fun dilNormalizeVeBilinmeyenTrFallback() {
        assertEquals(Dil.EN, Dil.fromString("en"))
        assertEquals(Dil.EN, Dil.fromString(" EN "))
        assertEquals(Dil.EN, Dil.fromString("en-US"))
        assertEquals(Dil.EN, Dil.fromString("en_US"))
        assertEquals(Dil.TR, Dil.fromString("tr"))
        assertEquals(Dil.TR, Dil.fromString("tr-TR"))
        assertEquals(Dil.TR, Dil.fromString("de"))
        assertEquals(Dil.TR, Dil.fromString(""))
        assertEquals(Dil.TR, Dil.fromString(null))
        assertEquals("tr-TR", Dil.TR.locale().toLanguageTag())
        assertEquals("en-US", Dil.EN.locale().toLanguageTag())
    }

    // --- Pazar 04:00 (Europe/Istanbul, UTC+3 sabit) ---

    private fun istanbul(zaman: String): Long =
        OffsetDateTime.parse(zaman).toInstant().toEpochMilli()

    @Test
    fun pazar0400KalanSureSabitGirdilerle() {
        // Pazar 03:00 -> aynı gün 04:00: 1 saat
        assertEquals(
            3_600_000L,
            pazar0400KalanMs(istanbul("2026-12-27T03:00:00+03:00")),
        )
        // Cumartesi 12:00 -> Pazar 04:00: 16 saat
        assertEquals(
            16L * 3_600_000L,
            pazar0400KalanMs(istanbul("2026-12-26T12:00:00+03:00")),
        )
        // Pazar tam 04:00 -> gelecek hafta Pazar 04:00: 7 gün
        assertEquals(
            7L * 24L * 3_600_000L,
            pazar0400KalanMs(istanbul("2026-12-27T04:00:00+03:00")),
        )
        // Pazartesi 05:00 -> sonraki Pazar 04:00: 5 gün 23 saat
        assertEquals(
            5L * 24L * 3_600_000L + 23L * 3_600_000L,
            pazar0400KalanMs(istanbul("2026-12-28T05:00:00+03:00")),
        )
        // Pazar 04:00:01 -> gelecek hafta (tam 1 hafta - 1 sn)
        assertEquals(
            7L * 24L * 3_600_000L - 1_000L,
            pazar0400KalanMs(istanbul("2026-12-27T04:00:01+03:00")),
        )
    }

    // --- Hava weather_code eşleme sınırları ---

    @Test
    fun havaKoduSinirlari() {
        assertEquals(HavaDurumuTuru.ACIK, havaTuru(0))
        assertEquals(HavaDurumuTuru.AZ_BULUTLU, havaTuru(1))
        assertEquals(HavaDurumuTuru.PARCALI, havaTuru(2))
        assertEquals(HavaDurumuTuru.KAPALI, havaTuru(3))
        assertEquals(HavaDurumuTuru.SIS, havaTuru(45))
        assertEquals(HavaDurumuTuru.SIS, havaTuru(48))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(44))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(49))
        assertEquals(HavaDurumuTuru.CIRPINTI, havaTuru(51))
        assertEquals(HavaDurumuTuru.CIRPINTI, havaTuru(53))
        assertEquals(HavaDurumuTuru.CIRPINTI, havaTuru(55))
        assertEquals(HavaDurumuTuru.DONUK_CIRPINTI, havaTuru(56))
        assertEquals(HavaDurumuTuru.DONUK_CIRPINTI, havaTuru(57))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(60))
        assertEquals(HavaDurumuTuru.YAGMUR, havaTuru(61))
        assertEquals(HavaDurumuTuru.YAGMUR, havaTuru(63))
        assertEquals(HavaDurumuTuru.YAGMUR, havaTuru(65))
        assertEquals(HavaDurumuTuru.DONUK_YAGMUR, havaTuru(66))
        assertEquals(HavaDurumuTuru.DONUK_YAGMUR, havaTuru(67))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(70))
        assertEquals(HavaDurumuTuru.KAR, havaTuru(71))
        assertEquals(HavaDurumuTuru.KAR, havaTuru(73))
        assertEquals(HavaDurumuTuru.KAR, havaTuru(75))
        assertEquals(HavaDurumuTuru.KAR, havaTuru(77))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(78))
        assertEquals(HavaDurumuTuru.SAGANAK, havaTuru(80))
        assertEquals(HavaDurumuTuru.SAGANAK, havaTuru(81))
        assertEquals(HavaDurumuTuru.SAGANAK, havaTuru(82))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(84))
        assertEquals(HavaDurumuTuru.KAR_SAGANAGI, havaTuru(85))
        assertEquals(HavaDurumuTuru.KAR_SAGANAGI, havaTuru(86))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(94))
        assertEquals(HavaDurumuTuru.FIRTINA, havaTuru(95))
        assertEquals(HavaDurumuTuru.DOLU_FIRTINA, havaTuru(96))
        assertEquals(HavaDurumuTuru.DOLU_FIRTINA, havaTuru(99))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(100))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(-1))
        assertEquals(HavaDurumuTuru.BILINMIYOR, havaTuru(null))
    }

    @Test
    fun havaYanitiniCozGunleriEsler() {
        val govde = """
            {"daily":{
              "time":["2026-12-26","2026-12-27"],
              "temperature_2m_max":[9.4,11.0],
              "temperature_2m_min":[1.2,-0.5],
              "weather_code":[3,61],
              "precipitation_probability_max":[20,80]
            }}
        """.trimIndent()
        val veri = havaYanitiniCoz(govde)
        assertNotNull(veri)
        veri!!
        assertEquals(2, veri.gunler.size)
        assertEquals("2026-12-26", veri.gunler[0].tarih)
        assertEquals(3, veri.gunler[0].kod)
        assertEquals(9.4, veri.gunler[0].maxC!!, 0.001)
        assertEquals(1.2, veri.gunler[0].minC!!, 0.001)
        assertEquals(20, veri.gunler[0].yagis)
        assertEquals(61, veri.gunler[1].kod)
        assertEquals(80, veri.gunler[1].yagis)
    }

    @Test
    fun havaYanitiniCozEksikVeBozukVerideDayanikli() {
        assertNull(havaYanitiniCoz("bozuk json"))
        assertNull(havaYanitiniCoz("{}"))
        assertNull(havaYanitiniCoz("""{"daily":{"time":[]}}"""))
        val kismi = havaYanitiniCoz(
            """{"daily":{"time":["2026-12-26"],"weather_code":[null],"temperature_2m_max":[null]}}""",
        )
        assertNotNull(kismi)
        assertEquals(1, kismi!!.gunler.size)
        assertNull(kismi.gunler[0].kod)
        assertNull(kismi.gunler[0].maxC)
    }

    // --- Süre biçimlendirme TR/EN ---

    private val simdi = 1_000_000L

    @Test
    fun kalanSureMetniTrVeEn() {
        assertEquals("şimdi", kalanSureMetni(simdi - 1, simdi))
        assertEquals("now", kalanSureMetni(simdi - 1, simdi, Dil.EN))
        assertEquals("45 sn", kalanSureMetni(simdi + 45_000, simdi))
        assertEquals("45 sec", kalanSureMetni(simdi + 45_000, simdi, Dil.EN))
        assertEquals("2 dk 05 sn", kalanSureMetni(simdi + 125_000, simdi))
        assertEquals("2 min 05 sec", kalanSureMetni(simdi + 125_000, simdi, Dil.EN))
        // Saniye yukarı yuvarlanır: 124.001 sn -> 125 sn
        assertEquals("2 min 05 sec", kalanSureMetni(simdi + 124_001, simdi, Dil.EN))
    }

    @Test
    fun sureMetniTrVeEn() {
        assertEquals("0 sn", sureMetni(0))
        assertEquals("0 sec", sureMetni(0, Dil.EN))
        assertEquals("45 sn", sureMetni(45))
        assertEquals("45 sec", sureMetni(45, Dil.EN))
        assertEquals("2 dk 05 sn", sureMetni(125))
        assertEquals("2 min 05 sec", sureMetni(125, Dil.EN))
    }

    @Test
    fun kalanDakikaMetniTrVeEn() {
        assertEquals("şimdi", kalanDakikaMetni(simdi, simdi))
        assertEquals("now", kalanDakikaMetni(simdi, simdi, Dil.EN))
        assertEquals("5 dk", kalanDakikaMetni(simdi + 300_000, simdi))
        assertEquals("5 min", kalanDakikaMetni(simdi + 300_000, simdi, Dil.EN))
        assertEquals("6 min", kalanDakikaMetni(simdi + 301_000, simdi, Dil.EN))
    }

    // --- Güzergâh şekli (GeoJSON + format'sız) ---

    @Test
    fun shapeGeoJsonFeatureLineStringLngLat() {
        val govde = """
            {"data":{"type":"Feature","geometry":{"type":"LineString","coordinates":[[36.92,37.50],[36.93,37.51]]},"properties":{}},"meta":{}}
        """.trimIndent()
        val noktalar = shapeKoordinatlariCoz(govde)
        assertNotNull(noktalar)
        assertEquals(2, noktalar!!.size)
        assertEquals(37.50, noktalar[0].latitude, 0.0001)
        assertEquals(36.92, noktalar[0].longitude, 0.0001)
        assertEquals(37.51, noktalar[1].latitude, 0.0001)
        assertEquals(36.93, noktalar[1].longitude, 0.0001)
    }

    @Test
    fun shapeGeoJsonFeatureCollectionMultiLineString() {
        val govde = """
            {"data":{"type":"FeatureCollection","features":[
              {"type":"Feature","geometry":{"type":"LineString","coordinates":[[36.90,37.50],[36.91,37.51]]}},
              {"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[[[36.92,37.52],[36.93,37.53]],[[36.94,37.54],[36.95,37.55]]]}}
            ]},"meta":{}}
        """.trimIndent()
        val noktalar = shapeKoordinatlariCoz(govde)!!
        assertEquals(6, noktalar.size)
        assertEquals(37.50, noktalar[0].latitude, 0.0001)
        assertEquals(36.95, noktalar[5].longitude, 0.0001)
        assertEquals(37.55, noktalar[5].latitude, 0.0001)
    }

    @Test
    fun shapeVarsayilanLineCoordinates() {
        val govde = """
            {"data":{"lineCoordinates":[{"latitude":37.50,"longitude":36.92},{"latitude":37.51,"longitude":36.93}]},"meta":{}}
        """.trimIndent()
        val noktalar = shapeKoordinatlariCoz(govde)!!
        assertEquals(2, noktalar.size)
        assertEquals(37.50, noktalar[0].latitude, 0.0001)
        assertEquals(36.92, noktalar[0].longitude, 0.0001)
    }

    @Test
    fun shapeGecersizVeBozukVerideNull() {
        assertNull(shapeKoordinatlariCoz("bozuk"))
        assertNull(shapeKoordinatlariCoz("{}"))
        assertNull(shapeKoordinatlariCoz("""{"data":{"type":"Feature","geometry":{"type":"LineString","coordinates":[[36.92,37.50]]}}}"""))
        assertNull(shapeKoordinatlariCoz("""{"data":{"type":"Feature","geometry":{"type":"LineString","coordinates":[[36.92,"x"],[36.93,37.51]]}}}"""))
        assertNull(shapeKoordinatlariCoz("""{"data":{"type":"Feature","geometry":{"type":"Point","coordinates":[36.92,37.50]}}}"""))
        assertNull(shapeKoordinatlariCoz("""{"data":{"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[]}}}"""))
    }
}
