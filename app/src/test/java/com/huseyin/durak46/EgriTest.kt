package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EgriTest {

    @Test
    fun `bos nokta listesi null nokta ve bos segment doner`() {
        assertTrue(catmullRomSegmentleri(emptyList()).isEmpty())
        assertNull(egriNoktasi(emptyList<EgriNoktasi>(), 0f))
        assertNull(egriNoktasi(emptyList<EgriNoktasi>(), 0.5f))
    }

    @Test
    fun `tek nokta her t degerinde ayni noktayi doner`() {
        val nokta = EgriNoktasi(12f, 34f)
        val liste = listOf(nokta)
        assertTrue(catmullRomSegmentleri(liste).isEmpty())
        assertEquals(nokta, egriNoktasi(liste, 0f))
        assertEquals(nokta, egriNoktasi(liste, 0.5f))
        assertEquals(nokta, egriNoktasi(liste, 1f))
    }

    @Test
    fun `iki nokta tek duz segment uretir ve uclarda noktalara esit`() {
        val a = EgriNoktasi(0f, 0f)
        val b = EgriNoktasi(100f, 20f)
        val segmentler = catmullRomSegmentleri(listOf(a, b))
        assertEquals(1, segmentler.size)
        val bas = egriNoktasi(segmentler, 0f)
        val son = egriNoktasi(segmentler, 1f)
        assertEquals(a.x, bas!!.x, 1e-4f)
        assertEquals(a.y, bas.y, 1e-4f)
        assertEquals(b.x, son!!.x, 1e-4f)
        assertEquals(b.y, son.y, 1e-4f)
        val orta = egriNoktasi(segmentler, 0.5f)!!
        assertEquals(50f, orta.x, 1e-3f)
        assertEquals(10f, orta.y, 1e-3f)
    }

    @Test
    fun `coklu noktada t sifir ilk ve t bir son noktada`() {
        val noktalar = listOf(
            EgriNoktasi(10f, 30f),
            EgriNoktasi(50f, 70f),
            EgriNoktasi(90f, 30f),
            EgriNoktasi(130f, 70f),
        )
        assertEquals(3, catmullRomSegmentleri(noktalar).size)
        val ilk = egriNoktasi(noktalar, 0f)!!
        val son = egriNoktasi(noktalar, 1f)!!
        assertEquals(noktalar.first().x, ilk.x, 1e-4f)
        assertEquals(noktalar.first().y, ilk.y, 1e-4f)
        assertEquals(noktalar.last().x, son.x, 1e-4f)
        assertEquals(noktalar.last().y, son.y, 1e-4f)
    }

    @Test
    fun `t sinirlari kirpilir`() {
        val noktalar = listOf(
            EgriNoktasi(0f, 0f),
            EgriNoktasi(40f, 50f),
            EgriNoktasi(80f, 0f),
        )
        val alt = egriNoktasi(noktalar, -1f)!!
        val ust = egriNoktasi(noktalar, 2f)!!
        assertEquals(0f, alt.x, 1e-4f)
        assertEquals(0f, alt.y, 1e-4f)
        assertEquals(80f, ust.x, 1e-4f)
        assertEquals(0f, ust.y, 1e-4f)
        val seg = catmullRomSegmentleri(noktalar).first()
        val kb = kubikNokta(seg, -0.5f)
        val ks = kubikNokta(seg, 1.5f)
        assertEquals(seg.baslangic, kb)
        assertEquals(seg.bitis, ks)
    }

    @Test
    fun `dogrultusal noktalarda egri kabaca dogru uzerinde kalir`() {
        val noktalar = listOf(0f, 25f, 50f, 75f, 100f).map { x -> EgriNoktasi(x, 40f) }
        val segmentler = catmullRomSegmentleri(noktalar)
        assertEquals(4, segmentler.size)
        var oncekiX = -1f
        for (i in 0..100) {
            val p = egriNoktasi(segmentler, i / 100f)!!
            assertEquals(40f, p.y, 1e-3f)
            assertTrue("x artan olmali: ${p.x}", p.x >= oncekiX)
            oncekiX = p.x
        }
        assertEquals(0f, egriNoktasi(noktalar, 0f)!!.x, 1e-4f)
        assertEquals(100f, egriNoktasi(noktalar, 1f)!!.x, 1e-4f)
    }

    @Test
    fun `kontrol noktalari komşu araliga kirpilir ve tasma olmaz`() {
        // Duzensiz aralikli keskin sirali noktalar: ham Catmull-Rom kontrol noktalari
        // segment kutusunun disina tasar; kirpma sonrasi hepsi kutu icinde kalmali.
        val noktalar = listOf(
            EgriNoktasi(0f, 0f),
            EgriNoktasi(2f, 100f),
            EgriNoktasi(100f, 100f),
            EgriNoktasi(101f, 0f),
        )
        val segmentler = catmullRomSegmentleri(noktalar)
        assertEquals(3, segmentler.size)
        segmentler.forEach { s ->
            val minX = minOf(s.baslangic.x, s.bitis.x)
            val maxX = maxOf(s.baslangic.x, s.bitis.x)
            val minY = minOf(s.baslangic.y, s.bitis.y)
            val maxY = maxOf(s.baslangic.y, s.bitis.y)
            assertTrue(s.kontrol1.x in minX..maxX && s.kontrol1.y in minY..maxY)
            assertTrue(s.kontrol2.x in minX..maxX && s.kontrol2.y in minY..maxY)
        }
        for (i in 0..200) {
            val p = egriNoktasi(segmentler, i / 200f)
            assertNotNull(p)
            // Float yuvarlama payi (1e-3) disinda tasma olmamali; kirpma oncesi ham
            // Catmull-Rom degerleri bu araligin belirgin disina cikiyordu.
            assertTrue("x tasmamali: ${p!!.x}", p.x >= -1e-3f && p.x <= 101f + 1e-3f)
            assertTrue("y tasmamali: ${p.y}", p.y >= -1e-3f && p.y <= 100f + 1e-3f)
        }
    }

    @Test
    fun `egri dugum noktalarindan gecer ve segment sinirlari surekli`() {
        val noktalar = listOf(
            EgriNoktasi(0f, 50f),
            EgriNoktasi(30f, 10f),
            EgriNoktasi(60f, 80f),
            EgriNoktasi(90f, 20f),
        )
        val segmentler = catmullRomSegmentleri(noktalar)
        for ((i, nokta) in noktalar.withIndex()) {
            val t = i.toFloat() / (noktalar.size - 1)
            val p = egriNoktasi(segmentler, t)!!
            assertEquals(nokta.x, p.x, 1e-3f)
            assertEquals(nokta.y, p.y, 1e-3f)
        }
        // Segment birlesim noktalari ayni: onceki bitis == sonraki baslangic.
        for (i in 0 until segmentler.size - 1) {
            assertEquals(segmentler[i].bitis, segmentler[i + 1].baslangic)
        }
    }
}
