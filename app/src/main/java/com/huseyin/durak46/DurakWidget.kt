package com.huseyin.durak46

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

/**
 * Widget durumu: durak adı, hat kodu ve kalan süre etiketleri + hedef zamanı epoch (ms).
 * Chronometer base'i her çizimde epoch'tan hesaplanır; sayaç sayısı saklanmaz.
 */
@Serializable
internal data class WidgetOtobus(
    val hatKodu: String = "",
    val hatAdi: String = "",
    val hedefEpochMs: Long = 0L,
)

@Serializable
internal data class WidgetDurumu(
    val favoriVar: Boolean = false,
    val stopId: String = "",
    val stopAdi: String = "",
    val guncellemeMs: Long = 0L,
    val otobusler: List<WidgetOtobus> = emptyList(),
)

internal object DurakWidgetDeposu {
    private const val PREFS = "durak46_widget_durum"
    private const val ANAHTAR = "durum_json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Synchronized
    fun oku(context: Context): WidgetDurumu {
        val ham = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(ANAHTAR, null)
        }.getOrNull()
        if (ham.isNullOrBlank()) return WidgetDurumu()
        return runCatching { json.decodeFromString<WidgetDurumu>(ham) }.getOrDefault(WidgetDurumu())
    }

    @Synchronized
    fun kaydet(context: Context, durum: WidgetDurumu) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(ANAHTAR, json.encodeToString(durum))
                .apply()
        }
    }
}

internal object DurakWidgetGuncelleyici {
    fun tumWidgetlariYenile(context: Context) {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app) ?: return
        val idler = mgr.getAppWidgetIds(
            ComponentName(app, DurakWidgetProvider::class.java),
        )
        if (idler.isEmpty()) return
        widgetlariYenile(context, idler)
    }

    fun widgetlariYenile(context: Context, idler: IntArray) {
        if (idler.isEmpty()) return
        val app = context.applicationContext
        val durum = DurakWidgetDeposu.oku(app)
        val gorunum = olustur(app, durum)
        val mgr = AppWidgetManager.getInstance(app) ?: return
        idler.forEach { id ->
            runCatching { mgr.updateAppWidget(id, gorunum) }
        }
        DurakWidgetYonetici.sayacBitisiniPlanla(app, durum)
    }

    private fun olustur(context: Context, durum: WidgetDurumu): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_durak46)
        val palet = AyarlarDeposu.tema(context).palet
        val dil = AyarlarDeposu.dil(context)
        val simdiMs = System.currentTimeMillis()
        val otobusler = widgetGorunurOtobusler(durum.otobusler, simdiMs)
        fun metin(id: Int, vararg args: Any): String = DurakDilYardimcisi.metin(context, id, *args)
        val acilisNiyeti = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        listOf(
            R.id.widget_kok,
            R.id.widget_satirlar,
            R.id.widget_satir_1,
            R.id.widget_satir_2,
            R.id.widget_satir_3,
            R.id.widget_mesaj,
        ).forEach { id -> rv.setOnClickPendingIntent(id, acilisNiyeti) }

        // Tema paleti: arka plan, rozet ve tüm metin/kronometre renkleri programatik set edilir.
        arkaPlanRengi(rv, R.id.widget_kok, palet.widgetArkaPlan.argbInt())
        rv.setTextColor(R.id.widget_baslik, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_alt_bilgi, palet.widgetSoluk.argbInt())
        rv.setTextColor(R.id.widget_sayac_1, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_hat_1, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_hat_2, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_hat_3, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_kalan_2, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_kalan_3, palet.widgetMetin.argbInt())
        rv.setTextColor(R.id.widget_mesaj, palet.widgetMetin.argbInt())
        listOf(R.id.widget_rozet_1, R.id.widget_rozet_2, R.id.widget_rozet_3).forEach { id ->
            arkaPlanRengi(rv, id, palet.widgetVurgu.argbInt())
            rv.setTextColor(id, palet.widgetVurguYazi.argbInt())
        }

        rv.setTextViewText(
            R.id.widget_baslik,
            if (durum.favoriVar) {
                durum.stopAdi.ifBlank { metin(R.string.widget_favori_durak) }
            } else {
                metin(R.string.app_name)
            },
        )
        val altBilgi = when {
            !durum.favoriVar -> metin(R.string.widget_favori_aciklama)
            otobusler.isEmpty() && durum.guncellemeMs == 0L ->
                metin(R.string.widget_otobus_getiriliyor)
            otobusler.isEmpty() -> metin(R.string.widget_yaklasan_yok)
            else -> metin(R.string.widget_son_guncelleme, saatMetni(durum.guncellemeMs, dil.locale()))
        }
        rv.setTextViewText(R.id.widget_alt_bilgi, altBilgi)

        val simdiElapsedMs = SystemClock.elapsedRealtime()
        for (i in 0..2) {
            val otobus = otobusler.getOrNull(i)
            val satirId = when (i) {
                0 -> R.id.widget_satir_1
                1 -> R.id.widget_satir_2
                else -> R.id.widget_satir_3
            }
            if (!durum.favoriVar || otobus == null) {
                rv.setViewVisibility(satirId, View.GONE)
                continue
            }
            rv.setViewVisibility(satirId, View.VISIBLE)
            val rozetId = when (i) {
                0 -> R.id.widget_rozet_1
                1 -> R.id.widget_rozet_2
                else -> R.id.widget_rozet_3
            }
            val adId = when (i) {
                0 -> R.id.widget_hat_1
                1 -> R.id.widget_hat_2
                else -> R.id.widget_hat_3
            }
            rv.setTextViewText(rozetId, otobus.hatKodu.ifBlank { "—" })
            rv.setTextViewText(adId, otobus.hatAdi.ifBlank { metin(R.string.hat) })
            val sayacId = when (i) {
                0 -> R.id.widget_sayac_1
                1 -> R.id.widget_kalan_2
                else -> R.id.widget_kalan_3
            }
            // Üç satır da canlı sayaç: yenileme beklemeden kendiliğinden güncellenir.
            val base = simdiElapsedMs + (otobus.hedefEpochMs - simdiMs)
            rv.setChronometer(sayacId, base, null, true)
            rv.setChronometerCountDown(sayacId, true)
        }

        val mesaj = when {
            !durum.favoriVar -> metin(R.string.widget_favori_ekle)
            otobusler.isEmpty() && durum.guncellemeMs == 0L ->
                metin(R.string.widget_otobus_getiriliyor)
            otobusler.isEmpty() -> metin(R.string.widget_yaklasan_yok)
            else -> ""
        }
        if (mesaj.isNotEmpty()) {
            rv.setViewVisibility(R.id.widget_satirlar, View.GONE)
            rv.setViewVisibility(R.id.widget_mesaj, View.VISIBLE)
            rv.setTextViewText(R.id.widget_mesaj, mesaj)
        } else {
            rv.setViewVisibility(R.id.widget_satirlar, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_mesaj, View.GONE)
        }
        return rv
    }

    /** Android 12+ renklendirme XML'deki yuvarlak köşeleri korur; eskisinde düz renge düşülür. */
    private fun arkaPlanRengi(rv: RemoteViews, id: Int, renk: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(renk))
        } else {
            rv.setInt(id, "setBackgroundColor", renk)
        }
    }
}

/** Varış zamanı geçmiş otobüsler gösterilmez; sayaç eksiye düşmez. */
internal fun widgetGorunurOtobusler(otobusler: List<WidgetOtobus>, simdiMs: Long): List<WidgetOtobus> =
    otobusler.filter { it.hedefEpochMs > simdiMs }

/**
 * WorkManager planlaması: 15 dk periyot (esneklik 5 dk), ağ bağlıyken çalışır.
 * Widget yoksa ve alarmlı favori de yoksa hiç planlanmaz (istek bütçesi).
 */
internal object DurakWidgetYonetici {
    private const val PERIYODIK_AD = "durak46_yenileme_periyodik"
    private const val TEK_AD = "durak46_yenileme_tek"
    private const val KONTROL_PREFS = "durak46_widget_kontrol"
    private const val ANAHTAR_SON_TEK_ISTEK = "son_tek_istek_ms"
    private const val TEK_ISTEK_ARALIGI_MS = 10_000L

    internal const val ACTION_WIDGET_CIZ = "com.huseyin.durak46.action.WIDGET_CIZ"
    private const val EN_SIK_CEKIM_MS = 15_000L

    /**
     * En yakın otobüsün varış anında widget'ı yeniden çizdirir. Cihazı uyandırmaz (RTC):
     * ekran kapalıysa alarm cihaz uyanınca çalışır. Kesin alarm izni yoksa biraz gecikebilir.
     */
    fun sayacBitisiniPlanla(context: Context, durum: WidgetDurumu) {
        runCatching {
            val app = context.applicationContext
            val simdi = System.currentTimeMillis()
            val ilkHedef = widgetGorunurOtobusler(durum.otobusler, simdi)
                .minOfOrNull { it.hedefEpochMs } ?: return
            val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val niyet = PendingIntent.getBroadcast(
                app,
                0,
                Intent(app, DurakAlarmReceiver::class.java).setAction(ACTION_WIDGET_CIZ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            if (DurakAlarmYonetici.kesinAlarmIzinli(app)) {
                alarmManager.setExact(AlarmManager.RTC, ilkHedef, niyet)
            } else {
                alarmManager.set(AlarmManager.RTC, ilkHedef, niyet)
            }
        }
    }

    /** Sayaç bitti: geçen otobüsü düşür, veri yeterince eskiyse tazesini iste. */
    fun sayacDoldu(context: Context) {
        val app = context.applicationContext
        if (!widgetVarMi(app)) return
        DurakWidgetGuncelleyici.tumWidgetlariYenile(app)
        val yas = System.currentTimeMillis() - DurakWidgetDeposu.oku(app).guncellemeMs
        if (yas >= EN_SIK_CEKIM_MS) tekSeferlikIstek(app)
    }

    fun widgetVarMi(context: Context): Boolean {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app) ?: return false
        return mgr.getAppWidgetIds(
            ComponentName(app, DurakWidgetProvider::class.java),
        ).isNotEmpty()
    }

    private fun agKisitliPeriodik(): androidx.work.PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<DurakWidgetYenileWorker>(15, TimeUnit.MINUTES, 5, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()

    fun widgetEtkinlestir(context: Context) {
        val app = context.applicationContext
        if (!widgetVarMi(app)) return
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            PERIYODIK_AD,
            ExistingPeriodicWorkPolicy.KEEP,
            agKisitliPeriodik(),
        )
        tekSeferlikIstek(app, zorla = false)
    }

    fun planla(
        context: Context,
        favoriler: FavoriVerisi,
        tekSeferlik: Boolean,
        zorla: Boolean = false,
    ) {
        val app = context.applicationContext
        val widgetVar = widgetVarMi(app)
        val alarmVar = favoriler.stops.any { it.yaklasinBildirimDk != null }
        if (!widgetVar && !alarmVar) return
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            PERIYODIK_AD,
            ExistingPeriodicWorkPolicy.KEEP,
            agKisitliPeriodik(),
        )
        if (tekSeferlik) tekSeferlikIstek(app, zorla)
    }

    fun tekSeferlikIstek(context: Context, zorla: Boolean = false) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(KONTROL_PREFS, Context.MODE_PRIVATE)
        val simdi = System.currentTimeMillis()
        val son = prefs.getLong(ANAHTAR_SON_TEK_ISTEK, 0L)
        if (!zorla && son > 0L && simdi - son in 0 until TEK_ISTEK_ARALIGI_MS) return
        prefs.edit().putLong(ANAHTAR_SON_TEK_ISTEK, simdi).apply()
        val istek = OneTimeWorkRequestBuilder<DurakWidgetYenileWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(TEK_AD, ExistingWorkPolicy.REPLACE, istek)
    }

    /** Favoriler yazıldıktan sonra: widget başlığı hemen güncellenir, taze veri için worker tetiklenir. */
    fun favorilerDegisti(context: Context, favoriler: FavoriVerisi) {
        val app = context.applicationContext
        val widgetVar = widgetVarMi(app)
        val onceki = DurakWidgetDeposu.oku(app)
        val ilk = favoriler.stops.firstOrNull()
        val ilkDegisti = onceki.stopId != (ilk?.id ?: "") || onceki.favoriVar != (ilk != null)
        if (widgetVar) {
            val yeni = when {
                ilk == null -> WidgetDurumu(favoriVar = false)
                onceki.stopId != ilk.id || !onceki.favoriVar -> WidgetDurumu(
                    favoriVar = true,
                    stopId = ilk.id,
                    stopAdi = ilk.name,
                )
                else -> onceki.copy(stopAdi = ilk.name.ifBlank { onceki.stopAdi })
            }
            if (yeni != onceki) DurakWidgetDeposu.kaydet(app, yeni)
            // Epoch'tan base yeniden hesaplanır; başlık/rozetler anında görünür.
            DurakWidgetGuncelleyici.tumWidgetlariYenile(app)
        }
        val alarmVar = favoriler.stops.any { it.yaklasinBildirimDk != null }
        if (widgetVar || alarmVar) {
            planla(app, favoriler, tekSeferlik = true, zorla = ilkDegisti)
        }
    }

    fun widgetTazele(context: Context) {
        val app = context.applicationContext
        if (!widgetVarMi(app)) return
        DurakWidgetGuncelleyici.tumWidgetlariYenile(app)
        tekSeferlikIstek(app, zorla = true)
    }

    suspend fun widgetKaldirildiKontrol(context: Context) {
        val app = context.applicationContext
        if (widgetVarMi(app)) return
        val favoriler = FavoriDeposu(app).oku()
        val alarmVar = favoriler.stops.any { it.yaklasinBildirimDk != null }
        val wm = WorkManager.getInstance(app)
        wm.cancelUniqueWork(TEK_AD)
        if (!alarmVar) wm.cancelUniqueWork(PERIYODIK_AD)
    }
}

internal object DurakWidgetYenileYardimcisi {
    suspend fun calistir(context: Context) {
        val app = context.applicationContext
        val favoriler = FavoriDeposu(app).oku()
        val widgetVar = DurakWidgetYonetici.widgetVarMi(app)
        val ilk = favoriler.stops.firstOrNull()
        if (ilk == null) {
            if (widgetVar) {
                DurakWidgetDeposu.kaydet(app, WidgetDurumu(favoriVar = false))
                DurakWidgetGuncelleyici.tumWidgetlariYenile(app)
            }
            return
        }

        // Widget ilk favoriyi kullanır; alarm kaydı olan her favori durak arka planda kontrol edilir.
        // Widget yoksa ve alarmlı durak yoksa istek yapılmaz (API bütçesi).
        val alarmliStops = favoriler.stops.filter { it.yaklasinBildirimDk != null }
        if (!widgetVar && alarmliStops.isEmpty()) return
        val islenecek = buildList {
            if (widgetVar || ilk.yaklasinBildirimDk != null) add(ilk)
            alarmliStops.forEach { stop -> if (stop.id != ilk.id) add(stop) }
        }

        val api = DurakApi(app)
        for (durak in islenecek) {
            val sonuc = try {
                api.stopDetail(durak.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Hata: o durağın eski widget/alarm verisi korunur, sessizce devam edilir.
                continue
            }

            // İstek sürerken favoriler değiştiyse eski durağın verisini yazma.
            val guncel = FavoriDeposu(app).oku()
            val guncelDurak = guncel.stops.firstOrNull { it.id == durak.id } ?: continue

            if (durak.id == ilk.id) {
                val guncelIlk = guncel.stops.firstOrNull()
                if (widgetVar && guncelIlk?.id == ilk.id) {
                    val simdiMs = System.currentTimeMillis()
                    val buslar = sonuc.data
                        .filter { it.timeToStop >= 0 }
                        .sortedBy { it.timeToStop }
                        .take(3)
                    val durum = WidgetDurumu(
                        favoriVar = true,
                        stopId = ilk.id,
                        stopAdi = ilk.name.ifBlank { guncelIlk.name },
                        guncellemeMs = simdiMs,
                        otobusler = buslar.map { bus ->
                            val hedefMs = simdiMs + bus.timeToStop.coerceAtLeast(0).toLong() * 1000L
                            WidgetOtobus(
                                hatKodu = bus.busCode,
                                hatAdi = bus.busName.ifBlank { bus.plate },
                                hedefEpochMs = hedefMs,
                            )
                        },
                    )
                    DurakWidgetDeposu.kaydet(app, durum)
                    DurakWidgetGuncelleyici.tumWidgetlariYenile(app)
                }
            }

            val esikDk = guncelDurak.yaklasinBildirimDk
            if (esikDk == null) {
                DurakAlarmYonetici.iptal(app, guncelDurak.id)
            } else {
                val esikSn = esikDk * 60
                val kayit = DurakAlarmDeposu.oku(app, guncelDurak.id)?.takeIf { it.esikDk == esikDk }
                val sonBildirilen = kayit?.let {
                    if (it.tetiklendiMs != null) it.hedefEpochMs else it.sonBildirilenHedefMs
                }
                val yaklasan = alarmAdayi(sonuc.data, esikSn, System.currentTimeMillis(), sonBildirilen)
                if (yaklasan != null) {
                    DurakAlarmYonetici.alarmKur(
                        context = app,
                        stopId = guncelDurak.id,
                        stopAdi = guncelDurak.name.ifBlank { durak.name },
                        esikDk = esikDk,
                        hatKodu = yaklasan.busCode,
                        timeToStopSn = yaklasan.timeToStop,
                    )
                } else {
                    // Az önce tetiklenen otobüs için kayıt kısa süre korunur; aynı otobüs için
                    // tahmindeki dalgalanma yeni/çift alarm kurmasın.
                    val mevcut = DurakAlarmDeposu.oku(app, guncelDurak.id)
                    val tetikYakin = mevcut?.tetiklendiMs?.let {
                        System.currentTimeMillis() - it in 0..600_000L
                    } == true
                    if (!tetikYakin) DurakAlarmYonetici.iptal(app, guncelDurak.id)
                }
            }
        }
    }

}

class DurakWidgetYenileWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            DurakWidgetYenileYardimcisi.calistir(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Sessiz: eski widget verisi korunur; sonraki periyotta yeniden denenir.
            // Result.retry/failure yerine success: kalıcı bozuk veride sonsuz backoff üretmez,
            // periyodik iş (15 dk) zaten bir sonraki denemeyi garanti eder.
            Result.success()
        }
    }
}

class DurakWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // Widget eklendiğinde/launcher güncellediğinde favorileri diskten okuyup başlığı ve
        // hat kodu durumunu hemen yansıt; çevrimdışıysa bile doğru durak adı görünür.
        val app = context.applicationContext
        val bekleyen = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val favoriler = FavoriDeposu(app).oku()
                DurakWidgetYonetici.favorilerDegisti(app, favoriler)
                if (!DurakWidgetYonetici.widgetVarMi(app)) {
                    DurakWidgetGuncelleyici.widgetlariYenile(app, appWidgetIds)
                }
            } catch (_: Throwable) {
                runCatching { DurakWidgetGuncelleyici.widgetlariYenile(app, appWidgetIds) }
            } finally {
                bekleyen.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        try {
            DurakWidgetYonetici.widgetEtkinlestir(context)
        } catch (_: Throwable) {
            // Widget eklenirken hata uygulamayı çökertmez.
        }
    }

    override fun onDisabled(context: Context) {
        val bekleyen = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DurakWidgetYonetici.widgetKaldirildiKontrol(app)
            } catch (_: Throwable) {
                // sessiz
            } finally {
                bekleyen.finish()
            }
        }
    }
}
