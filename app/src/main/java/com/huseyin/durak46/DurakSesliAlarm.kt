package com.huseyin.durak46

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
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

/** Sesli alarm cümlesi tek sefer okunur (döngü/tekrar yok). */
internal const val SESLI_ALARM_TEKRAR_SAYISI = 1

// goAsync bütçesi ~10 sn: init 4 sn + tek konuşma 4 sn = en fazla 8 sn.
// TTS hiç kullanılamazsa init 4 sn + kısa bildirim sesi 2,5 sn = en fazla 6,5 sn.
internal const val TTS_BASLATMA_ZAMAN_ASIMI_MS = 4_000L
internal const val TTS_KONUSMA_ZAMAN_ASIMI_MS = 4_000L
internal const val SES_FALLBACK_SURESI_MS = 2_500L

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

/** TTS dil/ses seçim sonucu (saf veri; JVM testlerinde doğrudan test edilir). */
internal sealed interface TtsDilSecimi {
    /** setLanguage ile kullanılacak locale. */
    data class Dil(val locale: Locale) : TtsDilSecimi

    /** setVoice ile kullanılacak sesin dil kodu (motor.voices içindeki ilk uygun ses). */
    data class Ses(val dilKodu: String) : TtsDilSecimi

    /** Ne dil ne ses bulunabildi: kısa, tek seferlik bildirim sesi fallback'i. */
    data object Yok : TtsDilSecimi
}

private fun dilKodu(dil: String): String =
    dil.trim().substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)

/** Dil fallback zinciri: istenen -> cihaz varsayılanı -> Locale.US (tekrarsız). */
internal fun ttsAdayDilleri(istenen: Locale, varsayilan: Locale): List<Locale> =
    listOf(istenen, varsayilan, Locale.US)
        .filter { it.language.isNotBlank() }
        .distinctBy { dilKodu(it.language) }

/**
 * Saf dil/ses seçimi:
 * 1. İstenen dil destekliyse onu seç.
 * 2. Değilse cihaz varsayılan dili destekliyse onu seç.
 * 3. Değilse Locale.US destekliyse onu seç.
 * 4. Hiçbiri destekli değilse motor.voices içinden istenen dilde olan (yoksa ilk) sesi seç.
 * 5. Ses de yoksa [TtsDilSecimi.Yok].
 */
internal fun ttsDilSecimi(
    istenen: Locale,
    varsayilan: Locale,
    destekliDiller: Collection<String>,
    kullanilabilirSesler: Collection<String> = emptyList(),
): TtsDilSecimi {
    val destekli = destekliDiller.map(::dilKodu).filter { it.isNotEmpty() }.toSet()
    val adaylar = ttsAdayDilleri(istenen, varsayilan)
    adaylar.firstOrNull { dilKodu(it.language) in destekli }?.let { return TtsDilSecimi.Dil(it) }

    val sesler = kullanilabilirSesler.map(::dilKodu).filter { it.isNotEmpty() }
    val adayKodlari = adaylar.map { dilKodu(it.language) }
    val uygunSes = adayKodlari.firstNotNullOfOrNull { kod -> sesler.firstOrNull { it == kod } }
        ?: sesler.firstOrNull()
    return if (uygunSes != null) TtsDilSecimi.Ses(uygunSes) else TtsDilSecimi.Yok
}

/**
 * Alarm anında TTS ile cümleyi bir kez okur. Alarm ringtone döngüsü yoktur.
 * TTS kullanılamazsa (motor yok, init timeout, dil/ses yok, speak hatası) kısa ve tek
 * seferlik bir TYPE_NOTIFICATION sesi çalar. Receiver içinde goAsync ile çağrılır;
 * TTS geçici başlatılır, iş bitince kapatılır ve [baslat] geri çağrısı her yolda çalışır.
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
                val motor = withTimeoutOrNull(TTS_BASLATMA_ZAMAN_ASIMI_MS) { ttsHazirla(app) }
                var ttsKonustu = false
                if (motor != null) {
                    yerelTts = motor
                    synchronized(kilit) {
                        if (aktif) tts = motor
                    }
                    if (aktif) {
                        ttsKonustu = ttsHazirlaVeKonus(motor, cumle, dil)
                    }
                }
                if (!ttsKonustu && aktif) {
                    // TTS hiç kullanılamadı: kısa, tek seferlik bildirim sesi (döngü yok).
                    yerelRingtone = bildirimSesiCal(app)
                    if (yerelRingtone != null) {
                        synchronized(kilit) { if (aktif) ringtone = yerelRingtone }
                        try {
                            delay(SES_FALLBACK_SURESI_MS)
                        } catch (_: CancellationException) {
                            // durdur() çağırdı; ringtone aşağıdaki temizlikte durdurulur.
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Sesli alarm hatası bildirimi/alıcıyı çökertmez.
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

    /** Kısa, tek seferlik bildirim sesi; loop yok, USAGE_ALARM kullanılmaz. */
    private fun bildirimSesiCal(app: Context): Ringtone? = runCatching {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return null
        val ses = RingtoneManager.getRingtone(app, uri) ?: return null
        ses.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        ses.play()
        ses
    }.getOrNull()

    private suspend fun ttsHazirlaVeKonus(motor: TextToSpeech, cumle: String, dil: Dil): Boolean {
        // Zil/sessiz moduna saygılı bildirim kanalı + konuşma içeriği.
        runCatching {
            motor.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
        }
        val istenenDil = if (dil == Dil.EN) Locale.US else Locale.forLanguageTag("tr-TR")
        val dilHazir = runCatching { ttsDiliniUygula(motor, istenenDil) }.getOrDefault(false)
        if (!dilHazir) return false

        val bitti = CompletableDeferred<Unit>()
        bekleyenKonusma = bitti
        motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                bitti.complete(Unit)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                bitti.complete(Unit)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                bitti.complete(Unit)
            }
        })
        val kod = runCatching {
            motor.speak(cumle, TextToSpeech.QUEUE_FLUSH, null, "durak46_sesli_alarm")
        }.getOrDefault(TextToSpeech.ERROR)
        if (kod != TextToSpeech.SUCCESS) {
            bekleyenKonusma = null
            return false
        }
        // Tek konuşma: tekrar/2 sn bekleme döngüsü yok; bitince veya zaman aşımında dön.
        withTimeoutOrNull(TTS_KONUSMA_ZAMAN_ASIMI_MS) { bitti.await() }
        bekleyenKonusma = null
        return true
    }

    private fun ttsDiliniUygula(motor: TextToSpeech, istenenDil: Locale): Boolean {
        val destekliDiller = runCatching { motor.availableLanguages }
            .getOrNull()?.mapNotNull { it?.language }.orEmpty()
        val sesDilleri = runCatching { motor.voices }
            .getOrNull()?.mapNotNull { it?.locale?.language }.orEmpty()
        return when (val secim = ttsDilSecimi(istenenDil, Locale.getDefault(), destekliDiller, sesDilleri)) {
            is TtsDilSecimi.Dil -> {
                val sonuc = runCatching { motor.setLanguage(secim.locale) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (ttsDilBasarili(sonuc)) true else sesSec(motor, istenenDil)
            }

            is TtsDilSecimi.Ses -> sesSec(motor, istenenDil)
            TtsDilSecimi.Yok -> false
        }
    }

    private fun ttsDilBasarili(sonuc: Int): Boolean =
        sonuc == TextToSpeech.LANG_AVAILABLE ||
            sonuc == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            sonuc == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE

    /** motor.voices içinden istenen dilde (varsa) yoksa ilk kullanılabilir sesi setVoice ile dener. */
    private fun sesSec(motor: TextToSpeech, istenenDil: Locale): Boolean {
        val sesler = runCatching { motor.voices }.getOrNull()?.filterNotNull().orEmpty()
        if (sesler.isEmpty()) return false
        val istekliDiller = ttsAdayDilleri(istenenDil, Locale.getDefault())
            .map { dilKodu(it.language) }
            .toSet()
        val sirali = sesler.sortedBy { ses ->
            if (dilKodu(ses.locale?.language.orEmpty()) in istekliDiller) 0 else 1
        }
        for (ses: Voice in sirali) {
            val sonuc = runCatching { motor.setVoice(ses) }.getOrDefault(TextToSpeech.ERROR)
            if (sonuc == TextToSpeech.SUCCESS) return true
        }
        return false
    }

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
            devam.invokeOnCancellation {
                runCatching { motor?.shutdown() }
            }
        }
}
