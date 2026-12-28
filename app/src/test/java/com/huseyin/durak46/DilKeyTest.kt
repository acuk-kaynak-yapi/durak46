package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class DilKeyTest {
    private fun oku(klasor: String): Map<String, String> {
        val adaylar = listOf(
            File("src/main/res/$klasor/strings.xml"),
            File("app/src/main/res/$klasor/strings.xml"),
            File("../app/src/main/res/$klasor/strings.xml"),
        )
        val dosya = adaylar.firstOrNull { it.isFile }
            ?: error("strings.xml bulunamadi: $klasor")
        val belge = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(dosya)
        val dugumler = belge.getElementsByTagName("string")
        val sonuc = LinkedHashMap<String, String>()
        for (i in 0 until dugumler.length) {
            val dugum = dugumler.item(i) as Element
            sonuc[dugum.getAttribute("name")] = dugum.textContent.orEmpty()
        }
        return sonuc
    }

    @Test
    fun trVeEnAnahtarKumeleriBirebirEsit() {
        val tr = oku("values")
        val en = oku("values-en")
        assertTrue(tr.isNotEmpty())
        assertEquals(tr.keys, en.keys)
    }

    @Test
    fun enDegerlerindeTurkceOzelKarakterYok() {
        val en = oku("values-en")
        val yasak = "çğıöşüÇĞİÖŞÜ"
        val ihlaller = en.filterValues { deger -> deger.any { it in yasak } }
            .map { (k, v) -> "$k=$v" }
        // Ozel ad istisnasi yok: mevcut EN degerlerinin tamami temiz olmali.
        assertTrue("EN degerlerinde Turkce ozel karakter: $ihlaller", ihlaller.isEmpty())
    }
}
