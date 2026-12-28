package com.huseyin.durak46

import org.junit.Assert.assertEquals
import org.junit.Test

class SesliAlarmTest {
    @Test
    fun sesliAlarmCumlesiTrHatli() {
        assertEquals(
            "H/1 hattı Ulu Cami durağına yaklaşıyor, 2 dakika kaldı.",
            sesliAlarmCumlesi("H/1", "Ulu Cami", 2, Dil.TR),
        )
    }

    @Test
    fun sesliAlarmCumlesiEnHatli() {
        assertEquals(
            "Line H/1 is approaching Ulu Cami stop, 2 min left.",
            sesliAlarmCumlesi("H/1", "Ulu Cami", 2, Dil.EN),
        )
    }

    @Test
    fun sesliAlarmCumlesiHatKoduYokken() {
        assertEquals(
            "Ulu Cami durağına yaklaşıyor, 1 dakika kaldı.",
            sesliAlarmCumlesi("  ", " Ulu Cami ", 1, Dil.TR),
        )
        assertEquals(
            "Approaching Ulu Cami stop, 5 min left.",
            sesliAlarmCumlesi(null, "Ulu Cami", 5, Dil.EN),
        )
    }

    @Test
    fun sesliAlarmCumlesiKaynakSablonuylaAyni() {
        val tr = SesliAlarmSablonu(
            hatli = "%1\$s hattı %2\$s durağına yaklaşıyor, %3\$d dakika kaldı.",
            hatsiz = "%1\$s durağına yaklaşıyor, %2\$d dakika kaldı.",
        )
        assertEquals(
            sesliAlarmCumlesi("C30", "Şehir Hastanesi", 3, Dil.TR),
            sesliAlarmCumlesi("C30", "Şehir Hastanesi", 3, Dil.TR, tr),
        )
    }
}
