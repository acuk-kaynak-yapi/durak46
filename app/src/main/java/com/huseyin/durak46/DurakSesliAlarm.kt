package com.huseyin.durak46

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** Sesli alarm cümlesi kaç kez tekrarlanır (2 sn arayla). */
internal const val SESLI_ALARM_TEKRAR_SAYISI = 3
internal const val SESLI_ALARM_TEKRAR_ARALIGI_MS = 2_000L
private const val TTS_BASLATMA_ZAMAN_ASIMI_MS = 4_000L
private const val TTS_KONUSMA_ZAMAN_ASIMI_MS = 8_000L
private const val SES_FALLBACK_BEKLEME_MS = 3_000L

/** TTS cümle şablonları (string kaynaklarındaki sesli_alarm_cumle_* ile aynı). */
data class SesliAlarmSablonu(
    val hatli: String,
    val hatsiz: String,
)

internal fun sesliAlarmSablonu(dil: Dil): SesliAlarmSablonu = when (dil) {
    Dil.TR -> SesliAlarmSablonu(
        hatli = "%1\$s hattı %2\$s durağına yaklaşıyor, %3\$d dakika kaldı.",
        hatsiz = "%1\$s durağına yaklaşıyor, %2\$d dakika kaldı.",
    )

    Dil.EN -> SesliAlarmSablonu(
        hatli = "Line %1\$s is approaching %2\$s stop, %3\$d min left.",
        hatsiz = "Approaching %1\$s stop, %2\$d min left.",
    )
}

/**
 * Sesli alarm cümlesini kurar: hat kodu (varsa) + durak adı + kalan dakika + dil.
 * Saf fonksiyon: Android/Context bağımlılığı yok; TTS ve testler aynı metni kullanır.
 */
internal fun sesliAlarmCumlesi(
    hatKodu: String?,
    durakAdi: String,
    dakika: Int,
    dil: Dil,
    sablon: SesliAlarmSablonu = sesliAlarmSablonu(dil),
): String {
    val durak = durakAdi.trim()
    val dk = dakika.coerceAtLeast(1)
    val hat = hatKodu?.trim().orEmpty()
    return if (hat.isNotEmpty()) {
        String.format(dil.locale(), sablon.hatli, hat, durak, dk)
    } else {
        String.format(dil.locale(), sablon.hatsiz, durak, dk)
    }
}

/**
 * Alarm anında TTS ile cümleyi okur ve aynı anda alarm/bildirim sesini çalar.
 * Receiver içinde goAsync ile çağrılır; TTS geçici başlatılır, iş bitince kapatılır.
 * Bildirime dokunulunca/iptal edilince MainActivity/deleteIntent [durdur] çağırır.
 */
internal object DurakSesliAlarm {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val kilit = Any()
    private var aktifIs: Job? = null
    private var tts: TextToSpeech? = null
    private var ringtone: Ringtone? = null
    private var bekleyenKonusma: CompletableDeferred<Unit>? = null

    @Volatile
    private var aktif = false

    fun baslat(
        context: Context,
        cumle: String,
        dil: Dil,
        onBitis: (() -> Unit)? = null,
    ) {
        durdur()
        val app = context.applicationContext
        synchronized(kilit) { aktif = true }
        val job = kapsam.launch {
            var yerelTts: TextToSpeech? = null
            var yerelRingtone: Ringtone? = null
            try {
                yerelRingtone = ringtoneCal(app)
                synchronized(kilit) { ringtone = yerelRingtone }

                val motor = withTimeoutOrNull(TTS_BASLATMA_ZAMAN_ASIMI_MS) { ttsHazirla(app) }
                if (motor == null) {
                    // TTS yok/başarısız: mevcut bildirim sesi + ringtone fallback çalsın.
                    delay(SES_FALLBACK_BEKLEME_MS)
                    return@launch
                }
                yerelTts = motor
                val dilKodu = if (dil == Dil.EN) Locale.US else Locale.forLanguageTag("tr-TR")
                val dilSonuc = runCatching { motor.setLanguage(dilKodu) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (dilSonuc == TextToSpeech.LANG_MISSING_DATA ||
                    dilSonuc == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    runCatching { motor.shutdown() }
                    yerelTts = null
                    delay(SES_FALLBACK_BEKLEME_MS)
                    return@launch
                }
                synchronized(kilit) {
                    if (!aktif) return@launch
                    tts = motor
                }
                motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        bekleyenKonusma?.let { if (it.isActive) it.complete(Unit) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        bekleyenKonusma?.let { if (it.isActive) it.complete(Unit) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        bekleyenKonusma?.let { if (it.isActive) it.complete(Unit) }
                    }
                })

                for (i in 0 until SESLI_ALARM_TEKRAR_SAYISI) {
                    if (!aktif) break
                    val bitti = CompletableDeferred<Unit>()
                    bekleyenKonusma = bitti
                    val kod = motor.speak(
                        cumle,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "durak46_sesli_$i",
                    )
                    if (kod != TextToSpeech.SUCCESS) break
                    withTimeoutOrNull(TTS_KONUSMA_ZAMAN_ASIMI_MS) { bitti.await() }
                    bekleyenKonusma = null
                    if (i < SESLI_ALARM_TEKRAR_SAYISI - 1) {
                        delay(SESLI_ALARM_TEKRAR_ARALIGI_MS)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Sesli alarm hatası bildirimi/alıcıyı çökertmez; bildirim sesi zaten çalınır.
            } finally {
                bekleyenKonusma = null
                runCatching { yerelTts?.stop() }
                runCatching { yerelTts?.shutdown() }
                runCatching { yerelRingtone?.stop() }
                synchronized(kilit) {
                    if (tts === yerelTts) tts = null
                    if (ringtone === yerelRingtone) ringtone = null
                    if (aktifIs === coroutineContext[Job]) aktifIs = null
                }
                runCatching { onBitis?.invoke() }
            }
        }
        synchronized(kilit) { aktifIs = job }
    }

    fun durdur() {
        synchronized(kilit) {
            aktif = false
            aktifIs?.cancel()
            aktifIs = null
            bekleyenKonusma?.cancel()
            bekleyenKonusma = null
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
            runCatching { ringtone?.stop() }
            ringtone = null
        }
    }

    private fun ringtoneCal(app: Context): Ringtone? = runCatching {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return null
        val ses = RingtoneManager.getRingtone(app, uri) ?: return null
        ses.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ses.isLooping = true
        }
        ses.play()
        ses
    }.getOrNull()

    private suspend fun ttsHazirla(app: Context): TextToSpeech? =
        suspendCancellableCoroutine { devam ->
            var motor: TextToSpeech? = null
            motor = TextToSpeech(app) { durum ->
                val m = motor
                if (durum == TextToSpeech.SUCCESS && m != null && devam.isActive) {
                    devam.resume(m)
                } else {
                    runCatching { m?.shutdown() }
                    if (devam.isActive) devam.resume(null)
                }
            }
        }
}
