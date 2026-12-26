package com.huseyin.durak46

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Konum çözümü: gerçek konum ya da (izin yok / konum alınamadı ise) şehir merkezi örneği.
 */
data class KonumSonucu(
    val latitude: Double,
    val longitude: Double,
    val ornekKonum: Boolean = false,
    val izinYok: Boolean = false,
) {
    companion object {
        const val MERKEZ_LAT = 37.583816
        const val MERKEZ_LNG = 36.926011

        fun sehirMerkezi(izinYok: Boolean) =
            KonumSonucu(MERKEZ_LAT, MERKEZ_LNG, ornekKonum = true, izinYok = izinYok)
    }
}

private const val AZAMI_KONUM_YASI_MS = 10L * 60L * 1000L
private const val TEK_SEFER_ZAMAN_ASIMI_MS = 8_000L
private val KONUM_SAGLAYICILARI = listOf(
    LocationManager.GPS_PROVIDER,
    LocationManager.NETWORK_PROVIDER,
    LocationManager.PASSIVE_PROVIDER,
)

fun konumIzniVar(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

/**
 * Framework LocationManager ile tek seferlik konum:
 * izin yoksa → şehir merkezi (izinYok=true);
 * izin varsa gps/network/passive lastKnown içinden en yeni ve yaşı ≤ 10 dk olan kayıt;
 * yoksa tek seferlik konum güncellemesi (en fazla ~8 sn);
 * yine yoksa → şehir merkezi.
 * Sürekli GPS dinleme yoktur; dinleyici iş bitince veya timeout'ta kaldırılır.
 */
@SuppressLint("MissingPermission")
suspend fun konumBul(context: Context): KonumSonucu {
    if (!konumIzniVar(context)) return KonumSonucu.sehirMerkezi(izinYok = true)
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return KonumSonucu.sehirMerkezi(izinYok = false)

    val enYeniLastKnown = KONUM_SAGLAYICILARI
        .mapNotNull { saglayici ->
            try {
                lm.getLastKnownLocation(saglayici)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        .filter { konumYasiMs(it) <= AZAMI_KONUM_YASI_MS }
        .minByOrNull { konumYasiMs(it) }

    if (enYeniLastKnown != null) {
        KonumDeposu.kaydet(context, enYeniLastKnown.latitude, enYeniLastKnown.longitude)
        return KonumSonucu(enYeniLastKnown.latitude, enYeniLastKnown.longitude)
    }

    val taze = tekSeferlikKonum(lm)
    if (taze != null) {
        KonumDeposu.kaydet(context, taze.latitude, taze.longitude)
        return KonumSonucu(taze.latitude, taze.longitude)
    }

    return KonumSonucu.sehirMerkezi(izinYok = false)
}

private fun konumYasiMs(location: Location): Long {
    val mono = location.elapsedRealtimeNanos
    return if (mono > 0L) {
        ((SystemClock.elapsedRealtimeNanos() - mono) / 1_000_000L).coerceAtLeast(0L)
    } else {
        (System.currentTimeMillis() - location.time).coerceAtLeast(0L)
    }
}

@SuppressLint("MissingPermission")
private suspend fun tekSeferlikKonum(lm: LocationManager): Location? {
    val adaylar = KONUM_SAGLAYICILARI.filter { saglayici ->
        saglayici != LocationManager.PASSIVE_PROVIDER &&
            try {
                lm.isProviderEnabled(saglayici)
            } catch (_: Exception) {
                false
            }
    }
    if (adaylar.isEmpty()) return null

    return withTimeoutOrNull(TEK_SEFER_ZAMAN_ASIMI_MS) {
        suspendCancellableCoroutine<Location?> { cont ->
            val dinleyici = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    lm.removeUpdates(this)
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) = Unit
            }
            val kayitli = mutableListOf<String>()
            for (saglayici in adaylar) {
                try {
                    lm.requestSingleUpdate(saglayici, dinleyici, Looper.getMainLooper())
                    kayitli.add(saglayici)
                } catch (_: SecurityException) {
                    // Bu sağlayıcı için izin yetersiz (ör. yalnız COARSE + GPS) → diğerini dene.
                } catch (_: IllegalArgumentException) {
                    // Sağlayıcı yok → diğerini dene.
                }
            }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(dinleyici) } }
            if (kayitli.isEmpty() && cont.isActive) cont.resume(null)
        }
    }
}

/** Gerçek (örnek olmayan) son konumun kalıcı kaydı; hava durumu bu konumu kullanır. */
internal object KonumDeposu {
    private const val PREFS = "durak46_konum"
    private const val ANAHTAR_LAT = "lat"
    private const val ANAHTAR_LNG = "lng"
    private const val ANAHTAR_ZAMAN = "zaman_ms"

    fun kaydet(context: Context, lat: Double, lng: Double) {
        if (!lat.isFinite() || !lng.isFinite()) return
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(ANAHTAR_LAT, lat.toRawBits())
                .putLong(ANAHTAR_LNG, lng.toRawBits())
                .putLong(ANAHTAR_ZAMAN, System.currentTimeMillis())
                .apply()
        }
    }

    fun oku(context: Context): Pair<Double, Double>? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(ANAHTAR_LAT) || !prefs.contains(ANAHTAR_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(ANAHTAR_LAT, 0L))
        val lng = Double.fromBits(prefs.getLong(ANAHTAR_LNG, 0L))
        if (!lat.isFinite() || !lng.isFinite() || lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return lat to lng
    }
}
