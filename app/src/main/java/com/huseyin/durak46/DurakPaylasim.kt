package com.huseyin.durak46

import android.content.Context
import android.content.Intent
import java.util.Locale

/** Paylaşım metni şablonları; UI R.string kaynaklarından doldurur, testler sabit şablon verir. */
internal data class PaylasimSablonu(
    val durakKodlu: String,
    val durakKodsuz: String,
    val hat: String,
    val uygulamaAdi: String,
)

/**
 * Paylaşım metnini kurar: durak adı + (varsa) durak kodu + uygulama adı.
 * Konum/ETA/koordinat bilinçli olarak YOKTUR (hızlı bayatlar, gizlilik).
 */
internal fun durakPaylasimMetni(
    durakAdi: String,
    durakKodu: String,
    sablon: PaylasimSablonu,
): String {
    val ad = durakAdi.trim().ifEmpty { "—" }
    val kod = durakKodu.trim()
    return if (kod.isNotEmpty()) {
        String.format(Locale.ROOT, sablon.durakKodlu, ad, kod, sablon.uygulamaAdi)
    } else {
        String.format(Locale.ROOT, sablon.durakKodsuz, ad, sablon.uygulamaAdi)
    }
}

/** Paylaşım metnini kurar: hat kodu + hat adı + uygulama adı (yön/ETA/konum yok). */
internal fun hatPaylasimMetni(
    hatKodu: String,
    hatAdi: String,
    sablon: PaylasimSablonu,
): String = String.format(
    Locale.ROOT,
    sablon.hat,
    hatKodu.trim().ifEmpty { "—" },
    hatAdi.trim().ifEmpty { "—" },
    sablon.uygulamaAdi,
)

/** ACTION_SEND text/plain chooser. Chooser yoksa/başlatılamazsa sessizce yut. */
internal fun paylasimBaslat(context: Context, metin: String, baslik: String) {
    runCatching {
        val niyet = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, metin)
        }
        context.startActivity(Intent.createChooser(niyet, baslik))
    }
}
