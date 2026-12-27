package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Test

class EtaHalkaTest {

    @Test
    fun `normal oran kalan bolu ilk toplamdir`() {
        assertEquals(0.5f, etaHalkaOrani(kalanSn = 60, ilkToplamSn = 120), 1e-6f)
        assertEquals(1f, etaHalkaOrani(kalanSn = 120, ilkToplamSn = 120), 1e-6f)
        assertEquals(0.25f, etaHalkaOrani(kalanSn = 30, ilkToplamSn = 120), 1e-6f)
    }

    @Test
    fun `kalan ilk toplami asarsa bire kirpilir`() {
        assertEquals(1f, etaHalkaOrani(kalanSn = 180, ilkToplamSn = 120), 1e-6f)
        assertEquals(1f, etaHalkaOrani(kalanSn = Int.MAX_VALUE, ilkToplamSn = 1), 1e-6f)
    }

    @Test
    fun `ilk toplam sifir veya negatifse tam halka doner`() {
        assertEquals(1f, etaHalkaOrani(kalanSn = 90, ilkToplamSn = 0), 1e-6f)
        assertEquals(1f, etaHalkaOrani(kalanSn = 0, ilkToplamSn = 0), 1e-6f)
        assertEquals(1f, etaHalkaOrani(kalanSn = 90, ilkToplamSn = -10), 1e-6f)
    }

    @Test
    fun `kalan sifir veya negatifse oran sifirdir`() {
        assertEquals(0f, etaHalkaOrani(kalanSn = 0, ilkToplamSn = 120), 1e-6f)
        assertEquals(0f, etaHalkaOrani(kalanSn = -5, ilkToplamSn = 120), 1e-6f)
    }
}
