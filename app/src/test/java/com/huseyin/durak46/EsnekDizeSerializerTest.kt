package com.huseyin.durak46

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EsnekDizeSerializerTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun nearbyStop_sayiKimliklerStringeNormalizeEdilir() {
        val stop = json.decodeFromString<NearbyStop>(
            """{"busStopId":123,"busStopCode":456,"busStopName":"Test"}""",
        )
        assertEquals("123", stop.busStopId)
        assertEquals("456", stop.busStopCode)
        assertEquals("Test", stop.busStopName)
    }

    @Test
    fun nearbyStop_stringKimliklerAynenKorunur() {
        val stop = json.decodeFromString<NearbyStop>(
            """{"busStopId":"123","busStopCode":"C-456"}""",
        )
        assertEquals("123", stop.busStopId)
        assertEquals("C-456", stop.busStopCode)
    }

    @Test
    fun nearbyStop_nullKimlikBosDizeOlur() {
        val stop = json.decodeFromString<NearbyStop>(
            """{"busStopId":null,"busStopCode":null}""",
        )
        assertEquals("", stop.busStopId)
        assertEquals("", stop.busStopCode)
    }

    @Test
    fun approachingBus_lineIdSayiVeDizeKabulEdilir() {
        val sayi = json.decodeFromString<ApproachingBus>("""{"lineId":944}""")
        val dize = json.decodeFromString<ApproachingBus>("""{"lineId":"944"}""")
        assertEquals("944", sayi.lineId)
        assertEquals("944", dize.lineId)
    }

    @Test
    fun approachingBus_nullableBusLocation() {
        val yok = json.decodeFromString<ApproachingBus>("""{"lineId":"1"}""")
        val varOlan = json.decodeFromString<ApproachingBus>(
            """{"lineId":"1","busLocation":{"latitude":41.0,"longitude":29.0}}""",
        )
        assertNull(yok.busLocation)
        assertEquals(41.0, varOlan.busLocation?.latitude ?: -1.0, 0.0)
        assertEquals(29.0, varOlan.busLocation?.longitude ?: -1.0, 0.0)
    }

    @Test
    fun searchStop_idSayiVeDizeKabulEdilir() {
        val sayi = json.decodeFromString<SearchStop>("""{"id":77,"name":"A"}""")
        val dize = json.decodeFromString<SearchStop>("""{"id":"77","name":"A"}""")
        assertEquals("77", sayi.id)
        assertEquals("77", dize.id)
    }

    @Test
    fun lineStop_idSayiVeDizeKabulEdilir() {
        val sayi = json.decodeFromString<LineStop>("""{"id":42,"name":"Durak"}""")
        val dize = json.decodeFromString<LineStop>("""{"id":"42","name":"Durak"}""")
        assertEquals("42", sayi.id)
        assertEquals("42", dize.id)
    }

    @Test
    fun vehicle_stopIdleriSayiVeDizeKabulEdilirVeKonumNullable() {
        val arac = json.decodeFromString<Vehicle>(
            """{"plate":"34ABC","nextStopId":10,"previousStopId":"9"}""",
        )
        assertEquals("10", arac.nextStopId)
        assertEquals("9", arac.previousStopId)
        assertNull(arac.location)

        val konumlu = json.decodeFromString<Vehicle>(
            """{"nextStopId":"10","location":{"latitude":40.5,"longitude":29.5}}""",
        )
        assertEquals(40.5, konumlu.location?.latitude ?: -1.0, 0.0)
        assertEquals(29.5, konumlu.location?.longitude ?: -1.0, 0.0)
    }

    @Test
    fun favoriDurak_idSayiVeDizeUyumlu() {
        val sayi = json.decodeFromString<FavoriDurak>("""{"id":123,"name":"Favori"}""")
        val dize = json.decodeFromString<FavoriDurak>("""{"id":"123","name":"Favori"}""")
        assertEquals("123", sayi.id)
        assertEquals("123", dize.id)
    }

    @Test
    fun serializeStringOlarakYazar() {
        val metin = json.encodeToString(NearbyStop(busStopId = "123", busStopCode = "456"))
        assertTrue(metin.contains("\"busStopId\":\"123\""))
        assertTrue(metin.contains("\"busStopCode\":\"456\""))
    }
}
