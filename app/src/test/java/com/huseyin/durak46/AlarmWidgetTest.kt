package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmWidgetTest {
    private val simdi = 1_000_000_000L

    private fun bus(sn: Int) = ApproachingBus(busCode = "H$sn", timeToStop = sn)

    @Test
    fun esiktenUzaktakiOtobusIcinDeAlarmAdayiSecilir() {
        assertEquals("H900", alarmAdayi(listOf(bus(900)), 300, simdi, null)?.busCode)
        assertNull(alarmAdayi(listOf(bus(300 + ALARM_ONDEN_KURMA_SN + 1)), 300, simdi, null))
    }

    @Test
    fun bildirilenOtobusAtlanipSiradakiSecilir() {
        val buslar = listOf(bus(200), bus(700))
        assertEquals("H700", alarmAdayi(buslar, 300, simdi, simdi + 210_000L)?.busCode)
    }

    @Test
    fun gecenOtobusWidgettaGosterilmez() {
        val liste = listOf(
            WidgetOtobus(hatKodu = "A", hedefEpochMs = simdi - 1),
            WidgetOtobus(hatKodu = "B", hedefEpochMs = simdi + 1),
        )
        assertEquals(listOf("B"), widgetGorunurOtobusler(liste, simdi).map { it.hatKodu })
    }
}
