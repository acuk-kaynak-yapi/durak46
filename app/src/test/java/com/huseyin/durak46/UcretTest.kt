package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UcretTest {

    private fun bacak(
        kod: String,
        dt: String = "2026-12-30T10:00:00+03:00",
        at: String = "2026-12-30T10:20:00+03:00",
        tip: Int = 1,
        fs: Int = 1,
        ts: Int = 2,
    ) = YolBacagi(
        arrivalTime = at,
        departureTime = dt,
        fromStop = YolDurak(id = fs, name = "D$fs"),
        toStop = YolDurak(id = ts, name = "D$ts"),
        line = YolHatti(code = kod, name = kod, type = tip),
    )

    private fun yurume(dt: String = "2026-12-30T10:10:00+03:00") = bacak(
        kod = "Y",
        dt = dt,
        at = dt,
        tip = 1000,
    )

    private fun alternatif(vararg bacaklar: YolBacagi) = YolAlternatifi(legs = bacaklar.toList())

    // --- A: hat kodu normalizasyonu ---

    @Test
    fun `hat kodu isletme onekini atar`() {
        assertEquals("253", hatKoduNormalle("E/253"))
        assertEquals("63", hatKoduNormalle("B/63"))
        assertEquals("44", hatKoduNormalle(" h/44 "))
        assertEquals("30B", hatKoduNormalle("30b"))
        assertEquals("7", hatKoduNormalle("7"))
        assertEquals("", hatKoduNormalle("E/"))
    }

    // --- A: yolcu tipi ---

    @Test
    fun `yolcu tipi varsayilan tam ve tarife degerleri`() {
        assertEquals(YolcuTipi.TAM, YolcuTipi.fromString(null))
        assertEquals(YolcuTipi.TAM, YolcuTipi.fromString("bilinmeyen"))
        assertEquals(YolcuTipi.INDIRIMLI, YolcuTipi.fromString(" INDIRIMLI "))
        assertEquals(YolcuTipi.TEMASSIZ, YolcuTipi.fromString("temassiz"))
        assertEquals(3800, YolcuTipi.TAM.ucretKurus)
        assertEquals(1800, YolcuTipi.INDIRIMLI.ucretKurus)
        assertEquals(4050, YolcuTipi.TEMASSIZ.ucretKurus)
    }

    @Test
    fun `ucret metni iki hane gosterir`() {
        assertEquals("38,00", ucretMetni(3800, java.util.Locale.forLanguageTag("tr-TR")))
        assertEquals("40.50", ucretMetni(4050, java.util.Locale.US))
    }

    // --- A: tek biniş ve yürüme ---

    @Test
    fun `tek biniş kisilere gore ucretlenir`() {
        val tek = listOf(bacak("H/44"))
        assertEquals(3800, yolUcretiHesapla(tek, YolcuTipi.TAM).toplamKurus)
        assertEquals(1800, yolUcretiHesapla(tek, YolcuTipi.INDIRIMLI).toplamKurus)
        assertEquals(4050, yolUcretiHesapla(tek, YolcuTipi.TEMASSIZ).toplamKurus)
        val tam = yolUcretiHesapla(tek, YolcuTipi.TAM)
        assertEquals(1, tam.binenBacakSayisi)
        assertEquals(0, tam.ucretsizAktarmaSayisi)
        assertEquals(1, tam.bacaklar.size)
    }

    @Test
    fun `yurume bacaklari ucretlendirilmez`() {
        assertTrue(yolBacagiYurumeMi(yurume()))
        assertTrue(yolBacagiYurumeMi(bacak("Y", tip = 1)))
        assertFalse(yolBacagiYurumeMi(bacak("H/44")))
        val ucret = yolUcretiHesapla(listOf(yurume(), yurume()), YolcuTipi.TAM)
        assertEquals(0, ucret.toplamKurus)
        assertEquals(0, ucret.binenBacakSayisi)
        assertTrue(ucret.bacaklar.isEmpty())
    }

    // --- A: ücretsiz aktarma çiftleri + 70 dk ---

    @Test
    fun `ucretsiz aktarma cifti 70 dk icinde ikinci binisi ucretsiz yapar`() {
        val bacaklar = listOf(
            bacak("E/7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("B/8", dt = "2026-12-30T10:30:00+03:00", at = "2026-12-30T10:45:00+03:00"),
        )
        val ucret = yolUcretiHesapla(bacaklar, YolcuTipi.TAM)
        assertEquals(3800, ucret.toplamKurus)
        assertEquals(2, ucret.binenBacakSayisi)
        assertEquals(1, ucret.ucretsizAktarmaSayisi)
        assertFalse(ucret.bacaklar[0].ucretsizAktarma)
        assertTrue(ucret.bacaklar[1].ucretsizAktarma)
        assertEquals(0, ucret.bacaklar[1].tutarKurus)
        // İndirimli KahramanKart'ta ücretsiz aktarma devam eder; temassızda her biniş ücretlidir.
        assertEquals(1800, yolUcretiHesapla(bacaklar, YolcuTipi.INDIRIMLI).toplamKurus)
        val temassiz = yolUcretiHesapla(bacaklar, YolcuTipi.TEMASSIZ)
        assertEquals(8100, temassiz.toplamKurus)
        assertEquals(0, temassiz.ucretsizAktarmaSayisi)
        assertFalse(temassiz.bacaklar[1].ucretsizAktarma)
        assertEquals(4050, temassiz.bacaklar[1].tutarKurus)
    }

    @Test
    fun `ucretsiz aktarma cifti ters yonde de gecerli`() {
        val bacaklar = listOf(
            bacak("8", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:05:00+03:00"),
            bacak("7", dt = "2026-12-30T10:10:00+03:00", at = "2026-12-30T10:20:00+03:00"),
        )
        assertEquals(3800, yolUcretiHesapla(bacaklar, YolcuTipi.TAM).toplamKurus)
    }

    @Test
    fun `70 dakika sinirda ucretsiz bir dakika sonra ucretli`() {
        val tam70 = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("8", dt = "2026-12-30T11:10:00+03:00", at = "2026-12-30T11:20:00+03:00"),
        )
        assertEquals(3800, yolUcretiHesapla(tam70, YolcuTipi.TAM).toplamKurus)

        val asan = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("8", dt = "2026-12-30T11:10:01+03:00", at = "2026-12-30T11:20:00+03:00"),
        )
        val ucret = yolUcretiHesapla(asan, YolcuTipi.TAM)
        assertEquals(7600, ucret.toplamKurus)
        assertEquals(0, ucret.ucretsizAktarmaSayisi)
    }

    @Test
    fun `tum resmi ucretsiz aktarma ciftleri taninir`() {
        val ciftler = listOf(
            "7" to "8",
            "3" to "18",
            "11" to "18",
            "12" to "18",
            "33" to "18",
            "35" to "16",
            "30B" to "18",
            "36B" to "18",
            "39B" to "37",
            "32B" to "37",
        )
        for ((a, b) in ciftler) {
            val bacaklar = listOf(
                bacak(a, dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
                bacak(b, dt = "2026-12-30T10:25:00+03:00", at = "2026-12-30T10:40:00+03:00"),
            )
            val ucret = yolUcretiHesapla(bacaklar, YolcuTipi.TAM)
            assertEquals("$a-$b çifti ücretsiz olmalı", 1, ucret.ucretsizAktarmaSayisi)
            assertEquals("$a-$b toplamı", 3800, ucret.toplamKurus)
        }
    }

    @Test
    fun `cift olmayan veya zamanı bozuk aktarma ucretlidir`() {
        val ciftDegil = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("9", dt = "2026-12-30T10:30:00+03:00", at = "2026-12-30T10:40:00+03:00"),
        )
        assertEquals(7600, yolUcretiHesapla(ciftDegil, YolcuTipi.TAM).toplamKurus)

        val bozukIkinciDt = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00"),
            bacak("8", dt = "bozuk-zaman"),
        )
        val ucret1 = yolUcretiHesapla(bozukIkinciDt, YolcuTipi.TAM)
        assertEquals(7600, ucret1.toplamKurus)
        assertEquals(0, ucret1.ucretsizAktarmaSayisi)

        val bozukIlkDt = listOf(
            bacak("7", dt = ""),
            bacak("8", dt = "2026-12-30T10:30:00+03:00"),
        )
        assertEquals(7600, yolUcretiHesapla(bozukIlkDt, YolcuTipi.TAM).toplamKurus)

        val geriZaman = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00"),
            bacak("8", dt = "2026-12-30T09:59:00+03:00"),
        )
        assertEquals(7600, yolUcretiHesapla(geriZaman, YolcuTipi.TAM).toplamKurus)
    }

    @Test
    fun `yurume bacagi aktarma zincirini bolmez ve ucretlendirilmez`() {
        val bacaklar = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            yurume("2026-12-30T10:10:00+03:00"),
            bacak("8", dt = "2026-12-30T10:20:00+03:00", at = "2026-12-30T10:35:00+03:00"),
        )
        val ucret = yolUcretiHesapla(bacaklar, YolcuTipi.TAM)
        assertEquals(3800, ucret.toplamKurus)
        assertEquals(2, ucret.binenBacakSayisi)
        assertEquals(1, ucret.ucretsizAktarmaSayisi)
        assertEquals(listOf(0, 2), ucret.bacaklar.map { it.bacakIndex })
    }

    @Test
    fun `uc bacakta ilk aktarma ucretsiz ikincisi degilse toplam iki bilet`() {
        val bacaklar = listOf(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:10:00+03:00"),
            bacak("8", dt = "2026-12-30T10:15:00+03:00", at = "2026-12-30T10:25:00+03:00"),
            bacak("22", dt = "2026-12-30T10:30:00+03:00", at = "2026-12-30T10:50:00+03:00"),
        )
        val ucret = yolUcretiHesapla(bacaklar, YolcuTipi.TAM)
        assertEquals(7600, ucret.toplamKurus)
        assertEquals(3, ucret.binenBacakSayisi)
        assertEquals(1, ucret.ucretsizAktarmaSayisi)
    }

    // --- C: aktarma riski (<3 dk) ---

    @Test
    fun `uc dakikadan kisa aktarma riskli etiketlenir`() {
        val riskli = alternatif(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("8", dt = "2026-12-30T10:22:59+03:00", at = "2026-12-30T10:35:00+03:00"),
        )
        assertEquals(2, enKisaAktarmaDk(riskli))

        val sinirda = alternatif(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("8", dt = "2026-12-30T10:23:00+03:00", at = "2026-12-30T10:35:00+03:00"),
        )
        assertNull(enKisaAktarmaDk(sinirda))
    }

    @Test
    fun `aktarma riski tek bacakta bozuk zamanda ve bol yurumede yoktur`() {
        assertNull(enKisaAktarmaDk(alternatif(bacak("7"))))
        val bozuk = alternatif(
            bacak("7", at = "bozuk"),
            bacak("8", dt = "2026-12-30T10:22:00+03:00"),
        )
        assertNull(enKisaAktarmaDk(bozuk))
        val yurumeli = alternatif(
            bacak("7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            yurume("2026-12-30T10:20:30+03:00"),
            bacak("8", dt = "2026-12-30T10:21:00+03:00", at = "2026-12-30T10:35:00+03:00"),
        )
        assertEquals(1, enKisaAktarmaDk(yurumeli))
    }

    // --- C: rota imzası ---

    @Test
    fun `rota imzasi ayni icerikte ayni zaman degisince farkli`() {
        val a = alternatif(
            bacak("E/7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("B/8", dt = "2026-12-30T10:25:00+03:00", at = "2026-12-30T10:40:00+03:00"),
        )
        val b = alternatif(
            bacak("E/7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("B/8", dt = "2026-12-30T10:25:00+03:00", at = "2026-12-30T10:40:00+03:00"),
        )
        val c = alternatif(
            bacak("E/7", dt = "2026-12-30T10:00:00+03:00", at = "2026-12-30T10:20:00+03:00"),
            bacak("B/8", dt = "2026-12-30T10:30:00+03:00", at = "2026-12-30T10:45:00+03:00"),
        )
        assertEquals(yolImzasi(listOf(a)), yolImzasi(listOf(b)))
        assertNotEquals(yolImzasi(listOf(a)), yolImzasi(listOf(c)))
        assertNotEquals(yolImzasi(listOf(a)), yolImzasi(emptyList()))
    }

    @Test
    fun `rota imzasi yalniz duration degisince farkli`() {
        val temel = alternatif(bacak("7")).copy(
            duration = 600,
            waiting = 120,
            walkingDistance = 250,
            distance = 5200,
        )
        val ayni = temel.copy()
        val durationFarkli = temel.copy(duration = 601)
        val waitingFarkli = temel.copy(waiting = 121)
        val yurumeFarkli = temel.copy(walkingDistance = 251)
        val mesafeFarkli = temel.copy(distance = 5201)
        assertEquals(yolImzasi(listOf(temel)), yolImzasi(listOf(ayni)))
        assertNotEquals(yolImzasi(listOf(temel)), yolImzasi(listOf(durationFarkli)))
        assertNotEquals(yolImzasi(listOf(temel)), yolImzasi(listOf(waitingFarkli)))
        assertNotEquals(yolImzasi(listOf(temel)), yolImzasi(listOf(yurumeFarkli)))
        assertNotEquals(yolImzasi(listOf(temel)), yolImzasi(listOf(mesafeFarkli)))
    }

    @Test
    fun `rota imzasi ayni ani farkli saat dilimi biciminde esitler`() {
        val z = alternatif(
            bacak(
                "E/7",
                dt = "2026-12-30T07:00:00Z",
                at = "2026-12-30T07:20:00Z",
            ),
        )
        val ofset = alternatif(
            bacak(
                "E/7",
                dt = "2026-12-30T10:00:00+03:00",
                at = "2026-12-30T10:20:00+03:00",
            ),
        )
        assertEquals(yolImzasi(listOf(z)), yolImzasi(listOf(ofset)))
    }
}
