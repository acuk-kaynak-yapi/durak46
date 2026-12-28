package com.huseyin.durak46

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    // Uygulama başına tek DurakApi/OkHttp örneği (bağlantı havuzu + 5 MB disk cache paylaşılır).
    private val api: DurakApi by lazy { DurakApi(applicationContext) }

    // Uygulama içi dil seçimi: yalnız bu Activity bağlamına uygulanır (global updateConfiguration yok).
    override fun attachBaseContext(newBase: Context) {
        val dil = AyarlarDeposu.dil(newBase)
        super.attachBaseContext(DurakDilYardimcisi.yerellestirilmisContext(newBase, dil))
    }

    override fun onResume() {
        super.onResume()
        // Bildirime dokunup uygulamaya dönünce sesli alarmı/TTS'i durdur.
        DurakSesliAlarm.durdur()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DurakSesliAlarm.durdur()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Haftalık hava + çevrimdışı model meta işi (ayarlara göre KEEP/cancel).
        runCatching { DurakHavaYonetici.periyodikPlanla(applicationContext) }
        setContent {
            var tema by remember { mutableStateOf(AyarlarDeposu.tema(applicationContext)) }
            var dil by remember { mutableStateOf(AyarlarDeposu.dil(applicationContext)) }
            MaterialTheme(colorScheme = tema.palet.renkSemasi) {
                DurakTemaSaglayici(tema = tema, dil = dil) {
                    Durak46Uygulama(
                        api = api,
                        tema = tema,
                        dil = dil,
                        onTemaSec = { yeni ->
                            if (yeni != tema) {
                                tema = yeni
                                AyarlarDeposu.temaKaydet(applicationContext, yeni)
                                runCatching {
                                    DurakWidgetGuncelleyici.tumWidgetlariYenile(applicationContext)
                                }
                            }
                        },
                        onDilSec = { yeni ->
                            if (yeni != dil) {
                                dil = yeni
                                AyarlarDeposu.dilKaydet(applicationContext, yeni)
                                recreate()
                            }
                        },
                    )
                }
            }
        }
    }
}
