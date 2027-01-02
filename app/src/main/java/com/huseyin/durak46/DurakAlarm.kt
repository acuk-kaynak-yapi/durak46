package com.huseyin.durak46

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

/**
 * Favori durak alarmı için hedef (varış) zamanı epoch olarak saklanır; sayaç sayısı değil.
 * Kayıt, aynı yaklaşan otobüs için tekrar tekrar alarm kurulmasını/bildirim atılmasını önler.
 */
@Serializable
internal data class DurakAlarmKaydi(
    val stopId: String = "",
    val stopAdi: String = "",
    val esikDk: Int = 0,
    val hatKodu: String = "",
    val hedefEpochMs: Long = 0L,
    val tetikEpochMs: Long = 0L,
    val kesin: Boolean = false,
    val kurulumMs: Long = 0L,
    val tetiklendiMs: Long? = null,
    /** Bu durakta en son bildirimi gönderilen otobüsün varış hedefi. */
    val sonBildirilenHedefMs: Long? = null,
)

internal object DurakAlarmDeposu {
    private const val PREFS = "durak46_alarm_kayitlari"
    private const val ONEK = "k_"
    private val kilit = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun oku(context: Context, stopId: String): DurakAlarmKaydi? = synchronized(kilit) {
        val ham = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(ONEK + stopId, null)
        }.getOrNull()
        if (ham.isNullOrBlank()) {
            null
        } else {
            runCatching { json.decodeFromString<DurakAlarmKaydi>(ham) }.getOrNull()
        }
    }

    fun kaydet(context: Context, kayit: DurakAlarmKaydi) = synchronized(kilit) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(ONEK + kayit.stopId, json.encodeToString(kayit))
                .apply()
        }
    }

    fun sil(context: Context, stopId: String) = synchronized(kilit) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(ONEK + stopId)
                .apply()
        }
    }

    fun temizle(context: Context) = synchronized(kilit) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }
}

/**
 * Tek seferlik (one-shot) AlarmManager alarmı. Kesin alarm izni varsa setExactAndAllowWhileIdle,
 * yoksa sessizce setAndAllowWhileIdle (inexact) fallback kullanılır; UI izni açıklayıp Ayarlar'a
 * yönlendirir. Tetiklendiğinde DurakAlarmReceiver bildirimi postalar ve widget'ı tazeler.
 */
internal object DurakAlarmYonetici {
    internal const val EXTRA_STOP_ID = "stop_id"
    internal const val EXTRA_STOP_ADI = "stop_adi"
    internal const val EXTRA_ESIK_DK = "esik_dk"
    internal const val EXTRA_HAT_KODU = "hat_kodu"
    internal const val EXTRA_HEDEF_EPOCH_MS = "hedef_epoch_ms"

    private const val AYNI_HEDEF_TOLERANS_MS = 30_000L

    fun kesinAlarmIzinli(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            true
        } else {
            (context.applicationContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
                ?.canScheduleExactAlarms() ?: false
        }

    /** ACTION_REQUEST_SCHEDULE_EXACT_ALARM; cihazda açılmazsa uygulama ayarlarına düşer. */
    fun kesinAlarmAyariniAc(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val app = context.applicationContext
        val paketUri = Uri.parse("package:${app.packageName}")
        val niyet = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, paketUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(niyet) }.onFailure {
            runCatching {
                app.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, paketUri)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    /**
     * Eşik içindeki otobüs için tek seferlik alarm kurar:
     * trigger = varışEpoch - eşik (geçmişte kaldıysa hemen tetiklenir).
     * Aynı durak + aynı varış hedefi için zaten kurulmuş/bildirilmişse yeniden kurmaz (true döner).
     */
    fun alarmKur(
        context: Context,
        stopId: String,
        stopAdi: String,
        esikDk: Int,
        hatKodu: String?,
        timeToStopSn: Int,
    ): Boolean {
        val id = stopId.trim()
        if (id.isEmpty()) return false
        return runCatching {
            val app = context.applicationContext
            val simdiMs = System.currentTimeMillis()
            val hedefEpochMs = simdiMs + timeToStopSn.coerceAtLeast(0).toLong() * 1000L
            val mevcut = DurakAlarmDeposu.oku(app, id)
            if (mevcut != null && mevcut.esikDk == esikDk) {
                if (abs(mevcut.hedefEpochMs - hedefEpochMs) <= AYNI_HEDEF_TOLERANS_MS) {
                    // Aynı yaklaşan otobüs: alarm kuruldu ya da bildirim zaten gönderildi.
                    return true
                }
                // Bildirimi tetiklenmiş otobüs için tahmindeki küçük sapmalar yeni alarm kurmasın.
                if (mevcut.tetiklendiMs != null &&
                    abs(mevcut.hedefEpochMs - hedefEpochMs) <= 120_000L
                ) {
                    return true
                }
            }
            val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
            val niyet = Intent(app, DurakAlarmReceiver::class.java).apply {
                putExtra(EXTRA_STOP_ID, id)
                putExtra(EXTRA_STOP_ADI, stopAdi)
                putExtra(EXTRA_ESIK_DK, esikDk)
                putExtra(EXTRA_HAT_KODU, hatKodu.orEmpty())
                putExtra(EXTRA_HEDEF_EPOCH_MS, hedefEpochMs)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                app,
                id.hashCode(),
                niyet,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val esikMs = esikDk.coerceAtLeast(1).toLong() * 60_000L
            val tetikMs = maxOf(simdiMs + 200L, hedefEpochMs - esikMs)
            val kesin = kesinAlarmIzinli(app)
            val kuruldu = if (kesin) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, tetikMs, pendingIntent)
                    true
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, tetikMs, pendingIntent)
                    false
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, tetikMs, pendingIntent)
                false
            }
            DurakAlarmDeposu.kaydet(
                app,
                DurakAlarmKaydi(
                    stopId = id,
                    stopAdi = stopAdi,
                    esikDk = esikDk,
                    hatKodu = hatKodu.orEmpty(),
                    hedefEpochMs = hedefEpochMs,
                    tetikEpochMs = tetikMs,
                    kesin = kuruldu,
                    kurulumMs = simdiMs,
                    sonBildirilenHedefMs = mevcut
                        ?.takeIf { it.esikDk == esikDk }
                        ?.let { if (it.tetiklendiMs != null) it.hedefEpochMs else it.sonBildirilenHedefMs },
                ),
            )
            true
        }.getOrDefault(false)
    }

    /** Alarmı ve kaydı kaldırır (alarm çipi kapatılınca / favoriden çıkarılınca). */
    fun iptal(context: Context, stopId: String) {
        val id = stopId.trim()
        if (id.isEmpty()) return
        runCatching {
            val app = context.applicationContext
            val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val niyet = Intent(app, DurakAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                app,
                id.hashCode(),
                niyet,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager?.cancel(pendingIntent)
                pendingIntent.cancel()
            }
            DurakAlarmDeposu.sil(app, id)
        }
    }

    fun tetiklendiIsaretle(context: Context, stopId: String) {
        val mevcut = DurakAlarmDeposu.oku(context, stopId) ?: return
        DurakAlarmDeposu.kaydet(context, mevcut.copy(tetiklendiMs = System.currentTimeMillis()))
    }
}

/** Arka plan kontrol aralığı (15 dk) + esneklik payı: bu kadar ilerideki otobüs için de alarm kurulur. */
internal const val ALARM_ONDEN_KURMA_SN = 20 * 60

/**
 * Alarm kurulacak otobüsü seçer: eşik + [ALARM_ONDEN_KURMA_SN] içindeki en yakın otobüs.
 * Bildirimi zaten gönderilen otobüs (ve ondan önce gelenler) atlanır, sıradakine geçilir.
 */
internal fun alarmAdayi(
    buslar: List<ApproachingBus>,
    esikSn: Int,
    simdiMs: Long,
    sonBildirilenHedefMs: Long?,
): ApproachingBus? = buslar
    .filter { it.timeToStop >= 0 && it.timeToStop <= esikSn + ALARM_ONDEN_KURMA_SN }
    .filter {
        sonBildirilenHedefMs == null ||
            simdiMs + it.timeToStop * 1000L > sonBildirilenHedefMs + 120_000L
    }
    .minByOrNull { it.timeToStop }

/** Tek seferlik alarmın alıcısı: bildirimi postalar, sesli alarmı başlatır ve widget'ı tazeler. */
class DurakAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SES_DURDUR) {
            DurakSesliAlarm.durdur()
            return
        }
        if (intent.action == DurakWidgetYonetici.ACTION_WIDGET_CIZ) {
            runCatching { DurakWidgetYonetici.sayacDoldu(context) }
            return
        }
        val bekleyen = goAsync()
        var sesliyeDevredildi = false
        try {
            val stopId = intent.getStringExtra(DurakAlarmYonetici.EXTRA_STOP_ID)?.trim().orEmpty()
            if (stopId.isEmpty()) return
            val stopAdi = intent.getStringExtra(DurakAlarmYonetici.EXTRA_STOP_ADI).orEmpty()
            val esikDk = intent.getIntExtra(DurakAlarmYonetici.EXTRA_ESIK_DK, 0).takeIf { it > 0 } ?: 1
            val hatKodu = intent.getStringExtra(DurakAlarmYonetici.EXTRA_HAT_KODU)
            val hedefMs = intent.getLongExtra(DurakAlarmYonetici.EXTRA_HEDEF_EPOCH_MS, 0L)
            val simdiMs = System.currentTimeMillis()
            val kalanSn = if (hedefMs > 0L) {
                val sn = ((hedefMs - simdiMs) / 1000L).coerceAtLeast(0L)
                if (sn > Int.MAX_VALUE) Int.MAX_VALUE else sn.toInt()
            } else {
                esikDk * 60
            }
            DurakAlarmYonetici.tetiklendiIsaretle(context, stopId)
            DurakBildirim.yakinlikBildirimiGonder(
                context = context,
                stopId = stopId,
                stopAdi = stopAdi,
                dakika = esikDk,
                hatKodu = hatKodu,
                kalanSn = kalanSn,
            )
            // Sıradaki otobüsün alarmı bir sonraki periyodu beklemeden kurulsun.
            if (DurakWidgetYonetici.widgetVarMi(context)) {
                DurakWidgetYonetici.widgetTazele(context)
            } else {
                DurakWidgetYonetici.tekSeferlikIstek(context, zorla = true)
            }
            if (AyarlarDeposu.sesliAlarm(context)) {
                val dil = AyarlarDeposu.dil(context)
                val kalanDk = ((kalanSn + 59) / 60).coerceAtLeast(1)
                val durakAdi = stopAdi.ifBlank {
                    DurakDilYardimcisi.metin(context, R.string.isimsiz_durak)
                }
                val sablon = SesliAlarmSablonu(
                    hatli = DurakDilYardimcisi.metin(context, R.string.sesli_alarm_cumle_hatli),
                    hatsiz = DurakDilYardimcisi.metin(context, R.string.sesli_alarm_cumle_hatsiz),
                )
                val cumle = sesliAlarmCumlesi(hatKodu, durakAdi, kalanDk, dil, sablon)
                DurakSesliAlarm.baslat(context, cumle, dil) {
                    runCatching { bekleyen.finish() }
                }
                sesliyeDevredildi = true
            }
        } catch (_: Throwable) {
            // Alarm/bildirim hatası alıcıyı ve uygulamayı çökertmez.
        } finally {
            if (!sesliyeDevredildi) runCatching { bekleyen.finish() }
        }
    }

    companion object {
        internal const val ACTION_SES_DURDUR = "com.huseyin.durak46.action.SESLI_ALARM_DURDUR"
    }
}

/** Açılışta alarm kayıtlarını temizler ve alarmlı favori veya widget varsa worker'ı yeniden planlar. */
class DurakBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val bekleyen = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DurakAlarmDeposu.temizle(app)
                // Haftalık hava + çevrimdışı model meta işini de yeniden planla.
                runCatching { DurakHavaYonetici.periyodikPlanla(app) }
                val favoriler = FavoriDeposu(app).oku()
                val alarmVar = favoriler.stops.any { it.yaklasinBildirimDk != null }
                if (alarmVar || DurakWidgetYonetici.widgetVarMi(app)) {
                    DurakWidgetYonetici.planla(app, favoriler, tekSeferlik = true, zorla = true)
                }
            } catch (_: Throwable) {
                // Açılış alıcısı sessiz kalır; sonraki uygulama açılışı yeniden planlar.
            } finally {
                bekleyen.finish()
            }
        }
    }
}
