package com.huseyin.durak46

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * "Yaklaşınca bildir" (yalnız ön plan): favori durak detayı açıkken 15 sn'lik canlı polling'de
 * timeToStop eşiğin altına inince TEK sefer yerel bildirim gösterir. Arka plan alarmı/WorkManager yoktur;
 * uygulama kapalıyken veya arka plandayken çalmaz.
 */
object DurakBildirim {
    private const val KANAL_ID = "yaklasin_bildirim"

    fun bildirimIzniVar(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

    /** Android 13+ için runtime izin istenmeli mi? */
    fun izinIstenmeli(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !bildirimIzniVar(context)

    /**
     * Bildirimi gönderir; izin yoksa/kanal açılamazsa sessizce false döner (çökme yok).
     */
    fun yakinlikBildirimiGonder(
        context: Context,
        stopId: String,
        stopAdi: String,
        dakika: Int,
        hatKodu: String?,
        kalanSn: Int,
    ): Boolean {
        if (!bildirimIzniVar(context)) return false
        return runCatching {
            val yonetici = context.getSystemService(NotificationManager::class.java) ?: return false
            val kanal = NotificationChannel(
                KANAL_ID,
                DurakDilYardimcisi.metin(context, R.string.bildirim_kanal_adi),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = DurakDilYardimcisi.metin(context, R.string.bildirim_kanal_aciklama)
            }
            yonetici.createNotificationChannel(kanal)

            val niyet = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val kalanDk = ((kalanSn + 59) / 60).coerceAtLeast(1)
            val durakAdi = stopAdi.ifBlank { DurakDilYardimcisi.metin(context, R.string.isimsiz_durak) }
            val metin = if (!hatKodu.isNullOrBlank()) {
                DurakDilYardimcisi.metin(
                    context,
                    R.string.bildirim_metin_hatli,
                    durakAdi,
                    hatKodu,
                    kalanDk,
                    dakika,
                )
            } else {
                DurakDilYardimcisi.metin(context, R.string.bildirim_metin, durakAdi, kalanDk, dakika)
            }
            val sesDurdurNiyeti = PendingIntent.getBroadcast(
                context,
                stopId.hashCode() + 7919,
                Intent(context, DurakAlarmReceiver::class.java).apply {
                    action = DurakAlarmReceiver.ACTION_SES_DURDUR
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val bildirim = NotificationCompat.Builder(context, KANAL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle(DurakDilYardimcisi.metin(context, R.string.bildirim_baslik))
                .setContentText(metin)
                .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(niyet)
                .setDeleteIntent(sesDurdurNiyeti)
                .build()
            NotificationManagerCompat.from(context).notify(stopId.hashCode(), bildirim)
            true
        }.getOrDefault(false)
    }
}
