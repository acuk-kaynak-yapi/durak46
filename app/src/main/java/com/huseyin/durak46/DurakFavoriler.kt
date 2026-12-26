package com.huseyin.durak46

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

@Serializable
data class FavoriDurak(
    @Serializable(with = EsnekDizeSerializer::class) val id: String = "",
    val code: String = "",
    val name: String = "",
    /** "Yaklaşınca bildir" eşiği (dakika): 1, 3, 5; kapalıysa null (eski kayıtlarda yok → null). */
    val yaklasinBildirimDk: Int? = null,
)

@Serializable
data class FavoriHat(
    val id: Int = 0,
    val code: String = "",
    val name: String = "",
    val direction: Int = 0,
    val directionName: String = "",
)

/** Cihazdaki favori JSON'unun kökü: {"version":1,"stops":[...],"lines":[...]} */
@Serializable
data class FavoriVerisi(
    val version: Int = 1,
    val stops: List<FavoriDurak> = emptyList(),
    val lines: List<FavoriHat> = emptyList(),
)

/**
 * Favoriler yalnızca cihazda (SharedPreferences + kotlinx JSON). Hesap/ağ yok.
 * Okuma/yazma Dispatchers.IO üzerinde; bozuk veri sessiz çökme yok, boş başlatılıp ezilir.
 */
class FavoriDeposu(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(AD_SECIMLER, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun oku(): FavoriVerisi = withContext(Dispatchers.IO) {
        val ham = prefs.getString(ANAHTAR, null) ?: return@withContext FavoriVerisi()
        try {
            val kok = json.parseToJsonElement(ham) as? JsonObject
                ?: return@withContext sifirla()
            val surum = when (val surumElemani = kok["version"]) {
                null -> SURUM
                is JsonPrimitive -> surumElemani.intOrNull
                else -> null
            } ?: return@withContext sifirla()
            if (surum > SURUM) {
                // Bilinmeyen yeni şema: kayıtlı veriyi EZMEDEN boş listeyle dön.
                return@withContext FavoriVerisi()
            }
            if (surum < SURUM) {
                return@withContext sifirla()
            }
            // Eleman bazlı çözüm: bozuk tek favori diğer favorileri düşürmez.
            val stops = elemanlariCoz<FavoriDurak>(kok["stops"])
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .map {
                    it.copy(
                        yaklasinBildirimDk = it.yaklasinBildirimDk
                            ?.takeIf { dk -> dk in GECERLI_BILDIRIM_DK },
                    )
                }
            val lines = elemanlariCoz<FavoriHat>(kok["lines"])
                .filter { it.id != 0 }
                .distinctBy { it.id }
            FavoriVerisi(version = surum, stops = stops, lines = lines)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Bozuk/okunamayan veri: sessiz çökme yok; boş başlat ve hatalı veriyi ez.
            sifirla()
        }
    }

    private inline fun <reified T> elemanlariCoz(oge: JsonElement?): List<T> {
        val dizi = oge as? JsonArray ?: return emptyList()
        return dizi.mapNotNull { eleman ->
            runCatching { json.decodeFromJsonElement<T>(eleman) }.getOrNull()
        }
    }

    suspend fun yaz(veri: FavoriVerisi) = withContext(Dispatchers.IO) {
        try {
            prefs.edit().putString(ANAHTAR, json.encodeToString(veri)).apply()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Yazma başarısız olsa bile uygulama çalışmaya devam eder.
        }
    }

    private fun sifirla(): FavoriVerisi {
        val bos = FavoriVerisi()
        try {
            prefs.edit().putString(ANAHTAR, json.encodeToString(bos)).apply()
        } catch (_: Throwable) {
            // yoksay
        }
        return bos
    }

    companion object {
        private const val AD_SECIMLER = "durak46_favoriler"
        private const val ANAHTAR = "favoriler_json"
        private const val SURUM = 1
        val GECERLI_BILDIRIM_DK = setOf(1, 3, 5)
    }
}
