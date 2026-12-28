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
import java.util.Locale

@Serializable
data class FavoriDurak(
    @Serializable(with = EsnekDizeSerializer::class) val id: String = "",
    val code: String = "",
    val name: String = "",
    /** "Yaklaşınca bildir" eşiği (dakika): 1, 3, 5; kapalıysa null (eski kayıtlarda yok → null). */
    val yaklasinBildirimDk: Int? = null,
    /** "ev" / "okul"; null = Genel (eski kayıtlarda alan yok → null). */
    val grup: String? = null,
)

internal const val FAVORI_GRUP_EV = "ev"
internal const val FAVORI_GRUP_OKUL = "okul"
internal val FAVORI_GECERLI_GRUPLAR = setOf(FAVORI_GRUP_EV, FAVORI_GRUP_OKUL)

internal fun favoriGrupNormalle(grup: String?): String? =
    grup?.trim()?.lowercase(Locale.ROOT)?.takeIf { it in FAVORI_GECERLI_GRUPLAR }

/** Favoriler listesindeki grup filtresi (Tümü / Genel / Ev / Okul). */
enum class FavoriGrupFiltresi { TUMU, GENEL, EV, OKUL }

internal fun favoriDurakFiltreyeUyar(durak: FavoriDurak, filtre: FavoriGrupFiltresi): Boolean = when (filtre) {
    FavoriGrupFiltresi.TUMU -> true
    FavoriGrupFiltresi.GENEL -> favoriGrupNormalle(durak.grup) == null
    FavoriGrupFiltresi.EV -> favoriGrupNormalle(durak.grup) == FAVORI_GRUP_EV
    FavoriGrupFiltresi.OKUL -> favoriGrupNormalle(durak.grup) == FAVORI_GRUP_OKUL
}

internal fun favoriDuraklariFiltrele(
    duraklar: List<FavoriDurak>,
    filtre: FavoriGrupFiltresi,
): List<FavoriDurak> = duraklar.filter { favoriDurakFiltreyeUyar(it, filtre) }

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
internal const val FAVORI_SURUM = 1
internal val FAVORI_GECERLI_BILDIRIM_DK = setOf(1, 3, 5)
private const val FAVORI_AD_SECIMLER = "durak46_favoriler"
private const val FAVORI_ANAHTAR = "favoriler_json"

private val FAVORI_JSON = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal sealed interface FavoriCozum {
    data class Ok(val veri: FavoriVerisi) : FavoriCozum
    /** yeniSurum=true: bilinmeyen ileri şema; kayıtlı veriyi ezmeden boş dön. */
    data class Sifirla(val yeniSurum: Boolean = false) : FavoriCozum
}

private inline fun <reified T> favoriElemanlariCoz(oge: JsonElement?): List<T> {
    val dizi = oge as? JsonArray ?: return emptyList()
    return dizi.mapNotNull { eleman ->
        runCatching { FAVORI_JSON.decodeFromJsonElement<T>(eleman) }.getOrNull()
    }
}

/**
 * Favori JSON'unu saf olarak çözer (Android bağımlılığı yok; unit test edilebilir).
 * Eski v1 kayıtlarda grup alanı yoksa null (Genel) olur; favoriler kaybolmaz.
 * Bilinmeyen grup değerleri de Genel'e düşer.
 */
internal fun favoriVerisiniCoz(ham: String): FavoriCozum {
    return try {
        val kok = FAVORI_JSON.parseToJsonElement(ham) as? JsonObject
            ?: return FavoriCozum.Sifirla()
        val surum = when (val surumElemani = kok["version"]) {
            null -> FAVORI_SURUM
            is JsonPrimitive -> surumElemani.intOrNull
            else -> null
        } ?: return FavoriCozum.Sifirla()
        if (surum > FAVORI_SURUM) {
            // Bilinmeyen yeni şema: kayıtlı veriyi EZMEDEN boş listeyle dön.
            return FavoriCozum.Sifirla(yeniSurum = true)
        }
        if (surum < FAVORI_SURUM) return FavoriCozum.Sifirla()
        // Eleman bazlı çözüm: bozuk tek favori diğer favorileri düşürmez.
        val stops = favoriElemanlariCoz<FavoriDurak>(kok["stops"])
            .filter { it.id.isNotBlank() }
            .distinctBy { it.id }
            .map {
                it.copy(
                    yaklasinBildirimDk = it.yaklasinBildirimDk
                        ?.takeIf { dk -> dk in FAVORI_GECERLI_BILDIRIM_DK },
                    grup = favoriGrupNormalle(it.grup),
                )
            }
        val lines = favoriElemanlariCoz<FavoriHat>(kok["lines"])
            .filter { it.id != 0 }
            .distinctBy { it.id }
        FavoriCozum.Ok(FavoriVerisi(version = surum, stops = stops, lines = lines))
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        FavoriCozum.Sifirla()
    }
}

class FavoriDeposu(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(FAVORI_AD_SECIMLER, Context.MODE_PRIVATE)

    suspend fun oku(): FavoriVerisi = withContext(Dispatchers.IO) {
        val ham = prefs.getString(FAVORI_ANAHTAR, null) ?: return@withContext FavoriVerisi()
        when (val cozum = favoriVerisiniCoz(ham)) {
            is FavoriCozum.Ok -> cozum.veri
            is FavoriCozum.Sifirla -> if (cozum.yeniSurum) FavoriVerisi() else sifirla()
        }
    }

    suspend fun yaz(veri: FavoriVerisi) = withContext(Dispatchers.IO) {
        try {
            prefs.edit().putString(FAVORI_ANAHTAR, FAVORI_JSON.encodeToString(veri)).apply()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Yazma başarısız olsa bile uygulama çalışmaya devam eder.
        }
    }

    private fun sifirla(): FavoriVerisi {
        val bos = FavoriVerisi()
        try {
            prefs.edit().putString(FAVORI_ANAHTAR, FAVORI_JSON.encodeToString(bos)).apply()
        } catch (_: Throwable) {
            // yoksay
        }
        return bos
    }

    companion object {
        val GECERLI_BILDIRIM_DK = FAVORI_GECERLI_BILDIRIM_DK
    }
}
