package com.huseyin.durak46

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal const val POLL_ARALIGI_MS = 15_000L
private const val EN_KISA_BEKLEME_MS = 15L
private const val EN_UZUN_BEKLEME_MS = 60L
private const val ARAMA_GECIKME_MS = 300L

private val C_FALLBACK_REGEX = Regex("^[Cc]/?(\\d+)$")

private enum class KokSekme { ANASAYFA, HARITA }

private enum class GunTipi(@StringRes val etiketRes: Int) {
    HAFTA_ICI(R.string.gun_hafta_ici),
    CUMARTESI(R.string.gun_cumartesi),
    PAZAR(R.string.gun_pazar),
}

private sealed interface Ekran {
    data object Liste : Ekran
    data object Arama : Ekran
    data object Duyurular : Ekran
    data object Yolculuk : Ekran
    data object Ayarlar : Ekran
    data class Detay(val stop: NearbyStop) : Ekran
    data class HatDetay(
        val lineId: Int,
        val code: String,
        val name: String,
        val direction: Int,
        val directionName: String,
        val otherDirectionId: Int? = null,
        val otherDirection: Int? = null,
        val otherName: String? = null,
        val otherDirectionName: String? = null,
    ) : Ekran
}

private sealed interface ListeDurumu {
    data object Yukleniyor : ListeDurumu
    data class Basarili(
        val duraklar: List<NearbyStop>,
        val sonGuncellemeMs: Long? = null,
        val bayatEtiket: String? = null,
    ) : ListeDurumu
    data class Hata(val mesaj: String) : ListeDurumu
}

private sealed interface DuyurularDurumu {
    data object Yukleniyor : DuyurularDurumu
    data class Basarili(val duyurular: List<Duyuru>) : DuyurularDurumu
    data class Hata(val mesaj: String) : DuyurularDurumu
}

private data class DirektHatOnerisi(
    val kod: String,
    val hat: LineSummary? = null,
    val durakSayisi: Int? = null,
)

private data class YedekSonuc(
    val direkt: List<DirektHatOnerisi>,
    val yerel: YolAlternatifi?,
)

private fun kodlardanDirektAdaylar(kodlar: List<String>): List<DirektHatOnerisi> =
    kodlar.take(3).map { DirektHatOnerisi(kod = it) }

/**
 * K6: ortak hat kodlarını search ile LineSummary'ye (ve mümkünse lineStops ile durak sayısına)
 * çözer. Ağ yoksa/gecikirse elde edilen kısmi sonuç döner; kartlar yine de gösterilebilir.
 */
private suspend fun direktHatAdaylariniBul(
    api: DurakApi,
    basKodlari: List<String>,
    hedefKodlari: List<String>,
    basDurakId: Int,
    hedefDurakId: Int,
): List<DirektHatOnerisi> {
    val kodlar = ortakHatKodlari(basKodlari, hedefKodlari).take(3)
    if (kodlar.isEmpty()) return emptyList()
    val sonuc = kodlar.map { DirektHatOnerisi(kod = it) }.toMutableList()
    withTimeoutOrNull(5_000L) {
        for (i in sonuc.indices) {
            val kod = sonuc[i].kod
            val hat = withTimeoutOrNull(2_000L) {
                try {
                    val bulunan = api.search(kod).data.busLines
                    bulunan.firstOrNull { hatKoduNormalle(it.code) == hatKoduNormalle(kod) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            if (hat == null) continue
            var durakSayisi: Int? = null
            val duraklar = withTimeoutOrNull(2_000L) {
                try {
                    val canli = api.lineStops(hat.id, hat.direction).data
                    if (canli.isNotEmpty()) {
                        canli
                    } else {
                        api.lineStopsSnapshot(hat.id, hat.direction)?.data.orEmpty()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    try {
                        api.lineStopsSnapshot(hat.id, hat.direction)?.data.orEmpty()
                    } catch (e2: CancellationException) {
                        throw e2
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.orEmpty()
            if (duraklar.isNotEmpty()) {
                val bi = duraklar.indexOfFirst { it.id.trim() == basDurakId.toString() }
                val hi = duraklar.indexOfFirst { it.id.trim() == hedefDurakId.toString() }
                if (bi >= 0 && hi > bi) durakSayisi = hi - bi
            }
            sonuc[i] = DirektHatOnerisi(kod = kod, hat = hat, durakSayisi = durakSayisi)
        }
    }
    return sonuc
}

private sealed interface YolDurumu {
    data object Bos : YolDurumu
    data object Yukleniyor : YolDurumu
    data class Basarili(
        val alternatifler: List<YolAlternatifi>,
        val bayatEtiket: String? = null,
        val guncellemeEtiketi: String? = null,
        /** API/fallback hatası varken yedek kartlarla birlikte gösterilecek mesaj. */
        val hataMesaji: String? = null,
        /** Yedek: hat kod kesişiminden direkt hat önerileri (K6). */
        val direktHatlar: List<DirektHatOnerisi> = emptyList(),
        /** Yedek: yerel graf tahmini alternatifi (K8). */
        val yerelTahmin: YolAlternatifi? = null,
    ) : YolDurumu
    data class Hata(val mesaj: String) : YolDurumu
}

private enum class YolAlani { BASLANGIC, VARIS }

private sealed interface AramaDurumu {
    data object Bos : AramaDurumu
    data object Yukleniyor : AramaDurumu
    data class Hata(val mesaj: String) : AramaDurumu
    data class Sonuc(
        val hatlar: List<LineSummary>,
        val duraklar: List<SearchStop>,
        val not: String? = null,
    ) : AramaDurumu
}

/**
 * Uygulama kökü: tek DurakApi örneği (MainActivity'den), konum izni + tek seferlik konum,
 * yakın durakların ilk yüklemesi, arama (300 ms debounce), favoriler (cihaz içi) ve
 * liste ↔ arama ↔ durak detayı ↔ hat detayı gezinmesi burada yönetilir.
 */
@Composable
internal fun Durak46Uygulama(
    api: DurakApi,
    tema: DurakTemasi = DurakTemasi.varsayilan,
    dil: Dil = Dil.TR,
    onTemaSec: (DurakTemasi) -> Unit = {},
    onDilSec: (Dil) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var ayarlarHavaOdak by remember { mutableStateOf(false) }
    var havaVerisi by remember { mutableStateOf<HavaVerisi?>(null) }
    val kapsam = rememberCoroutineScope()
    val favoriDeposu = remember { FavoriDeposu(context) }

    var ekran by remember { mutableStateOf<Ekran>(Ekran.Liste) }
    val geriYigin = remember { mutableStateListOf<Ekran>() }

    // Kök sekmeler (Anasayfa/Harita); alt ekranlar (Arama/Detay/HatDetay) bu kökün üstünde.
    var kokSekme by rememberSaveable { mutableStateOf(KokSekme.ANASAYFA) }
    var haritaHatBaglami by remember { mutableStateOf<HaritaHatBaglami?>(null) }
    var hatBaglamiYerlesti by remember { mutableStateOf(false) }
    var haritaEkHatlar by remember { mutableStateOf<List<HaritaHatBaglami>>(emptyList()) }
    var haritaLat by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var haritaLng by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var haritaZoom by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var seciliHaritaDurakId by rememberSaveable { mutableStateOf<String?>(null) }

    fun git(hedef: Ekran) {
        geriYigin.add(ekran)
        ekran = hedef
    }

    fun geri() {
        ekran = if (geriYigin.isNotEmpty()) geriYigin.removeAt(geriYigin.lastIndex) else Ekran.Liste
    }

    fun kokSekmeSec(hedef: KokSekme) {
        kokSekme = hedef
        haritaHatBaglami = null
        hatBaglamiYerlesti = false
        haritaEkHatlar = emptyList()
        ekran = Ekran.Liste
        geriYigin.clear()
    }

    fun haritadaGoster(hat: Ekran.HatDetay) {
        haritaHatBaglami = HaritaHatBaglami(
            lineId = hat.lineId,
            code = hat.code,
            name = hat.name,
            direction = hat.direction,
            directionName = hat.directionName,
        )
        hatBaglamiYerlesti = false
        kokSekme = KokSekme.HARITA
        ekran = Ekran.Liste
        geriYigin.clear()
    }

    var konum by remember { mutableStateOf<KonumSonucu?>(null) }
    var listeDeneme by remember { mutableIntStateOf(0) }
    var listeDurumu by remember { mutableStateOf<ListeDurumu>(ListeDurumu.Yukleniyor) }
    var duyurularDeneme by remember { mutableIntStateOf(0) }
    var duyurularDurumu by remember { mutableStateOf<DuyurularDurumu>(DuyurularDurumu.Yukleniyor) }

    var favoriler by remember { mutableStateOf(FavoriVerisi()) }
    var favorilerYuklendi by remember { mutableStateOf(false) }

    var aramaSorgu by remember { mutableStateOf("") }
    var aramaDeneme by remember { mutableIntStateOf(0) }
    var aramaDurumu by remember { mutableStateOf<AramaDurumu>(AramaDurumu.Bos) }

    fun durakFavoriDegistir(stop: NearbyStop) {
        val id = stop.busStopId.trim()
        if (id.isEmpty()) return
        val mevcut = favoriler.stops.any { it.id == id }
        favoriler = if (mevcut) {
            DurakAlarmYonetici.iptal(context, id)
            favoriler.copy(stops = favoriler.stops.filterNot { it.id == id })
        } else {
            favoriler.copy(
                stops = favoriler.stops + FavoriDurak(
                    id = id,
                    code = stop.busStopCode,
                    name = stop.busStopName,
                ),
            )
        }
    }

    fun favoriHatKaldir(fav: FavoriHat) {
        favoriler = favoriler.copy(lines = favoriler.lines.filterNot { it.id == fav.id })
    }

    fun durakAlarmAyarla(stopId: String, dakika: Int?) {
        val temizId = stopId.trim()
        favoriler = favoriler.copy(
            stops = favoriler.stops.map {
                if (it.id == temizId) it.copy(yaklasinBildirimDk = dakika) else it
            },
        )
        if (dakika == null) DurakAlarmYonetici.iptal(context, temizId)
    }

    fun favoriDurakGrupAyarla(stopId: String, grup: String?) {
        val temizId = stopId.trim()
        val temizGrup = favoriGrupNormalle(grup)
        favoriler = favoriler.copy(
            stops = favoriler.stops.map {
                if (it.id == temizId) it.copy(grup = temizGrup) else it
            },
        )
    }

    fun hatFavoriDegistir(hat: Ekran.HatDetay) {
        if (hat.lineId == 0) return
        val mevcut = favoriler.lines.any { it.id == hat.lineId }
        favoriler = if (mevcut) {
            favoriler.copy(lines = favoriler.lines.filterNot { it.id == hat.lineId })
        } else {
            favoriler.copy(
                lines = favoriler.lines + FavoriHat(
                    id = hat.lineId,
                    code = hat.code,
                    name = hat.name,
                    direction = hat.direction,
                    directionName = hat.directionName,
                ),
            )
        }
    }

    fun hatDetayAc(line: LineSummary, tumHatlar: List<LineSummary>) {
        val es = tumHatlar.firstOrNull {
            it.id != line.id && it.code.equals(line.code, ignoreCase = true)
        }
        git(
            Ekran.HatDetay(
                lineId = line.id,
                code = line.code,
                name = line.name,
                direction = line.direction,
                directionName = line.directionName,
                otherDirectionId = es?.id,
                otherDirection = es?.direction,
                otherName = es?.name,
                otherDirectionName = es?.directionName,
            ),
        )
    }

    val izinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { sonuc ->
        val verildi = sonuc.values.any { it } || konumIzniVar(context)
        kapsam.launch {
            konum = if (verildi) {
                konumBul(context)
            } else {
                KonumSonucu.sehirMerkezi(izinYok = true)
            }
        }
    }

    // İzin iste (FINE + COARSE) → izin varsa doğrudan konumu çöz. İstek yalnızca bir kez.
    LaunchedEffect(Unit) {
        if (konumIzniVar(context)) {
            konum = konumBul(context)
        } else {
            izinLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    // Yakın duraklar: konum belli olunca ve liste ekranı ön plandayken 15 sn'de bir tazelenir.
    // repeatOnLifecycle(STARTED): arka plana atınca/başka ekrana geçince durur; ön plana dönüşte
    // (ON_START/ON_RESUME) blok yeniden başlar ve ilk tur hemen çekilir. Konum yoksa polling yok.
    // İlk açılışta cacheDir/lastgood snapshot'ı anında gösterilir; hata olursa mevcut veri korunur.
    val listeGorunur = ekran == Ekran.Liste && kokSekme == KokSekme.ANASAYFA
    LaunchedEffect(konum, listeDeneme, listeGorunur) {
        val k = konum ?: return@LaunchedEffect
        if (!listeGorunur) return@LaunchedEffect
        var mevcut = listeDurumu as? ListeDurumu.Basarili
        if (mevcut == null) {
            listeDurumu = ListeDurumu.Yukleniyor
            val snap = api.nearbySnapshot(k.latitude, k.longitude)
            if (snap != null) {
                val zaman = snap.meta.zamanMs()
                mevcut = ListeDurumu.Basarili(
                    duraklar = snap.data,
                    sonGuncellemeMs = zaman,
                    bayatEtiket = context.getString(
                        R.string.son_kayitli_veri_yenileniyor,
                        saatMetni(zaman, dil.locale()),
                    ),
                )
                listeDurumu = mevcut
            }
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                var beklemeMs = POLL_ARALIGI_MS
                try {
                    val sonuc = api.nearbyStops(k.latitude, k.longitude)
                    val basarili = ListeDurumu.Basarili(
                        duraklar = sonuc.data,
                        sonGuncellemeMs = sonuc.meta.zamanMs(),
                    )
                    mevcut = basarili
                    listeDurumu = basarili
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (e is DurakHttpException) beklemeMs = pollBeklemeMs(e)
                    val hata = apiHataMetni(context, e)
                    val guncel = mevcut
                    listeDurumu = if (guncel != null) {
                        val zaman = guncel.sonGuncellemeMs
                        val etiket = if (zaman != null) {
                            context.getString(
                                R.string.bayat_veri_guncellenemedi_son,
                                saatMetni(zaman, dil.locale()),
                                hata,
                            )
                        } else {
                            context.getString(R.string.bayat_veri_guncellenemedi, hata)
                        }
                        guncel.copy(bayatEtiket = etiket).also { mevcut = it }
                    } else {
                        ListeDurumu.Hata(hata)
                    }
                }
                delay(beklemeMs)
            }
        }
    }

    // Duyurular ekranı açıkken yüklenir; bellek cache (5 dk) sayesinde geri dönüşler ucuzdur.
    LaunchedEffect(ekran, duyurularDeneme) {
        if (ekran != Ekran.Duyurular) return@LaunchedEffect
        duyurularDurumu = DuyurularDurumu.Yukleniyor
        duyurularDurumu = try {
            DuyurularDurumu.Basarili(api.announcements().data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DuyurularDurumu.Hata(apiHataMetni(context, e))
        }
    }

    // Çevrimdışı model: yalnız ön planda, süreç başına bir kez meta kontrolü; sha değiştiyse indirir.
    // Ayarlar > Çevrimdışı Veri > Otomatik yenileme kapalıysa açılışta meta kontrolü yapılmaz.
    LaunchedEffect(Unit) {
        if (!AyarlarDeposu.cevrimdisiOto(context)) return@LaunchedEffect
        try {
            OfflineModelDeposu.guncelleBirKez(context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Model indirilemezse sessizce mevcut/önbellek model kullanılır.
        }
    }

    // Hava durumu önbelleği (cacheDir/weather.json) liste/ayarlar görünür olduğunda okunur.
    LaunchedEffect(ekran) {
        if (ekran == Ekran.Liste || ekran == Ekran.Ayarlar) {
            havaVerisi = withContext(Dispatchers.IO) { DurakHavaDeposu.oku(context) }
        }
    }

    // Favorileri cihazdan yükle (IO); yükleme bitmeden yazma yapılmaz.
    LaunchedEffect(Unit) {
        favoriler = favoriDeposu.oku()
        favorilerYuklendi = true
    }
    // Her değişiklikte diske yaz; widget varsa favori başlığını anında güncelle ve tazeleme iste.
    LaunchedEffect(favoriler, favorilerYuklendi) {
        if (favorilerYuklendi) {
            favoriDeposu.yaz(favoriler)
            DurakWidgetYonetici.favorilerDegisti(context, favoriler)
        }
    }

    // Arama: 300 ms debounce; sorgu değişince önceki istek (delay veya HTTP çağrısı) iptal edilir.
    // Sorgu ham hâliyle (yalnız trim) API'ye gider; harf/rakam normalizasyonu YAPILMAZ.
    LaunchedEffect(aramaSorgu, aramaDeneme) {
        val ham = aramaSorgu.trim()
        if (ham.isEmpty()) {
            aramaDurumu = AramaDurumu.Bos
            return@LaunchedEffect
        }
        delay(ARAMA_GECIKME_MS)
        aramaDurumu = AramaDurumu.Yukleniyor
        try {
            val ilk = api.search(ham)
            var hatlar = ilk.data.busLines
            var duraklar = ilk.data.busStops
            var not: String? = null
            if (hatlar.isEmpty() && duraklar.isEmpty()) {
                // Tek fallback: C30 / C/30 → B/30C
                val alternatif = cFallbackSorgusu(ham)
                if (alternatif != null) {
                    val yedek = api.search(alternatif)
                    if (yedek.data.busLines.isNotEmpty() || yedek.data.busStops.isNotEmpty()) {
                        hatlar = yedek.data.busLines
                        duraklar = yedek.data.busStops
                        not = context.getString(R.string.arama_fallback_notu, ham, alternatif)
                    }
                }
            }
            aramaDurumu = AramaDurumu.Sonuc(hatlar = hatlar, duraklar = duraklar, not = not)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            aramaDurumu = AramaDurumu.Hata(apiHataMetni(context, e))
        }
    }

    BackHandler(enabled = ekran != Ekran.Liste) { geri() }

    DurumCubuguSimgeleri(
        anasayfaGorunur = ekran == Ekran.Liste && kokSekme == KokSekme.ANASAYFA,
    )

    Scaffold(
        containerColor = Lacivert,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Alt navigasyon yalnızca kök ekranda (Anasayfa/Harita); detay/arama/hat tam ekran kalır.
            if (ekran == Ekran.Liste) {
                // Yüzen hap alt bar: 16dp kenar boşluğu, 28dp köşe, hafif gölge.
                // Seçili göstergede yalnızca kısa renk/alfa geçişi var; kayma animasyonu yok.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = DurakOlcek.boslukL.dp, vertical = DurakOlcek.boslukS.dp),
                ) {
                    Surface(
                        color = UstBarRengi.copy(alpha = 0.97f),
                        shape = RoundedCornerShape(DurakOlcek.koseHero.dp),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, CizgiRengi.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DurakOlcek.boslukS.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(DurakOlcek.boslukS.dp),
                        ) {
                            AltGezinmeOgesi(
                                secili = kokSekme == KokSekme.ANASAYFA,
                                etiket = stringResource(R.string.sekme_anasayfa),
                                ikon = Icons.Filled.Home,
                                onClick = { kokSekmeSec(KokSekme.ANASAYFA) },
                                modifier = Modifier.weight(1f),
                            )
                            AltGezinmeOgesi(
                                secili = kokSekme == KokSekme.HARITA,
                                etiket = stringResource(R.string.sekme_harita),
                                ikon = Icons.Filled.Place,
                                onClick = { kokSekmeSec(KokSekme.HARITA) },
                                modifier = Modifier.weight(1f),
                                seciliZemin = Palet.renkler.getOrNull(2) ?: Mavi,
                            )
                        }
                    }
                }
            }
        },
    ) { altPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(altPadding)
                .consumeWindowInsets(altPadding),
        ) {
            when (val aktif = ekran) {
                is Ekran.Liste -> if (kokSekme == KokSekme.ANASAYFA) {
                    DurakListeEkrani(
                        konum = konum,
                        durum = listeDurumu,
                        favoriler = favoriler,
                        onTekrarDene = { listeDeneme++ },
                        onAramaAc = { git(Ekran.Arama) },
                        onYolculukAc = { git(Ekran.Yolculuk) },
                        onDuyurularAc = { git(Ekran.Duyurular) },
                        onAyarlarAc = { ayarlarHavaOdak = false; git(Ekran.Ayarlar) },
                        havaVerisi = havaVerisi,
                        onHavaAc = { ayarlarHavaOdak = true; git(Ekran.Ayarlar) },
                        onDurakSec = { stop -> git(Ekran.Detay(stop)) },
                        onFavoriDurakToggle = { stop -> durakFavoriDegistir(stop) },
                        onFavoriGrupDegistir = { id, grup -> favoriDurakGrupAyarla(id, grup) },
                        onFavoriHatSec = { fav ->
                            git(
                                Ekran.HatDetay(
                                    lineId = fav.id,
                                    code = fav.code,
                                    name = fav.name,
                                    direction = fav.direction,
                                    directionName = fav.directionName,
                                ),
                            )
                        },
                        onFavoriHatKaldir = { fav -> favoriHatKaldir(fav) },
                    )
                } else {
                    // MapLibre MapView HaritaEkrani içinde remember ile yaratılır; sekmeden
                    // veya bu ekrandan çıkınca yaşam döngüsüyle birlikte onDestroy edilir.
                    HaritaEkrani(
                        api = api,
                        tema = tema,
                        konum = konum,
                        ilkMerkezLat = haritaLat,
                        ilkMerkezLng = haritaLng,
                        ilkZoom = haritaZoom,
                        hatBaglami = haritaHatBaglami,
                        tumFavoriHatlar = favoriler.lines.map { fav ->
                            HaritaHatBaglami(
                                lineId = fav.id,
                                code = fav.code,
                                name = fav.name,
                                direction = fav.direction,
                                directionName = fav.directionName,
                            )
                        },
                        ekHatlar = haritaEkHatlar,
                        onEkHatToggle = { hat ->
                            val anahtar = ekHatAnahtari(hat)
                            haritaEkHatlar = if (haritaEkHatlar.any { ekHatAnahtari(it) == anahtar }) {
                                haritaEkHatlar.filterNot { ekHatAnahtari(it) == anahtar }
                            } else {
                                (haritaEkHatlar + hat).take(4)
                            }
                        },
                        seciliDurakId = seciliHaritaDurakId,
                        hatBaglamiYerlesti = hatBaglamiYerlesti,
                        onDurakSec = { stop -> git(Ekran.Detay(stop)) },
                        onDurakSecildi = { id -> seciliHaritaDurakId = id },
                        onGorunumKaydet = { gorunum ->
                            haritaLat = gorunum.merkezLat
                            haritaLng = gorunum.merkezLng
                            haritaZoom = gorunum.zoomDouble
                        },
                        onBaglamYerlesti = { hatBaglamiYerlesti = true },
                        onHatBaglamiKapat = {
                            haritaHatBaglami = null
                            hatBaglamiYerlesti = false
                        },
                    )
                }

                is Ekran.Arama -> DurakAramaEkrani(
                    sorgu = aramaSorgu,
                    onSorguDegis = { aramaSorgu = it },
                    durum = aramaDurumu,
                    onGeri = { geri() },
                    onTekrarDene = { aramaDeneme++ },
                    onYolculukAc = { git(Ekran.Yolculuk) },
                    onHatSec = { line ->
                        val hatlar = (aramaDurumu as? AramaDurumu.Sonuc)?.hatlar.orEmpty()
                        hatDetayAc(line, hatlar)
                    },
                    onDurakSec = { stop -> git(Ekran.Detay(stop.toNearbyStop())) },
                )

                is Ekran.Duyurular -> DurakDuyurularEkrani(
                    durum = duyurularDurumu,
                    onGeri = { geri() },
                    onTekrarDene = { duyurularDeneme++ },
                )

                is Ekran.Ayarlar -> DurakAyarlarEkrani(
                    api = api,
                    tema = tema,
                    dil = dil,
                    onTemaSec = onTemaSec,
                    onDilSec = onDilSec,
                    havaOdak = ayarlarHavaOdak,
                    onGeri = { geri() },
                )

                is Ekran.Yolculuk -> DurakYolculukEkrani(
                    api = api,
                    konum = konum,
                    onGeri = { geri() },
                    onHatDetayAc = { line ->
                        git(
                            Ekran.HatDetay(
                                lineId = line.id,
                                code = line.code,
                                name = line.name,
                                direction = line.direction,
                                directionName = line.directionName,
                            ),
                        )
                    },
                )

                is Ekran.Detay -> {
                    val favoriDurak = favoriler.stops.firstOrNull { it.id == aktif.stop.busStopId.trim() }
                    DurakDetayEkrani(
                        api = api,
                        stop = aktif.stop,
                        favoriMi = favoriDurak != null,
                        alarmDk = favoriDurak?.yaklasinBildirimDk,
                        onAlarmDegistir = { dk -> durakAlarmAyarla(aktif.stop.busStopId, dk) },
                        onFavoriToggle = { durakFavoriDegistir(aktif.stop) },
                        onGeri = { geri() },
                    )
                }

                is Ekran.HatDetay -> DurakHatDetayEkrani(
                    api = api,
                    hat = aktif,
                    favoriMi = favoriler.lines.any { it.id == aktif.lineId },
                    onFavoriToggle = { hatFavoriDegistir(aktif) },
                    onYonDegistir = { yeni -> ekran = yeni },
                    onDurakSec = { stop -> git(Ekran.Detay(stop)) },
                    onHaritadaGoster = { haritadaGoster(aktif) },
                    onGeri = { geri() },
                )
            }
        }
    }
}

/**
 * Android 15+ uçtan uca görünümde sistem çubuğu simgelerini ekranın zeminine göre ayarlar.
 * Eski sürümlerde çubuklar sistemin koyu zeminini kullandığı için dokunulmaz.
 */
@Composable
private fun DurumCubuguSimgeleri(anasayfaGorunur: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val palet = Palet
    val view = LocalView.current
    val pencere = (view.context as? Activity)?.window ?: return
    // Ana sayfanın gradyanlı başlığı koyudur: orada açık renk simge gerekir.
    val koyuBaslik = anasayfaGorunur && palet.heroBas != null
    SideEffect {
        val denetci = WindowCompat.getInsetsController(pencere, view)
        denetci.isAppearanceLightStatusBars = !palet.koyu && !koyuBaslik
        denetci.isAppearanceLightNavigationBars = !palet.koyu
    }
}

/**
 * Ana ekranın üst şeridi: durum çubuğu altında alt köşeleri 28dp kıvrımlı,
 * statik (animasyonsuz) gradyanlı hero başlık. Renkler tema paletinden türetilir.
 */
@Composable
private fun GirisHeroBasligi(
    onDuyurularAc: () -> Unit,
    onAramaAc: () -> Unit,
    onAyarlarAc: () -> Unit,
) {
    val palet = Palet
    val ustRenk = palet.heroBas ?: palet.ustBar
    val altRenk = palet.heroSon ?: lerp(ustRenk, palet.birincil, 0.30f)
    val baslikRengi = palet.heroMetin ?: palet.metin
    val altYaziRengi = palet.heroMetin?.copy(alpha = 0.85f) ?: palet.ikincilMetin
    // Düğmeler ve şerit seçili temanın renklerini alır.
    val koyuBaslik = palet.heroBas != null
    val dugmeZemini = if (koyuBaslik) Color.White else palet.birincil
    val dugmeIcerik = if (koyuBaslik) palet.birincil else palet.birincilUzeri
    val seritRenkleri = if (koyuBaslik) {
        listOf(Color(0xFFF2A93B), Color(0xFFEF7B63), Color(0xFF7FD1B9))
    } else {
        listOf(palet.birincil, palet.vurguMetin, palet.ikincilMetin)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    bottomStart = DurakOlcek.koseHero.dp,
                    bottomEnd = DurakOlcek.koseHero.dp,
                ),
            )
            .background(Brush.linearGradient(listOf(ustRenk, altRenk)))
            .statusBarsPadding()
            .padding(
                start = DurakOlcek.boslukL.dp,
                end = DurakOlcek.boslukS.dp,
                top = DurakOlcek.boslukS.dp,
                bottom = DurakOlcek.boslukM.dp,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = baslikRengi,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                )
                Text(
                    text = stringResource(R.string.baslik_yakin_duraklar),
                    color = altYaziRengi,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    seritRenkleri.forEach { renk ->
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
                                .background(renk),
                        )
                    }
                }
            }
            TextButton(
                onClick = onDuyurularAc,
                colors = ButtonDefaults.textButtonColors(containerColor = dugmeZemini),
                modifier = Modifier.padding(horizontal = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.aksiyon_duyurular),
                    color = dugmeIcerik,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(
                onClick = onAramaAc,
                modifier = Modifier.padding(horizontal = 2.dp).background(dugmeZemini, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.aksiyon_arama),
                    tint = dugmeIcerik,
                )
            }
            IconButton(
                onClick = onAyarlarAc,
                modifier = Modifier.padding(horizontal = 2.dp).background(dugmeZemini, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.aksiyon_ayarlar),
                    tint = dugmeIcerik,
                )
            }
        }
    }
}

@Composable
private fun AltGezinmeOgesi(
    secili: Boolean,
    etiket: String,
    ikon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seciliZemin: Color = Mavi,
) {
    // Yalnızca renk/alfa geçişi (220 ms); konum/kayma animasyonu bilinçli olarak yok.
    val icerikRengi by animateColorAsState(
        targetValue = if (secili) Palet.birincilUzeri else SolukMetin,
        animationSpec = tween(durationMillis = 220),
        label = "altBarIcerik",
    )
    val zeminRengi by animateColorAsState(
        targetValue = if (secili) seciliZemin else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "altBarZemin",
    )
    val etkilesim = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
            .background(zeminRengi)
            .selectable(
                selected = secili,
                interactionSource = etkilesim,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = DurakOlcek.boslukM.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = etiket,
            tint = icerikRengi,
        )
        Spacer(Modifier.width(DurakOlcek.boslukS.dp))
        Text(
            text = etiket,
            color = icerikRengi,
            fontSize = 13.sp,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@StringRes
private fun yolcuTipiEtiketi(tip: YolcuTipi): Int = when (tip) {
    YolcuTipi.TAM -> R.string.yolcu_tam
    YolcuTipi.INDIRIMLI -> R.string.yolcu_indirimli
    YolcuTipi.TEMASSIZ -> R.string.yolcu_temassiz
}

@StringRes
private fun yolcuTipiKisaEtiketi(tip: YolcuTipi): Int = when (tip) {
    YolcuTipi.TAM -> R.string.yolcu_kisa_tam
    YolcuTipi.INDIRIMLI -> R.string.yolcu_kisa_indirimli
    YolcuTipi.TEMASSIZ -> R.string.yolcu_kisa_temassiz
}

/** Ana ekrandaki belirgin "Nasıl giderim?" kartı + yolcu tipi çipleri (seçim yalnız burada). */
@Composable
private fun NasilGiderimKarti(
    yolcuTipi: YolcuTipi,
    onYolcuTipiSec: (YolcuTipi) -> Unit,
    onYolculukAc: () -> Unit,
) {
    val context = LocalContext.current
    val fiyatLocale = remember { Locale.forLanguageTag("tr-TR") }
    Surface(
        color = UstBarRengi,
        shape = RoundedCornerShape(DurakOlcek.koseKart.dp),
        border = BorderStroke(1.dp, CizgiRengi.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DurakOlcek.boslukL.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(DurakOlcek.koseKart.dp))
            .clickable(
                onClickLabel = context.getString(R.string.nasil_giderim),
                onClick = onYolculukAc,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DurakOlcek.boslukM.dp, vertical = DurakOlcek.boslukM.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nasil_giderim),
                        color = MetinRengi,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.anasayfa_yolculuk_aciklama),
                        color = SolukMetin,
                        fontSize = 12.sp,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AcikMavi,
                )
            }
            HorizontalDivider(color = CizgiRengi.copy(alpha = 0.5f))
            Column(modifier = Modifier.padding(horizontal = DurakOlcek.boslukM.dp, vertical = 6.dp)) {
                Text(
                    text = stringResource(R.string.yolcu_tipi),
                    color = AcikMavi,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YolcuTipi.entries.forEach { tip ->
                        val secili = tip == yolcuTipi
                        Surface(
                            color = if (secili) Mavi.copy(alpha = 0.22f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (secili) AcikMavi else CizgiRengi.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (!secili) onYolcuTipiSec(tip)
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(yolcuTipiEtiketi(tip)),
                                    color = if (secili) MetinRengi else SolukMetin,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = context.getString(
                                        R.string.ucret_tl,
                                        ucretMetni(tip.ucretKurus, fiyatLocale),
                                    ),
                                    color = if (secili) AcikMavi else SolukMetin,
                                    fontSize = 11.sp,
                                    fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakListeEkrani(
    konum: KonumSonucu?,
    durum: ListeDurumu,
    favoriler: FavoriVerisi,
    onTekrarDene: () -> Unit,
    onAramaAc: () -> Unit,
    onYolculukAc: () -> Unit,
    onDuyurularAc: () -> Unit,
    onAyarlarAc: () -> Unit,
    havaVerisi: HavaVerisi?,
    onHavaAc: () -> Unit,
    onDurakSec: (NearbyStop) -> Unit,
    onFavoriDurakToggle: (NearbyStop) -> Unit,
    onFavoriGrupDegistir: (String, String?) -> Unit,
    onFavoriHatSec: (FavoriHat) -> Unit,
    onFavoriHatKaldir: (FavoriHat) -> Unit,
) {
    val dil = LocalDurakDil.current
    val context = LocalContext.current
    var yolcuTipi by remember { mutableStateOf(AyarlarDeposu.yolcuTipi(context)) }
    var favoriFiltreAdi by rememberSaveable { mutableStateOf(FavoriGrupFiltresi.TUMU.name) }
    val favoriFiltre = runCatching { FavoriGrupFiltresi.valueOf(favoriFiltreAdi) }
        .getOrDefault(FavoriGrupFiltresi.TUMU)
    val filtreliFavoriDuraklar = favoriDuraklariFiltrele(favoriler.stops, favoriFiltre)
    Scaffold(
        containerColor = Lacivert,
        topBar = {
            GirisHeroBasligi(
                onDuyurularAc = onDuyurularAc,
                onAramaAc = onAramaAc,
                onAyarlarAc = onAyarlarAc,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (konum?.ornekKonum == true) {
                BildirimCubugu(
                    metin = if (konum.izinYok) {
                        stringResource(R.string.ornek_konum_izin_yok)
                    } else {
                        stringResource(R.string.ornek_konum)
                    },
                    renk = UyariSari,
                    arkaPlan = Palet.uyariArkaPlan,
                )
            }

            val bugunHava = havaVerisi?.gunler?.firstOrNull()
            if (bugunHava != null) {
                val tur = havaTuru(bugunHava.kod)
                // Cam hissi: blur yok, yalnızca yarı saydam yüzey + ince kenarlık.
                Surface(
                    color = Palet.uyariArkaPlan,
                    shape = RoundedCornerShape(DurakOlcek.koseHapYuzde),
                    border = BorderStroke(1.dp, Palet.cizgi.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .padding(horizontal = DurakOlcek.boslukL.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
                        .clickable(
                            onClickLabel = stringResource(R.string.hava_cipi_aciklama),
                            onClick = onHavaAc,
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = DurakOlcek.boslukM.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = havaTuruSimge(tur), fontSize = 14.sp)
                        Text(
                            text = stringResource(havaTuruMetinRes(tur)),
                            color = MetinRengi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                R.string.hava_max_min,
                                sicaklikMetni(bugunHava.maxC),
                                sicaklikMetni(bugunHava.minC),
                            ),
                            color = AcikMavi,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            NasilGiderimKarti(
                yolcuTipi = yolcuTipi,
                onYolcuTipiSec = { tip ->
                    yolcuTipi = tip
                    AyarlarDeposu.yolcuTipiKaydet(context, tip)
                },
                onYolculukAc = onYolculukAc,
            )

            when (durum) {
                ListeDurumu.Yukleniyor -> YukleniyorGorunumu(
                    mesaj = if (konum == null) {
                        stringResource(R.string.konum_aliniyor)
                    } else {
                        stringResource(R.string.yakin_duraklar_getiriliyor)
                    },
                )

                is ListeDurumu.Hata -> TamEkranHata(
                    mesaj = durum.mesaj,
                    onTekrarDene = onTekrarDene,
                )

                is ListeDurumu.Basarili -> {
                    val favoriVar = favoriler.stops.isNotEmpty() || favoriler.lines.isNotEmpty()
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (durum.bayatEtiket != null) {
                            item(key = "liste-bayat", contentType = "uyari") {
                                BildirimCubugu(
                                    metin = durum.bayatEtiket,
                                    renk = UyariSari,
                                    arkaPlan = Palet.uyariArkaPlan,
                                )
                            }
                        } else if (durum.sonGuncellemeMs != null) {
                            item(key = "liste-son-guncelleme", contentType = "etiket") {
                                Text(
                                    text = stringResource(
                                        R.string.son_guncelleme,
                                        saatMetni(durum.sonGuncellemeMs, dil.locale()),
                                    ),
                                    color = SolukMetin,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 8.dp,
                                    ),
                                )
                            }
                        }
                        if (favoriVar) {
                            item(key = "baslik-favoriler", contentType = "baslik") {
                                BolumBasligi(stringResource(R.string.bolum_favoriler))
                            }
                            item(key = "favori-grup-filtre", contentType = "filtre") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FavoriGrupFiltresi.entries.forEach { filtre ->
                                        SecimCipi(
                                            metin = stringResource(favoriGrupFiltresiRes(filtre)),
                                            secili = favoriFiltre == filtre,
                                            onClick = { favoriFiltreAdi = filtre.name },
                                        )
                                    }
                                }
                            }
                            val duraklariGoster = if (favoriFiltre == FavoriGrupFiltresi.TUMU) {
                                favoriler.stops.isNotEmpty()
                            } else {
                                true
                            }
                            if (duraklariGoster) {
                                item(key = "alt-favori-duraklar", contentType = "altbaslik") {
                                    AltBaslik(stringResource(R.string.alt_durak))
                                }
                                if (filtreliFavoriDuraklar.isEmpty()) {
                                    item(key = "favori-grup-bos", contentType = "bos") {
                                        BosDurumKucuk(stringResource(R.string.favori_grup_bos))
                                    }
                                } else {
                                    items(
                                        items = filtreliFavoriDuraklar,
                                        key = { "favori-durak-${it.id}" },
                                        contentType = { "favori-stop" },
                                    ) { fav ->
                                        val stop = NearbyStop(
                                            busStopId = fav.id,
                                            busStopCode = fav.code,
                                            busStopName = fav.name,
                                        )
                                        FavoriDurakSatiri(
                                            stop = stop,
                                            grup = fav.grup,
                                            onClick = { onDurakSec(stop) },
                                            onFavoriKaldir = { onFavoriDurakToggle(stop) },
                                            onGrupDegistir = { yeni -> onFavoriGrupDegistir(fav.id, yeni) },
                                        )
                                    }
                                }
                            }
                            if (favoriler.lines.isNotEmpty()) {
                                item(key = "alt-favori-hatlar", contentType = "altbaslik") {
                                    AltBaslik(stringResource(R.string.alt_hatlar))
                                }
                                items(
                                    items = favoriler.lines,
                                    key = { "favori-hat-${it.id}" },
                                    contentType = { "favori-line" },
                                ) { fav ->
                                    FavoriHatSatiri(
                                        hat = fav,
                                        onClick = { onFavoriHatSec(fav) },
                                        onFavoriKaldir = { onFavoriHatKaldir(fav) },
                                    )
                                }
                            }
                        }

                        item(key = "baslik-yakin", contentType = "baslik") {
                            BolumBasligi(stringResource(R.string.bolum_yakin_duraklar))
                        }
                        if (durum.duraklar.isEmpty()) {
                            item(key = "bos-yakin", contentType = "bos") {
                                BosDurumKucuk(stringResource(R.string.yakin_durak_yok))
                            }
                        } else {
                            items(
                                items = durum.duraklar,
                                key = { it.busStopId },
                                contentType = { "stop" },
                            ) { stop ->
                                DurakSatiri(
                                    stop = stop,
                                    favoriMi = favoriler.stops.any { it.id == stop.busStopId.trim() },
                                    onClick = { onDurakSec(stop) },
                                    onFavoriToggle = { onFavoriDurakToggle(stop) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DurakSatiri(
    stop: NearbyStop,
    favoriMi: Boolean,
    onClick: () -> Unit,
    onFavoriToggle: () -> Unit,
) {
    val dil = LocalDurakDil.current
    // Basılma hissi: yalnızca kısa (120 ms) 0.98 ölçek; graphicsLayer sayfası düzen tetiklemez.
    val etkilesim = remember { MutableInteractionSource() }
    val basili by etkilesim.collectIsPressedAsState()
    val olcek by animateFloatAsState(
        targetValue = if (basili) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "durakKartBas",
    )
    Surface(
        color = Palet.yuzey,
        shape = RoundedCornerShape(DurakOlcek.koseKart.dp),
        border = BorderStroke(1.dp, Palet.cizgi.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DurakOlcek.boslukL.dp, vertical = DurakOlcek.boslukXs.dp)
            .graphicsLayer {
                scaleX = olcek
                scaleY = olcek
            }
            .clip(RoundedCornerShape(DurakOlcek.koseKart.dp))
            .clickable(
                interactionSource = etkilesim,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = DurakOlcek.boslukL.dp,
                    end = DurakOlcek.boslukXs.dp,
                    top = DurakOlcek.boslukM.dp,
                    bottom = DurakOlcek.boslukM.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DurakSimgesi(stop.busStopId)
            Spacer(Modifier.width(DurakOlcek.boslukM.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.busStopName.ifBlank { stringResource(R.string.isimsiz_durak) },
                    color = MetinRengi,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(DurakOlcek.boslukXs.dp))
                Text(
                    text = stringResource(R.string.kod_durak, stop.busStopCode.ifBlank { "—" }),
                    color = SolukMetin,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.width(DurakOlcek.boslukS.dp))
            Surface(color = PanelRengi, shape = RoundedCornerShape(DurakOlcek.koseHapYuzde)) {
                Text(
                    text = mesafeMetni(stop.distance, dil),
                    color = AcikMavi,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            FavoriYildizi(favoriMi = favoriMi, onToggle = onFavoriToggle)
        }
    }
}

@Composable
private fun FavoriDurakSatiri(
    stop: NearbyStop,
    grup: String?,
    onClick: () -> Unit,
    onFavoriKaldir: () -> Unit,
    onGrupDegistir: (String?) -> Unit,
) {
    var menuAcik by remember { mutableStateOf(false) }
    // Ana ekrandaki durak kartlarıyla aynı yeni kart dili: 20dp köşe, yüzey rengi, ince kenarlık.
    Surface(
        color = Palet.yuzey,
        shape = RoundedCornerShape(DurakOlcek.koseKart.dp),
        border = BorderStroke(1.dp, Palet.cizgi.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DurakOlcek.boslukL.dp, vertical = DurakOlcek.boslukXs.dp)
            .clip(RoundedCornerShape(DurakOlcek.koseKart.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = DurakOlcek.boslukL.dp,
                    end = DurakOlcek.boslukXs.dp,
                    top = DurakOlcek.boslukM.dp,
                    bottom = DurakOlcek.boslukM.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DurakSimgesi(stop.busStopId)
            Spacer(Modifier.width(DurakOlcek.boslukM.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.busStopName.ifBlank { stringResource(R.string.isimsiz_durak) },
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.kod_durak, stop.busStopCode.ifBlank { "—" }),
                        color = SolukMetin,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box {
                        Surface(
                            color = PanelRengi,
                            shape = RoundedCornerShape(DurakOlcek.koseHapYuzde),
                            modifier = Modifier
                                .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
                                .clickable { menuAcik = true },
                        ) {
                            Text(
                                text = stringResource(favoriGrupAdRes(grup)),
                                color = AcikMavi,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menuAcik,
                            onDismissRequest = { menuAcik = false },
                        ) {
                            listOf(null, FAVORI_GRUP_EV, FAVORI_GRUP_OKUL).forEach { secenek ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(favoriGrupAdRes(secenek)),
                                            color = MetinRengi,
                                        )
                                    },
                                    onClick = {
                                        menuAcik = false
                                        onGrupDegistir(secenek)
                                    },
                                )
                            }
                        }
                    }
                }
            }
            FavoriYildizi(favoriMi = true, onToggle = onFavoriKaldir)
        }
    }
}

@Composable
private fun FavoriHatSatiri(
    hat: FavoriHat,
    onClick: () -> Unit,
    onFavoriKaldir: () -> Unit,
) {
    // Ana ekrandaki durak kartlarıyla aynı yeni kart dili: 20dp köşe, yüzey rengi, ince kenarlık.
    Surface(
        color = Palet.yuzey,
        shape = RoundedCornerShape(DurakOlcek.koseKart.dp),
        border = BorderStroke(1.dp, Palet.cizgi.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DurakOlcek.boslukL.dp, vertical = DurakOlcek.boslukXs.dp)
            .clip(RoundedCornerShape(DurakOlcek.koseKart.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = DurakOlcek.boslukL.dp,
                    end = DurakOlcek.boslukXs.dp,
                    top = DurakOlcek.boslukM.dp,
                    bottom = DurakOlcek.boslukM.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HatRozeti(hat.code)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hat.name.ifBlank { stringResource(R.string.isimsiz_hat) },
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.yon_label, hat.directionName.ifBlank { hat.direction.toString() }),
                    color = AcikMavi,
                    fontSize = 12.sp,
                )
            }
            FavoriYildizi(favoriMi = true, onToggle = onFavoriKaldir)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakAramaEkrani(
    sorgu: String,
    onSorguDegis: (String) -> Unit,
    durum: AramaDurumu,
    onGeri: () -> Unit,
    onTekrarDene: () -> Unit,
    onYolculukAc: () -> Unit,
    onHatSec: (LineSummary) -> Unit,
    onDurakSec: (SearchStop) -> Unit,
) {
    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.baslik_arama), color = MetinRengi, fontWeight = FontWeight.Bold) },
                navigationIcon = { GeriButonu(onGeri) },
                actions = {
                    TextButton(onClick = onYolculukAc) {
                        Text(
                            text = stringResource(R.string.nasil_giderim),
                            color = AcikMavi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = sorgu,
                onValueChange = onSorguDegis,
                placeholder = { Text(stringResource(R.string.arama_placeholder), color = SolukMetin) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )

            when (durum) {
                AramaDurumu.Bos -> BosDurumKucuk(
                    stringResource(R.string.arama_ipucu),
                )

                AramaDurumu.Yukleniyor -> YukleniyorGorunumu(stringResource(R.string.araniyor))

                is AramaDurumu.Hata -> TamEkranHata(
                    mesaj = durum.mesaj,
                    onTekrarDene = onTekrarDene,
                )

                is AramaDurumu.Sonuc -> {
                    val bos = durum.hatlar.isEmpty() && durum.duraklar.isEmpty()
                    if (bos) {
                        BosDurumKucuk(stringResource(R.string.sonuc_yok))
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (durum.not != null) {
                                item(key = "arama-notu", contentType = "not") {
                                    BildirimCubugu(
                                        metin = durum.not,
                                        renk = UyariSari,
                                        arkaPlan = Palet.uyariArkaPlan,
                                    )
                                }
                            }
                            if (durum.hatlar.isNotEmpty()) {
                                item(key = "baslik-hatlar", contentType = "baslik") {
                                    BolumBasligi(stringResource(R.string.alt_hatlar))
                                }
                                items(
                                    items = durum.hatlar,
                                    key = { "hat-${it.id}" },
                                    contentType = { "line" },
                                ) { line ->
                                    HatSonucuSatiri(line = line, onClick = { onHatSec(line) })
                                }
                            }
                            if (durum.duraklar.isNotEmpty()) {
                                item(key = "baslik-duraklar", contentType = "baslik") {
                                    BolumBasligi(stringResource(R.string.duraklar))
                                }
                                items(
                                    items = durum.duraklar,
                                    key = { "stop-${it.id}" },
                                    contentType = { "arama-stop" },
                                ) { stop ->
                                    AramaDurakSatiri(stop = stop, onClick = { onDurakSec(stop) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HatSonucuSatiri(line: LineSummary, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HatRozeti(line.code)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line.name.ifBlank { stringResource(R.string.isimsiz_hat) },
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.yon_label, line.directionName.ifBlank { line.direction.toString() }),
                    color = AcikMavi,
                    fontSize = 12.sp,
                )
            }
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

@Composable
private fun AramaDurakSatiri(stop: SearchStop, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.name.ifBlank { stringResource(R.string.isimsiz_durak) },
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.kod_durak, stop.stopCode.ifBlank { "—" }),
                    color = SolukMetin,
                    fontSize = 12.sp,
                )
            }
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakDetayEkrani(
    api: DurakApi,
    stop: NearbyStop,
    favoriMi: Boolean,
    alarmDk: Int?,
    onAlarmDegistir: (Int?) -> Unit,
    onFavoriToggle: () -> Unit,
    onGeri: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val dil = LocalDurakDil.current

    var kesinAlarmIzinli by remember { mutableStateOf(DurakAlarmYonetici.kesinAlarmIzinli(context)) }
    var kesinAlarmDialog by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val gozlemci = LifecycleEventObserver { _, olay ->
            if (olay == Lifecycle.Event.ON_RESUME) {
                kesinAlarmIzinli = DurakAlarmYonetici.kesinAlarmIzinli(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(gozlemci)
        onDispose { lifecycleOwner.lifecycle.removeObserver(gozlemci) }
    }

    var buslar by remember(stop.busStopId) { mutableStateOf<List<ApproachingBus>?>(null) }
    var sonGuncellemeMs by remember(stop.busStopId) { mutableStateOf<Long?>(null) }
    var hataMesaji by remember(stop.busStopId) { mutableStateOf<String?>(null) }
    var deneme by remember(stop.busStopId) { mutableIntStateOf(0) }
    var snapshotGosteriliyor by remember(stop.busStopId) { mutableStateOf(false) }
    // Hedef-çapalı geri sayım: anahtar (plaka+hat) -> hedef varış epoch ms.
    var busHedefleri by remember(stop.busStopId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
    // ETA halkası için araç anahtarı -> ekran oturumunda ilk görülen toplam süre (sn).
    // Satır LazyColumn'dan düşüp geri geldiğinde (poll'da geçici olarak kaybolup dönünce)
    // ilk toplam sıfırlanmasın; halka 1'e sıçramasın diye satır composition'ından bağımsız tutulur.
    val ilkToplamlar = remember(stop.busStopId) { mutableMapOf<String, Int>() }
    // Kaybolan otobüslerin 60 sn'lik "az önce geçti" satırları ve önceki turun canlı listesi.
    var hayaletler by remember(stop.busStopId) { mutableStateOf<List<HayaletOtobus>>(emptyList()) }
    var oncekiCanli by remember(stop.busStopId) { mutableStateOf<List<ApproachingBus>>(emptyList()) }
    // Cihaz saatiyle son başarılı çekim anı (>45 sn bayat etiketi) ve saniyelik UI tick'i.
    var sonBasariCekimMs by remember(stop.busStopId) { mutableStateOf<Long?>(null) }
    var simdiMs by remember(stop.busStopId) { mutableLongStateOf(System.currentTimeMillis()) }
    val bildirimGonderildi = remember(stop.busStopId) { mutableStateOf(false) }
    val guncelAlarmDk by rememberUpdatedState(alarmDk)
    val guncelFavoriMi by rememberUpdatedState(favoriMi)
    val bildirimIzinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // İzin reddedilirse sessiz geç: gönderim sırasında izin kontrol edilir.
    }
    // Eşik değişince veya favoriden çıkılınca tek-seferlik bildirim bayrağı sıfırlanır.
    LaunchedEffect(alarmDk, favoriMi) { bildirimGonderildi.value = false }

    // Hedef-çapalı geri sayım, hayalet satır ömrü ve bayat etiketi için tek saniyelik yerel tick.
    // Yalnız lifecycle STARTED iken çalışır; arka planda durur. Tüm satırlar aynı "şimdi" değerini
    // paylaşır (satır başına zamanlayıcı yok).
    LaunchedEffect(stop.busStopId) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                val simdi = System.currentTimeMillis()
                simdiMs = simdi
                delay((1000L - (simdi % 1000L)).coerceAtLeast(1L))
            }
        }
    }

    // İlk açılışta son başarılı canlı yanıt (cacheDir/lastgood) varsa anında bayat etiketiyle göster;
    // arkadan başlayan 15 sn'lik canlı döngü tazeler.
    LaunchedEffect(stop.busStopId) {
        if (buslar == null) {
            val snap = api.stopDetailSnapshot(stop.busStopId)
            if (snap != null && buslar == null) {
                val simdiCekim = System.currentTimeMillis()
                val snapZaman = snap.meta.zamanMs()
                buslar = snap.data
                oncekiCanli = snap.data
                busHedefleri = hedefleriCapala(
                    eskiHedefler = emptyMap(),
                    ogeler = snap.data,
                    tabanMs = snapZaman,
                    simdiMs = simdiCekim,
                    anahtar = { aracAnahtari(it) },
                    sureSn = { it.timeToStop },
                )
                sonGuncellemeMs = snapZaman
                snapshotGosteriliyor = true
            }
        }
    }
    // 429 sonrası manuel "Tekrar dene"nin en erken zamanı (elapsedRealtime);
    // otomatik döngü de aynı gecikmeyle bekler.
    var yenidenDenemeZamaniMs by remember(stop.busStopId) { mutableStateOf(0L) }
    var saatMs by remember(stop.busStopId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    // 429 bekleme sayacı için 250 ms'lik hafif güncelleme; bekleme yoksa hemen çıkar.
    LaunchedEffect(yenidenDenemeZamaniMs, hataMesaji) {
        while (true) {
            saatMs = SystemClock.elapsedRealtime()
            if (saatMs >= yenidenDenemeZamaniMs) break
            delay(250L)
        }
    }

    // İlk çekim + 15 sn periyot; yalnızca lifecycle STARTED iken çalışır.
    // Ekran kapanınca / arka plana atınca / detaydan geri dönünce blok iptal olur,
    // süren HTTP çağrısı da Call.cancel() ile durdurulur.
    // 429: bekleme max(15 sn, min(Retry-After, 60 sn)). 5xx dahil hata: veri varsa bayat etiketi,
    // veri yoksa tam ekran hata (eski veri korunur).
    LaunchedEffect(stop.busStopId, deneme) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                var sonrakiBeklemeMs = POLL_ARALIGI_MS
                try {
                    val sonuc = api.stopDetail(stop.busStopId)
                    val simdiCekim = System.currentTimeMillis()
                    // "son güncelleme": API fetched_at varsa o, yoksa cihaz saati.
                    val metaZaman = sonuc.meta.zamanMs()
                    buslar = sonuc.data
                    sonGuncellemeMs = metaZaman
                    sonBasariCekimMs = simdiCekim
                    // Sunucu hedefi = fetched_at (yoksa yanıt anı) + timeToStop; önceki hedefle çapala.
                    busHedefleri = hedefleriCapala(
                        eskiHedefler = busHedefleri,
                        ogeler = sonuc.data,
                        tabanMs = metaZaman,
                        simdiMs = simdiCekim,
                        anahtar = { aracAnahtari(it) },
                        sureSn = { it.timeToStop },
                    )
                    // Önceki turda olup bu turda olmayanlar 60 sn hayalet satır; dönen canlıya geçer.
                    hayaletler = hayaletOtobusleriGuncelle(
                        mevcutHayaletler = hayaletler,
                        oncekiCanli = oncekiCanli,
                        yeniCanli = sonuc.data,
                        simdiMs = simdiCekim,
                        anahtar = { aracAnahtari(it) },
                    )
                    oncekiCanli = sonuc.data
                    hataMesaji = null
                    snapshotGosteriliyor = false
                    yenidenDenemeZamaniMs = 0L

                    // "Yaklaşınca bildir": eşiğe giren ilk araçta TEK seferlik AlarmManager alarmı kur
                    // (trigger = varışEpoch - eşik). AlarmReceiver bildirimi postalar + widget'ı tazeler.
                    val esikDk = guncelAlarmDk
                    if (guncelFavoriMi && esikDk != null && !bildirimGonderildi.value) {
                        val esikSn = esikDk * 60
                        val yaklasan = sonuc.data
                            .filter { it.timeToStop >= 0 && it.timeToStop <= esikSn }
                            .minByOrNull { it.timeToStop }
                        if (yaklasan != null) {
                            val kuruldu = DurakAlarmYonetici.alarmKur(
                                context = context,
                                stopId = stop.busStopId,
                                stopAdi = stop.busStopName,
                                esikDk = esikDk,
                                hatKodu = yaklasan.busCode,
                                timeToStopSn = yaklasan.timeToStop,
                            )
                            if (kuruldu) bildirimGonderildi.value = true
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: DurakHttpException) {
                    sonrakiBeklemeMs = pollBeklemeMs(e)
                    if (e.httpCode == 429) {
                        yenidenDenemeZamaniMs = SystemClock.elapsedRealtime() + sonrakiBeklemeMs
                    }
                    hataMesaji = apiHataMetni(context, e)
                } catch (e: Exception) {
                    hataMesaji = apiHataMetni(context, e)
                }
                delay(sonrakiBeklemeMs)
            }
        }
    }

    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stop.busStopName.ifBlank { stringResource(R.string.durak_baslik_id, stop.busStopId) },
                            color = MetinRengi,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.kod_canli, stop.busStopCode.ifBlank { "—" }),
                            color = AcikMavi,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = { GeriButonu(onGeri) },
                actions = {
                    IconButton(
                        onClick = {
                            val sablon = paylasimSablonu(context)
                            paylasimBaslat(
                                context = context,
                                metin = durakPaylasimMetni(stop.busStopName, stop.busStopCode, sablon),
                                baslik = context.getString(R.string.paylasim_durak_baslik),
                            )
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.paylasim_aksiyon),
                            tint = MetinRengi,
                        )
                    }
                    FavoriYildizi(
                        favoriMi = favoriMi,
                        onToggle = onFavoriToggle,
                        pasifRenk = MetinRengi,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val veri = buslar
            val sonGuncelleme = sonGuncellemeMs
            val hata = hataMesaji
            val canli = veri.orEmpty()
            val canliAnahtarlar = canli.mapTo(HashSet()) { aracAnahtari(it) }
            val gecerliHayaletler = hayaletler.filter {
                it.anahtar !in canliAnahtarlar && hayaletGecerliMi(it, simdiMs)
            }

            if (favoriMi) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.yaklasin_bildir),
                        color = MetinRengi,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(1, 3, 5).forEach { dk ->
                            SecimCipi(
                                metin = stringResource(R.string.dakika_kisa, dk),
                                secili = alarmDk == dk,
                                onClick = {
                                    val yeni = if (alarmDk == dk) null else dk
                                    onAlarmDegistir(yeni)
                                    if (yeni != null) {
                                        if (DurakBildirim.izinIstenmeli(context)) {
                                            bildirimIzinLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        if (!DurakAlarmYonetici.kesinAlarmIzinli(context)) {
                                            kesinAlarmDialog = true
                                        }
                                    }
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (alarmDk != null && !kesinAlarmIzinli) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.kesin_alarm_uyari),
                                color = UyariSari,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { DurakAlarmYonetici.kesinAlarmAyariniAc(context) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(stringResource(R.string.ayarlara_git), color = MaviMetin, fontSize = 11.sp)
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.yaklasin_bildir_aciklama),
                        color = SolukMetin,
                        fontSize = 11.sp,
                    )
                }
            }

            if (kesinAlarmDialog) {
                AlertDialog(
                    onDismissRequest = { kesinAlarmDialog = false },
                    title = { Text(stringResource(R.string.kesin_alarm_baslik)) },
                    text = {
                        Text(
                            stringResource(R.string.kesin_alarm_dialog),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                kesinAlarmDialog = false
                                DurakAlarmYonetici.kesinAlarmAyariniAc(context)
                            },
                        ) { Text(stringResource(R.string.ayarlara_git)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { kesinAlarmDialog = false }) { Text(stringResource(R.string.vazgec)) }
                    },
                )
            }

            if (veri == null && hata != null) {
                BildirimCubugu(
                    metin = stringResource(R.string.veri_alinamadi_hata, hata),
                    renk = HataKirmizi,
                    arkaPlan = Palet.hataArkaPlan,
                )
            }
            if (sonGuncelleme != null && hata != null && veri != null) {
                BildirimCubugu(
                    metin = stringResource(
                        R.string.bayat_veri_guncellenemedi_son,
                        saatMetni(sonGuncelleme, dil.locale()),
                        hata,
                    ),
                    renk = UyariSari,
                    arkaPlan = Palet.uyariArkaPlan,
                )
            } else if (snapshotGosteriliyor && hata == null && sonGuncelleme != null && veri != null) {
                BildirimCubugu(
                    metin = stringResource(
                        R.string.son_kayitli_veri_yenileniyor,
                        saatMetni(sonGuncelleme, dil.locale()),
                    ),
                    renk = UyariSari,
                    arkaPlan = Palet.uyariArkaPlan,
                )
            } else if (veri != null && sonGuncelleme != null && bayatMi(sonBasariCekimMs, simdiMs)) {
                // Ağ hatası olmasa bile son başarılı çekimden >45 sn geçtiyse bayat etiketi.
                BildirimCubugu(
                    metin = stringResource(
                        R.string.bayat_veri_son_guncelleme,
                        saatMetni(sonGuncelleme, dil.locale()),
                    ),
                    renk = UyariSari,
                    arkaPlan = Palet.uyariArkaPlan,
                )
            } else if (sonGuncelleme != null && veri != null) {
                Text(
                    text = stringResource(R.string.son_guncelleme, saatMetni(sonGuncelleme, dil.locale())),
                    color = SolukMetin,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            when {
                veri == null && hata == null -> YukleniyorGorunumu(stringResource(R.string.canli_dakikalar_getiriliyor))

                veri == null -> {
                    val kalanSn = kalanBeklemeSn(yenidenDenemeZamaniMs, saatMs)
                    TamEkranHata(
                        mesaj = hata ?: stringResource(R.string.bilinmeyen_hata),
                        onTekrarDene = {
                            if (SystemClock.elapsedRealtime() >= yenidenDenemeZamaniMs) deneme++
                        },
                        butonMetni = if (kalanSn > 0) {
                            stringResource(R.string.tekrar_dene_sn, kalanSn)
                        } else {
                            stringResource(R.string.tekrar_dene)
                        },
                        butonAktif = kalanSn <= 0,
                    )
                }

                veri.isEmpty() && gecerliHayaletler.isEmpty() ->
                    BosDurum(stringResource(R.string.bu_durak_yaklasan_yok))

                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (canli.isEmpty()) {
                        item(key = "bos-canli", contentType = "durum") {
                            Text(
                                text = stringResource(R.string.bu_durak_yaklasan_yok),
                                color = AcikMavi,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }
                    items(
                        items = canli,
                        key = { "canli:${aracAnahtari(it)}" },
                        contentType = { "bus" },
                    ) { bus ->
                        val anahtar = aracAnahtari(bus)
                        val hedef = busHedefleri[anahtar]
                        val kayitliIlk = ilkToplamlar[anahtar]
                        // İlk toplam yoksa bu karede mevcut süreyi kullan; kalıcı kaydı SideEffect ile yap.
                        val ilkToplam = kayitliIlk ?: bus.timeToStop.takeIf { it > 0 } ?: 0
                        if (kayitliIlk == null && bus.timeToStop > 0) {
                            SideEffect {
                                if (anahtar !in ilkToplamlar) ilkToplamlar[anahtar] = bus.timeToStop
                            }
                        }
                        // Kalan süre sunucu metninden değil, hedef epoch - yerel tick'ten gelir.
                        OtobusSatiri(
                            bus = bus,
                            kalanMetni = if (hedef != null) kalanSureMetni(hedef, simdiMs, dil) else "—",
                            ilkToplamSn = ilkToplam,
                        )
                    }
                    items(
                        items = gecerliHayaletler,
                        key = { "hayalet:${it.anahtar}" },
                        contentType = { "hayalet" },
                    ) { hayalet ->
                        HayaletOtobusSatiri(bus = hayalet.bus)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakHatDetayEkrani(
    api: DurakApi,
    hat: Ekran.HatDetay,
    favoriMi: Boolean,
    onFavoriToggle: () -> Unit,
    onYonDegistir: (Ekran.HatDetay) -> Unit,
    onDurakSec: (NearbyStop) -> Unit,
    onHaritadaGoster: () -> Unit,
    onGeri: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val dil = LocalDurakDil.current

    // Karşı yön bilgisi: search sonucundaki çiftten gelir; tek geldiyse code ile bir kez aranır.
    var esId by remember(hat.lineId) { mutableStateOf(hat.otherDirectionId) }
    var esYon by remember(hat.lineId) { mutableStateOf(hat.otherDirection) }
    var esAd by remember(hat.lineId) { mutableStateOf(hat.otherName) }
    var esYonAd by remember(hat.lineId) { mutableStateOf(hat.otherDirectionName) }
    LaunchedEffect(hat.lineId) {
        if (esId == null || esYon == null) {
            try {
                val sonuc = api.search(hat.code)
                val es = sonuc.data.busLines.firstOrNull {
                    it.id != hat.lineId && it.code.equals(hat.code, ignoreCase = true)
                }
                if (es != null) {
                    esId = es.id
                    esYon = es.direction
                    esAd = es.name
                    esYonAd = es.directionName
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Eş bulunamadı: toggle tek seçenek olarak kalır.
            }
        }
    }

    // Duraklar: yön (lineId) başına bir kez; boş id'ler API'de filtrelenir/distinctBy yapılır.
    var duraklar by remember(hat.lineId) { mutableStateOf<List<LineStop>?>(null) }
    var duraklarHata by remember(hat.lineId) { mutableStateOf<String?>(null) }
    var duraklarDeneme by remember(hat.lineId) { mutableIntStateOf(0) }
    LaunchedEffect(hat.lineId, hat.direction, duraklarDeneme) {
        duraklarHata = null
        try {
            duraklar = api.lineStops(hat.lineId, hat.direction).data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            duraklarHata = apiHataMetni(context, e)
        }
    }

    // Canlı araçlar: ilk çekim + STARTED iken 15 sn polling (iptalde HTTP Call.cancel).
    // Hata olursa: önce lastgood snapshot (lineVehiclesSnapshot), o da yoksa tarifeden tahmin.
    var araclar by remember(hat.lineId) { mutableStateOf<List<Vehicle>?>(null) }
    var aracSonGuncellemeMs by remember(hat.lineId) { mutableStateOf<Long?>(null) }
    var aracHata by remember(hat.lineId) { mutableStateOf<String?>(null) }
    var aracSnapshotGosteriliyor by remember(hat.lineId) { mutableStateOf(false) }
    var aracSnapshotDenendi by remember(hat.lineId) { mutableStateOf(false) }
    var seciliAracAnahtari by remember(hat.lineId) { mutableStateOf<String?>(null) }
    // Hedef-çapalı canlı araç süresi: anahtar -> hedef varış epoch ms, saniyelik yerel tick, bayat etiketi.
    var aracHedefleri by remember(hat.lineId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var aracSonBasariCekimMs by remember(hat.lineId) { mutableStateOf<Long?>(null) }
    var aracSimdiMs by remember(hat.lineId) { mutableLongStateOf(System.currentTimeMillis()) }

    // Yalnız lifecycle STARTED iken çalışan tek saniyelik tick; arka planda durur.
    LaunchedEffect(hat.lineId) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                val simdi = System.currentTimeMillis()
                aracSimdiMs = simdi
                delay((1000L - (simdi % 1000L)).coerceAtLeast(1L))
            }
        }
    }

    LaunchedEffect(hat.lineId, hat.direction) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                var beklemeMs = POLL_ARALIGI_MS
                try {
                    val sonuc = api.lineVehicles(hat.lineId, hat.direction)
                    val simdiCekim = System.currentTimeMillis()
                    val metaZaman = sonuc.meta.zamanMs()
                    araclar = sonuc.data
                    aracHedefleri = hedefleriCapala(
                        eskiHedefler = aracHedefleri,
                        ogeler = sonuc.data,
                        tabanMs = metaZaman,
                        simdiMs = simdiCekim,
                        anahtar = { aracAnahtari(it) },
                        sureSn = { it.timeToNearestStop },
                    )
                    aracSonGuncellemeMs = metaZaman
                    aracSonBasariCekimMs = simdiCekim
                    aracHata = null
                    aracSnapshotGosteriliyor = false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (e is DurakHttpException) beklemeMs = pollBeklemeMs(e)
                    aracHata = apiHataMetni(context, e)
                    if (araclar == null && !aracSnapshotDenendi) {
                        aracSnapshotDenendi = true
                        val snap = try {
                            api.lineVehiclesSnapshot(hat.lineId, hat.direction)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            null
                        }
                        if (snap != null) {
                            val simdiSnap = System.currentTimeMillis()
                            val snapZaman = snap.meta.zamanMs()
                            araclar = snap.data
                            aracHedefleri = hedefleriCapala(
                                eskiHedefler = emptyMap(),
                                ogeler = snap.data,
                                tabanMs = snapZaman,
                                simdiMs = simdiSnap,
                                anahtar = { aracAnahtari(it) },
                                sureSn = { it.timeToNearestStop },
                            )
                            aracSonGuncellemeMs = snapZaman
                            aracSnapshotGosteriliyor = true
                        }
                    }
                }
                delay(beklemeMs)
            }
        }
    }
    LaunchedEffect(araclar) {
        val anahtar = seciliAracAnahtari ?: return@LaunchedEffect
        val guncelAraclar = araclar
        if (guncelAraclar != null && guncelAraclar.none { aracAnahtari(it) == anahtar }) {
            seciliAracAnahtari = null
        }
    }

    // Sefer saatleri: line code başına bir kez (yön değişince yeniden çekilmez).
    var seferler by remember(hat.code) { mutableStateOf<List<TimetableEntry>?>(null) }
    var seferHata by remember(hat.code) { mutableStateOf<String?>(null) }
    var seferDeneme by remember(hat.code) { mutableIntStateOf(0) }
    LaunchedEffect(hat.code, seferDeneme) {
        seferHata = null
        try {
            seferler = api.timetables(hat.code).data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            seferHata = apiHataMetni(context, e)
        }
    }
    var seciliGun by remember(hat.code) { mutableStateOf(varsayilanGun()) }

    val ikiYonVar = esId != null && esYon != null
    val digerYon = esYon
    val digerineGec: () -> Unit = {
        val hedefId = esId
        val hedefYon = esYon
        if (hedefId != null && hedefYon != null) {
            onYonDegistir(
                Ekran.HatDetay(
                    lineId = hedefId,
                    code = hat.code,
                    name = esAd ?: hat.name,
                    direction = hedefYon,
                    directionName = esYonAd?.ifBlank { yonAdi(context, hedefYon) } ?: yonAdi(context, hedefYon),
                    otherDirectionId = hat.lineId,
                    otherDirection = hat.direction,
                    otherName = hat.name,
                    otherDirectionName = hat.directionName.ifBlank { yonAdi(context, hat.direction) },
                ),
            )
        }
    }

    // Canlı araç ve snapshot yoksa tarifeden (lineSchedules) sonraki kalkış tahmini.
    var tarifeTahmini by remember(hat.lineId) { mutableStateOf<TarifeTahmini?>(null) }
    LaunchedEffect(hat.code, hat.direction, araclar == null, aracHata, seferler) {
        tarifeTahmini = if (araclar == null && aracHata != null) {
            OfflineModelDeposu.tarifeTahmini(
                context = context,
                lineCode = hat.code,
                direction = hat.direction,
                yedekSeferler = seferler,
            )
        } else {
            null
        }
    }

    val durakListesi = duraklar
    val durakHatasi = duraklarHata
    val seciliArac = araclar?.firstOrNull { aracAnahtari(it) == seciliAracAnahtari }
    val ilerleme = if (durakListesi != null && seciliArac != null) {
        hatIlerlemesiHesapla(durakListesi, seciliArac)
    } else {
        null
    }

    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${hat.code.ifBlank { stringResource(R.string.hat) }} • ${hat.directionName.ifBlank { yonAdi(context, hat.direction) }}",
                            color = MetinRengi,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = hat.name.ifBlank { stringResource(R.string.hat_baslik_id, hat.lineId) },
                            color = AcikMavi,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = { GeriButonu(onGeri) },
                actions = {
                    IconButton(
                        onClick = {
                            val sablon = paylasimSablonu(context)
                            paylasimBaslat(
                                context = context,
                                metin = hatPaylasimMetni(hat.code, hat.name, sablon),
                                baslik = context.getString(R.string.paylasim_hat_baslik),
                            )
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.paylasim_aksiyon),
                            tint = MetinRengi,
                        )
                    }
                    FavoriYildizi(
                        favoriMi = favoriMi,
                        onToggle = onFavoriToggle,
                        pasifRenk = MetinRengi,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item(key = "yon-secim", contentType = "secim") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SecimCipi(
                        metin = hat.directionName.ifBlank { yonAdi(context, hat.direction) },
                        secili = true,
                        onClick = {},
                    )
                    if (ikiYonVar && digerYon != null) {
                        SecimCipi(
                            metin = esYonAd?.ifBlank { yonAdi(context, digerYon) } ?: yonAdi(context, digerYon),
                            secili = false,
                            onClick = digerineGec,
                        )
                    }
                }
            }

            item(key = "haritada-goster", contentType = "buton") {
                Button(
                    onClick = onHaritadaGoster,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.haritada_goster))
                }
            }

            item(key = "canli-araclar", contentType = "araclar") {
                CanliAraclarBolumu(
                    araclar = araclar,
                    hata = aracHata,
                    sonGuncellemeMs = aracSonGuncellemeMs,
                    snapshotGosteriliyor = aracSnapshotGosteriliyor,
                    tarifeTahmini = if (araclar == null) tarifeTahmini else null,
                    seciliAracAnahtari = seciliAracAnahtari,
                    hedefEpochlar = aracHedefleri,
                    simdiMs = aracSimdiMs,
                    bayat = bayatMi(aracSonBasariCekimMs, aracSimdiMs),
                    onAracSec = { arac ->
                        val anahtar = aracAnahtari(arac)
                        seciliAracAnahtari = if (seciliAracAnahtari == anahtar) null else anahtar
                    },
                )
            }

            item(key = "sefer-saatleri", contentType = "seferler") {
                SeferSaatleriBolumu(
                    seferler = seferler,
                    hata = seferHata,
                    yon = hat.direction,
                    seciliGun = seciliGun,
                    onGunSec = { seciliGun = it },
                    onTekrarDene = { seferDeneme++ },
                )
            }

            item(key = "duraklar-baslik", contentType = "baslik") {
                BolumBasligi(
                    if (durakListesi != null) {
                        stringResource(R.string.duraklar_sayili, durakListesi.size)
                    } else {
                        stringResource(R.string.duraklar)
                    },
                )
            }

            if (durakListesi != null && seciliArac != null && ilerleme != null) {
                item(key = "hat-ilerleme", contentType = "ilerleme") {
                    HatIlerlemeCubugu(
                        duraklar = durakListesi,
                        ilerleme = ilerleme,
                        arac = seciliArac,
                    )
                }
            }

            when {
                durakListesi == null && durakHatasi == null -> item(
                    key = "duraklar-yukleniyor",
                    contentType = "durum",
                ) {
                    KucukBilgi(stringResource(R.string.duraklar_getiriliyor), AcikMavi)
                }

                durakListesi == null -> item(
                    key = "duraklar-hata",
                    contentType = "durum",
                ) {
                    SatirHata(
                        mesaj = durakHatasi.orEmpty(),
                        onTekrarDene = { duraklarDeneme++ },
                    )
                }

                durakListesi.isEmpty() -> item(
                    key = "duraklar-bos",
                    contentType = "durum",
                ) {
                    KucukBilgi(stringResource(R.string.durak_bilgisi_yok), AcikMavi)
                }

                else -> items(
                    items = durakListesi,
                    key = { it.id },
                    contentType = { "hat-stop" },
                ) { stop ->
                    HatDurakSatiri(
                        stop = stop,
                        onClick = { onDurakSec(stop.toNearbyStop()) },
                    )
                }
            }
        }
    }
}

// --- P1: Duyurular ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakDuyurularEkrani(
    durum: DuyurularDurumu,
    onGeri: () -> Unit,
    onTekrarDene: () -> Unit,
) {
    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.aksiyon_duyurular), color = MetinRengi, fontWeight = FontWeight.Bold) },
                navigationIcon = { GeriButonu(onGeri) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (durum) {
                DuyurularDurumu.Yukleniyor -> YukleniyorGorunumu(stringResource(R.string.duyurular_getiriliyor))

                is DuyurularDurumu.Hata -> TamEkranHata(
                    mesaj = durum.mesaj,
                    onTekrarDene = onTekrarDene,
                )

                is DuyurularDurumu.Basarili -> if (durum.duyurular.isEmpty()) {
                    BosDurum(stringResource(R.string.duyuru_yok))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(
                            items = durum.duyurular,
                            key = { it.id },
                            contentType = { "duyuru" },
                        ) { duyuru ->
                            DuyuruKarti(duyuru)
                        }
                    }
                }
            }
        }
    }
}

private fun duyuruTarihiMetni(ham: String, locale: Locale): String {
    if (ham.isBlank()) return ""
    return runCatching {
        LocalDateTime.parse(ham, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", locale))
    }.getOrElse { ham }
}

@Composable
private fun DuyuruKarti(duyuru: Duyuru) {
    val dil = LocalDurakDil.current
    Surface(
        color = PanelRengi,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = duyuru.title.ifBlank { stringResource(R.string.duyuru) },
                color = MetinRengi,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            val tarih = duyuruTarihiMetni(duyuru.lastUpdated, dil.locale())
            if (tarih.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tarih,
                    color = AcikMavi,
                    fontSize = 12.sp,
                )
            }
            if (duyuru.desc.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = duyuru.desc,
                    color = Palet.metinYumusak,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

// --- P1: Nasıl giderim? (journey-points + journeys) ---

@StringRes
private fun yolSiralamaEtiketi(siralama: YolSiralama): Int = when (siralama) {
    YolSiralama.EN_ERKEN_VARIS -> R.string.yol_siralama_en_erken
    YolSiralama.EN_AZ_YURUME -> R.string.yol_siralama_en_az_yurume
    YolSiralama.EN_AZ_AKTARMA -> R.string.yol_siralama_en_az_aktarma
}

/** Yolculuk ekranının üstündeki tıklanamaz statik ücret bilgi çubuğu. */
@Composable
private fun UcretBilgiCubugu() {
    val tam = stringResource(R.string.yolcu_kisa_tam)
    val indirimli = stringResource(R.string.yolcu_kisa_indirimli)
    val temassiz = stringResource(R.string.yolcu_kisa_temassiz)
    val metin = ucretCubuguMetni(
        mapOf(
            YolcuTipi.TAM to tam,
            YolcuTipi.INDIRIMLI to indirimli,
            YolcuTipi.TEMASSIZ to temassiz,
        ),
        Locale.forLanguageTag("tr-TR"),
    )
    Surface(color = UstBarRengi, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = metin,
            color = MetinRengi,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DurakOlcek.boslukM.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakYolculukEkrani(
    api: DurakApi,
    konum: KonumSonucu?,
    onGeri: () -> Unit,
    onHatDetayAc: (LineSummary) -> Unit = {},
) {
    var baslangic by remember { mutableStateOf<YolNoktasi?>(null) }
    var varis by remember { mutableStateOf<YolNoktasi?>(null) }
    var baslangicSorgu by remember { mutableStateOf("") }
    var varisSorgu by remember { mutableStateOf("") }
    var baslangicSonuc by remember { mutableStateOf<List<YolNoktasi>>(emptyList()) }
    var varisSonuc by remember { mutableStateOf<List<YolNoktasi>>(emptyList()) }
    var baslangicHata by remember { mutableStateOf<String?>(null) }
    var varisHata by remember { mutableStateOf<String?>(null) }
    var baslangicAraniyor by remember { mutableStateOf(false) }
    var varisAraniyor by remember { mutableStateOf(false) }
    // Seçilen nokta yer (plac) ise <=400 m'deki binis/inis durağı ve yürüme mesafesi (K5).
    var baslangicDurak by remember { mutableStateOf<YolNoktasi?>(null) }
    var varisDurak by remember { mutableStateOf<YolNoktasi?>(null) }
    var baslangicYurumeM by remember { mutableIntStateOf(0) }
    var varisYurumeM by remember { mutableIntStateOf(0) }
    var baslangicDurakMesaj by remember { mutableStateOf<String?>(null) }
    var varisDurakMesaj by remember { mutableStateOf<String?>(null) }
    var baslangicCozuluyor by remember { mutableStateOf(false) }
    var varisCozuluyor by remember { mutableStateOf(false) }
    var siralama by remember { mutableStateOf(YolSiralama.EN_ERKEN_VARIS) }
    var seciliAlt by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val dil = LocalDurakDil.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val kapsam = rememberCoroutineScope()
    // Yolcu tipi yalnızca ana ekrandaki çiplerden değişir; burada seçici yoktur.
    val yolcuTipi = remember { AyarlarDeposu.yolcuTipi(context) }
    var yolDurumu by remember { mutableStateOf<YolDurumu>(YolDurumu.Bos) }
    var istekSayaci by remember { mutableIntStateOf(0) }
    var istekBaslangic by remember { mutableStateOf<YolNoktasi?>(null) }
    var istekVaris by remember { mutableStateOf<YolNoktasi?>(null) }
    var istekTaze by remember { mutableStateOf(false) }
    var kacirdimCalisiyor by remember { mutableStateOf(false) }
    var konumumAraniyor by remember { mutableStateOf(false) }
    var konumumHata by remember { mutableStateOf<String?>(null) }
    var baslangicOdakla by remember { mutableStateOf(false) }
    val baslangicOdak = remember { FocusRequester() }

    LaunchedEffect(baslangicOdakla) {
        if (baslangicOdakla) {
            delay(100)
            runCatching { baslangicOdak.requestFocus() }
            baslangicOdakla = false
        }
    }

    // Yer (plac) seçildiyse <=400 m'deki en yakın durağı çözer; hata/hata yok ayrımı döner.
    suspend fun yakinDurakCoz(nokta: YolNoktasi): YakinDurakSonucu = try {
        val yakinlar = api.nearbyStops(nokta.lat, nokta.lng).data
        val en = enYakinDurakSec(yakinlar, 400)
        val durak = en?.let { nearbyStopToYolNoktasi(it) }
        if (durak != null) {
            YakinDurakSonucu(durak = durak, mesafeM = en.distance.coerceAtLeast(0))
        } else {
            YakinDurakSonucu()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        YakinDurakSonucu(hataMesaji = apiHataMetni(context, e))
    }

    // Yedek yolculuk sonucu (K6 direkt hat + K8 yerel graf tahmini).
    suspend fun yedekSonucuHazirla(
        bas: YolNoktasi,
        hedef: YolNoktasi,
    ): YedekSonuc = coroutineScope {
        val basKodlari = (bas.lines + baslangic?.lines.orEmpty()).distinct()
        val hedefKodlari = (hedef.lines + varis?.lines.orEmpty()).distinct()
        val direktDef = async {
            withTimeoutOrNull(6_000L) {
                direktHatAdaylariniBul(api, basKodlari, hedefKodlari, bas.id, hedef.id)
            } ?: kodlardanDirektAdaylar(ortakHatKodlari(basKodlari, hedefKodlari))
        }
        val yerelDef = async {
            withTimeoutOrNull(9_000L) {
                yerelRotaAra(
                    api = api,
                    context = context,
                    baslangic = bas.copy(lines = basKodlari),
                    varis = hedef.copy(lines = hedefKodlari),
                )
            }
        }
        YedekSonuc(direktDef.await(), yerelDef.await())
    }

    // Güncel seçimlere göre yer (plac) uçları için yürüme bacaklarını alternatiflere ekler.
    fun guncelSuslu(liste: List<YolAlternatifi>): List<YolAlternatifi> {
        val basOrijinal = baslangic
        val hedefOrijinal = varis
        val basDurak = baslangicDurak
        val hedefDurak = varisDurak
        val basY = if (
            basOrijinal != null && basDurak != null &&
            noktaPlacMi(basOrijinal) && baslangicYurumeM > 0
        ) {
            yurumeBacagiOlustur(
                fromAd = basOrijinal.name,
                fromLat = basOrijinal.lat,
                fromLng = basOrijinal.lng,
                toAd = basDurak.name.ifBlank { basDurak.code },
                toLat = basDurak.lat,
                toLng = basDurak.lng,
                mesafeM = baslangicYurumeM,
            )
        } else null
        val hedefY = if (
            hedefOrijinal != null && hedefDurak != null &&
            noktaPlacMi(hedefOrijinal) && varisYurumeM > 0
        ) {
            yurumeBacagiOlustur(
                fromAd = hedefDurak.name.ifBlank { hedefDurak.code },
                fromLat = hedefDurak.lat,
                fromLng = hedefDurak.lng,
                toAd = hedefOrijinal.name,
                toLat = hedefOrijinal.lat,
                toLng = hedefOrijinal.lng,
                mesafeM = varisYurumeM,
            )
        } else null
        return liste.map { yolAlternatifiniSusle(it, basY, hedefY) }
    }

    // K5: Konum varsa başlangıcı kacirdimYenidenRota ile aynı mantıkla (en yakın durak) otomatik doldur.
    var konumDolduruldu by remember { mutableStateOf(false) }
    LaunchedEffect(konum) {
        if (konumDolduruldu) return@LaunchedEffect
        val gercekKonum = konum?.takeIf { !it.izinYok && !it.ornekKonum } ?: return@LaunchedEffect
        konumDolduruldu = true
        val yakinlar = try {
            api.nearbyStops(gercekKonum.latitude, gercekKonum.longitude).data
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        if (baslangic != null || baslangicSorgu.isNotBlank()) return@LaunchedEffect
        val bulundu = yakinlar.firstNotNullOfOrNull { stop -> nearbyStopToYolNoktasi(stop) }
        if (bulundu != null) {
            baslangic = bulundu
            baslangicDurak = bulundu
            baslangicYurumeM = 0
            baslangicDurakMesaj = null
            baslangicCozuluyor = false
        }
    }

    LaunchedEffect(baslangicSorgu) {
        val ham = baslangicSorgu.trim()
        baslangicHata = null
        if (baslangic == null && ham.isNotEmpty()) {
            delay(ARAMA_GECIKME_MS)
            baslangicAraniyor = true
            try {
                baslangicSonuc = api.journeyPoints(ham).data
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                baslangicSonuc = emptyList()
                baslangicHata = apiHataMetni(context, e)
            } finally {
                baslangicAraniyor = false
            }
        } else {
            baslangicSonuc = emptyList()
        }
    }

    LaunchedEffect(varisSorgu) {
        val ham = varisSorgu.trim()
        varisHata = null
        if (varis == null && ham.isNotEmpty()) {
            delay(ARAMA_GECIKME_MS)
            varisAraniyor = true
            try {
                varisSonuc = api.journeyPoints(ham).data
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                varisSonuc = emptyList()
                varisHata = apiHataMetni(context, e)
            } finally {
                varisAraniyor = false
            }
        } else {
            varisSonuc = emptyList()
        }
    }

    LaunchedEffect(istekSayaci) {
        if (istekSayaci == 0) return@LaunchedEffect
        val bas = istekBaslangic ?: return@LaunchedEffect
        val hedef = istekVaris ?: return@LaunchedEffect
        yolDurumu = YolDurumu.Yukleniyor
        try {
            val sonuc = api.journeysRetry(bas.id, hedef.id, taze = istekTaze)
            if (istekBaslangic != bas || istekVaris != hedef) return@LaunchedEffect
            val hata = sonuc.data.hata
            val alternatifler = sonuc.data.alternatifler
            if (hata == null && alternatifler.isNotEmpty()) {
                yolDurumu = YolDurumu.Basarili(alternatifler = guncelSuslu(alternatifler))
            } else {
                val hataMetni = if (hata != null) {
                    sonuc.data.hataMesaji.ifBlank { context.getString(R.string.yol_servis_hatasi) }
                } else {
                    null
                }
                val yedek = yedekSonucuHazirla(bas, hedef)
                if (istekBaslangic != bas || istekVaris != hedef) return@LaunchedEffect
                yolDurumu = if (yedek.direkt.isNotEmpty() || yedek.yerel != null) {
                    YolDurumu.Basarili(
                        alternatifler = emptyList(),
                        hataMesaji = hataMetni,
                        direktHatlar = yedek.direkt,
                        yerelTahmin = yedek.yerel?.let { guncelSuslu(listOf(it)).first() },
                    )
                } else if (hata != null) {
                    YolDurumu.Hata(hataMetni.orEmpty())
                } else {
                    YolDurumu.Basarili(alternatifler = emptyList())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (istekBaslangic != bas || istekVaris != hedef) return@LaunchedEffect
            val hataMetni = apiHataMetni(context, e)
            val snap = api.journeySnapshot(bas.id, hedef.id)
            if (snap != null && snap.data.hata == null) {
                val zaman = snap.meta.zamanMs()
                yolDurumu = YolDurumu.Basarili(
                    alternatifler = guncelSuslu(snap.data.alternatifler),
                    bayatEtiket = context.getString(
                        R.string.bayat_veri_guncellenemedi_son,
                        saatMetni(zaman, dil.locale()),
                        hataMetni,
                    ),
                )
            } else {
                val yedek = try {
                    yedekSonucuHazirla(bas, hedef)
                } catch (e2: CancellationException) {
                    throw e2
                } catch (_: Exception) {
                    YedekSonuc(emptyList(), null)
                }
                if (istekBaslangic != bas || istekVaris != hedef) return@LaunchedEffect
                val hataCumlesi = context.getString(R.string.yol_bulunamadi, hataMetni)
                yolDurumu = if (yedek.direkt.isNotEmpty() || yedek.yerel != null) {
                    YolDurumu.Basarili(
                        alternatifler = emptyList(),
                        hataMesaji = hataCumlesi,
                        direktHatlar = yedek.direkt,
                        yerelTahmin = yedek.yerel?.let { guncelSuslu(listOf(it)).first() },
                    )
                } else {
                    YolDurumu.Hata(hataCumlesi)
                }
            }
        }
    }

    // Başarılı sonuç varken 60 sn'de bir taze (cache'siz) poll; rota/zaman imzası değişirse
    // sonuçlar güncellenir ve bilgi bandı gösterilir. Hata olursa mevcut sonuç korunur.
    val yolBasariliMi = yolDurumu is YolDurumu.Basarili
    val pollBaslangicId = istekBaslangic?.id
    val pollVarisId = istekVaris?.id
    LaunchedEffect(yolBasariliMi, pollBaslangicId, pollVarisId, lifecycleOwner) {
        if (!yolBasariliMi) return@LaunchedEffect
        val basId = pollBaslangicId ?: return@LaunchedEffect
        val hedefId = pollVarisId ?: return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (currentCoroutineContext().isActive) {
                delay(60_000L)
                try {
                    val sonuc = api.journeysRetry(basId, hedefId, taze = true)
                    if (sonuc.data.hata != null) continue
                    val mevcut = yolDurumu as? YolDurumu.Basarili ?: break
                    val yeni = sonuc.data.alternatifler
                    if (yolImzasi(mevcut.alternatifler) != yolImzasi(yeni)) {
                        yolDurumu = YolDurumu.Basarili(
                            alternatifler = guncelSuslu(yeni),
                            guncellemeEtiketi = context.getString(
                                R.string.rota_guncellendi,
                                saatMetni(sonuc.meta.zamanMs(), dil.locale()),
                            ),
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Poll hatası mevcut başarılı sonucu bozmaz; sonraki tur beklenir.
                }
            }
        }
    }

    fun yenidenDene() {
        istekTaze = true
        istekSayaci++
    }

    fun konumumSec() {
        if (konumumAraniyor) return
        val gercek = konum?.takeIf { !it.izinYok && !it.ornekKonum }
        if (gercek == null) {
            konumumHata = context.getString(R.string.konumum_bulunamadi)
            return
        }
        konumumAraniyor = true
        konumumHata = null
        kapsam.launch {
            val hedef = varis
            var bulunan: YolNoktasi? = null
            try {
                val yakinlar = api.nearbyStops(gercek.latitude, gercek.longitude).data
                val stop = yakinlar.firstNotNullOfOrNull { s ->
                    val id = s.busStopId.trim().toIntOrNull() ?: return@firstNotNullOfOrNull null
                    if (hedef != null && id == hedef.id) return@firstNotNullOfOrNull null
                    s
                }
                if (stop != null) {
                    val id = stop.busStopId.trim().toIntOrNull() ?: 0
                    val temel = YolNoktasi(
                        id = id,
                        code = stop.busStopCode,
                        name = stop.busStopName,
                        lat = stop.latitude,
                        lng = stop.longitude,
                    )
                    var hatlar: List<String>? = null
                    try {
                        hatlar = api.journeyPoints(temel.name).data
                            .firstOrNull { it.id == temel.id }?.lines
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        hatlar = null
                    }
                    bulunan = if (hatlar != null) temel.copy(lines = hatlar) else temel
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                bulunan = null
            }
            konumumAraniyor = false
            if (varis != hedef) return@launch
            val yeni = bulunan
            if (yeni == null) {
                konumumHata = context.getString(R.string.konumum_bulunamadi)
            } else {
                baslangic = yeni
                baslangicDurak = yeni
                baslangicYurumeM = 0
                baslangicDurakMesaj = null
                baslangicCozuluyor = false
                baslangicSorgu = ""
                baslangicSonuc = emptyList()
                baslangicHata = null
                istekBaslangic = null
                konumumHata = null
                yolDurumu = YolDurumu.Bos
                seciliAlt = 0
            }
        }
    }

    fun kacirdimYenidenRota() {
        if (kacirdimCalisiyor) return
        val gercekKonum = konum?.takeIf { !it.izinYok && !it.ornekKonum }
        fun baslangiciTemizleVeOdakla() {
            baslangic = null
            baslangicDurak = null
            baslangicYurumeM = 0
            baslangicDurakMesaj = null
            baslangicCozuluyor = false
            baslangicSorgu = ""
            baslangicSonuc = emptyList()
            baslangicHata = null
            istekBaslangic = null
            yolDurumu = YolDurumu.Bos
            seciliAlt = 0
            baslangicOdakla = true
        }
        if (gercekKonum == null) {
            konumumHata = context.getString(R.string.konumum_bulunamadi)
            baslangiciTemizleVeOdakla()
            return
        }
        kacirdimCalisiyor = true
        konumumHata = null
        kapsam.launch {
            val hedef = varis
            var bulundu: YolNoktasi? = null
            try {
                val yakinlar = api.nearbyStops(gercekKonum.latitude, gercekKonum.longitude).data
                bulundu = yakinlar.firstNotNullOfOrNull { stop ->
                    val id = stop.busStopId.trim().toIntOrNull() ?: return@firstNotNullOfOrNull null
                    if (hedef != null && id == hedef.id) return@firstNotNullOfOrNull null
                    YolNoktasi(
                        id = id,
                        code = stop.busStopCode,
                        name = stop.busStopName,
                        lat = stop.latitude,
                        lng = stop.longitude,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                bulundu = null
            }
            var zengin = bulundu
            val mevcut = zengin
            if (mevcut != null && mevcut.lines.isEmpty()) {
                try {
                    val eslesen = api.journeyPoints(mevcut.name).data
                        .firstOrNull { it.id == mevcut.id }
                    if (eslesen != null) zengin = mevcut.copy(lines = eslesen.lines)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Hat zenginleştirme başarısızsa temel durakla devam.
                }
            }
            kacirdimCalisiyor = false
            // nearbyStops beklenirken varış değiştiyse bayat hedefle rota başlatma.
            if (varis != hedef) return@launch
            val yeni = zengin
            if (yeni == null) {
                konumumHata = context.getString(R.string.konumum_bulunamadi)
                baslangiciTemizleVeOdakla()
            } else {
                baslangic = yeni
                baslangicDurak = yeni
                baslangicYurumeM = 0
                baslangicDurakMesaj = null
                baslangicCozuluyor = false
                baslangicSorgu = ""
                baslangicSonuc = emptyList()
                baslangicHata = null
                konumumHata = null
                if (hedef != null && hedef.id != yeni.id) {
                    istekBaslangic = yeni
                    istekVaris = hedef
                    istekTaze = true
                    seciliAlt = 0
                    istekSayaci++
                } else {
                    istekBaslangic = null
                    yolDurumu = YolDurumu.Bos
                }
            }
        }
    }

    fun baslangicSec(nokta: YolNoktasi) {
        baslangic = nokta
        baslangicSorgu = ""
        baslangicSonuc = emptyList()
        baslangicHata = null
        konumumHata = null
        istekBaslangic = null
        yolDurumu = YolDurumu.Bos
        seciliAlt = 0
        baslangicDurakMesaj = null
        baslangicYurumeM = 0
        if (!noktaPlacMi(nokta)) {
            baslangicDurak = nokta
            baslangicCozuluyor = false
            return
        }
        // K5: yer seçimi -> <=400 m en yakın durak (binis noktası) + yürüme bacağı.
        baslangicDurak = null
        baslangicCozuluyor = true
        kapsam.launch {
            val sonuc = yakinDurakCoz(nokta)
            if (baslangic != nokta) return@launch
            baslangicCozuluyor = false
            val durak = sonuc.durak
            if (durak != null) {
                baslangicDurak = durak
                baslangicYurumeM = sonuc.mesafeM
                baslangicDurakMesaj = context.getString(
                    R.string.en_yakin_durak_bilgi,
                    durak.name.ifBlank { durak.code },
                    sonuc.mesafeM,
                )
            } else {
                baslangicDurakMesaj = if (sonuc.hataMesaji != null) {
                    context.getString(R.string.arama_basarisiz, sonuc.hataMesaji)
                } else {
                    context.getString(R.string.yakinda_durak_yok_400, 400)
                }
            }
        }
    }

    fun varisSec(nokta: YolNoktasi) {
        varis = nokta
        varisSorgu = ""
        varisSonuc = emptyList()
        varisHata = null
        konumumHata = null
        istekVaris = null
        yolDurumu = YolDurumu.Bos
        seciliAlt = 0
        varisDurakMesaj = null
        varisYurumeM = 0
        if (!noktaPlacMi(nokta)) {
            varisDurak = nokta
            varisCozuluyor = false
            return
        }
        varisDurak = null
        varisCozuluyor = true
        kapsam.launch {
            val sonuc = yakinDurakCoz(nokta)
            if (varis != nokta) return@launch
            varisCozuluyor = false
            val durak = sonuc.durak
            if (durak != null) {
                varisDurak = durak
                varisYurumeM = sonuc.mesafeM
                varisDurakMesaj = context.getString(
                    R.string.en_yakin_durak_bilgi,
                    durak.name.ifBlank { durak.code },
                    sonuc.mesafeM,
                )
            } else {
                varisDurakMesaj = if (sonuc.hataMesaji != null) {
                    context.getString(R.string.arama_basarisiz, sonuc.hataMesaji)
                } else {
                    context.getString(R.string.yakinda_durak_yok_400, 400)
                }
            }
        }
    }

    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nasil_giderim), color = MetinRengi, fontWeight = FontWeight.Bold) },
                navigationIcon = { GeriButonu(onGeri) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            UcretBilgiCubugu()
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
            ) {
            item(key = "baslangic-baslik", contentType = "baslik") {
                BolumBasligi(stringResource(R.string.baslangic))
            }
            item(key = "baslangic-konumum", contentType = "buton") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { konumumSec() },
                        enabled = !konumumAraniyor,
                    ) {
                        if (konumumAraniyor) {
                            CircularProgressIndicator(
                                color = AcikMavi,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.konumum), color = AcikMavi)
                    }
                    if (konumumHata != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = konumumHata.orEmpty(),
                            color = UyariSari,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            if (baslangic == null) {
                item(key = "baslangic-alan", contentType = "alan") {
                    OutlinedTextField(
                        value = baslangicSorgu,
                        onValueChange = { baslangicSorgu = it },
                        placeholder = { Text(stringResource(R.string.durak_ara_ornek), color = SolukMetin) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .focusRequester(baslangicOdak),
                    )
                }
                when {
                    baslangicAraniyor && baslangicSonuc.isEmpty() -> item(
                        key = "baslangic-yukleniyor",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.araniyor), AcikMavi)
                    }

                    baslangicHata != null -> item(
                        key = "baslangic-hata",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.arama_basarisiz, baslangicHata.orEmpty()), HataKirmizi)
                    }

                    baslangicSorgu.isNotBlank() && baslangicSonuc.isEmpty() && !baslangicAraniyor -> item(
                        key = "baslangic-bos",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.durak_bulunamadi), AcikMavi)
                    }

                    baslangicSonuc.isNotEmpty() -> items(
                        items = baslangicSonuc.take(15),
                        key = { "bas-sonuc-${it.id}" },
                        contentType = { "yol-nokta" },
                    ) { nokta ->
                        YolNoktasiSatiri(nokta = nokta, onClick = { baslangicSec(nokta) })
                    }
                }
            } else {
                item(key = "baslangic-secili", contentType = "secili") {
                    val durakBulundu = baslangicDurak != null
                    SeciliNoktaSatiri(
                        nokta = baslangic!!,
                        onDegistir = {
                            baslangic = null
                            baslangicDurak = null
                            baslangicYurumeM = 0
                            baslangicDurakMesaj = null
                            baslangicCozuluyor = false
                            baslangicSorgu = ""
                            baslangicSonuc = emptyList()
                            baslangicHata = null
                            istekBaslangic = null
                            yolDurumu = YolDurumu.Bos
                            seciliAlt = 0
                        },
                        altMesaj = if (baslangicCozuluyor) {
                            stringResource(R.string.araniyor)
                        } else {
                            baslangicDurakMesaj
                        },
                        altUyari = !baslangicCozuluyor && baslangicDurakMesaj != null && !durakBulundu,
                    )
                }
            }

            item(key = "varis-baslik", contentType = "baslik") {
                BolumBasligi(stringResource(R.string.varis))
            }
            if (varis == null) {
                item(key = "varis-alan", contentType = "alan") {
                    OutlinedTextField(
                        value = varisSorgu,
                        onValueChange = { varisSorgu = it },
                        placeholder = { Text(stringResource(R.string.durak_ara_ornek), color = SolukMetin) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                when {
                    varisAraniyor && varisSonuc.isEmpty() -> item(
                        key = "varis-yukleniyor",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.araniyor), AcikMavi)
                    }

                    varisHata != null -> item(
                        key = "varis-hata",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.arama_basarisiz, varisHata.orEmpty()), HataKirmizi)
                    }

                    varisSorgu.isNotBlank() && varisSonuc.isEmpty() && !varisAraniyor -> item(
                        key = "varis-bos",
                        contentType = "durum",
                    ) {
                        KucukBilgi(stringResource(R.string.durak_bulunamadi), AcikMavi)
                    }

                    varisSonuc.isNotEmpty() -> items(
                        items = varisSonuc.take(15),
                        key = { "var-sonuc-${it.id}" },
                        contentType = { "yol-nokta" },
                    ) { nokta ->
                        YolNoktasiSatiri(nokta = nokta, onClick = { varisSec(nokta) })
                    }
                }
            } else {
                item(key = "varis-secili", contentType = "secili") {
                    val durakBulundu = varisDurak != null
                    SeciliNoktaSatiri(
                        nokta = varis!!,
                        onDegistir = {
                            varis = null
                            varisDurak = null
                            varisYurumeM = 0
                            varisDurakMesaj = null
                            varisCozuluyor = false
                            varisSorgu = ""
                            varisSonuc = emptyList()
                            varisHata = null
                            istekVaris = null
                            yolDurumu = YolDurumu.Bos
                            seciliAlt = 0
                        },
                        altMesaj = if (varisCozuluyor) {
                            stringResource(R.string.araniyor)
                        } else {
                            varisDurakMesaj
                        },
                        altUyari = !varisCozuluyor && varisDurakMesaj != null && !durakBulundu,
                    )
                }
            }

            item(key = "yer-degistir", contentType = "buton") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            val eskiBaslangic = baslangic
                            val eskiBaslangicDurak = baslangicDurak
                            val eskiBaslangicYurume = baslangicYurumeM
                            val eskiBaslangicMesaj = baslangicDurakMesaj
                            val eskiBaslangicCozuluyor = baslangicCozuluyor
                            baslangic = varis
                            baslangicDurak = varisDurak
                            baslangicYurumeM = varisYurumeM
                            baslangicDurakMesaj = varisDurakMesaj
                            baslangicCozuluyor = varisCozuluyor
                            varis = eskiBaslangic
                            varisDurak = eskiBaslangicDurak
                            varisYurumeM = eskiBaslangicYurume
                            varisDurakMesaj = eskiBaslangicMesaj
                            varisCozuluyor = eskiBaslangicCozuluyor
                            baslangicSorgu = ""
                            varisSorgu = ""
                            baslangicSonuc = emptyList()
                            varisSonuc = emptyList()
                            baslangicHata = null
                            varisHata = null
                            istekBaslangic = null
                            istekVaris = null
                            yolDurumu = YolDurumu.Bos
                            seciliAlt = 0
                        },
                        enabled = baslangic != null || varis != null,
                    ) {
                        Text(stringResource(R.string.yer_degistir), color = AcikMavi, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item(key = "yol-bul", contentType = "buton") {
                val baslangicUc = baslangicDurak ?: baslangic?.takeIf { !noktaPlacMi(it) }
                val varisUc = varisDurak ?: varis?.takeIf { !noktaPlacMi(it) }
                val ucHazir = baslangicUc != null && varisUc != null &&
                    !baslangicCozuluyor && !varisCozuluyor
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Button(
                        onClick = {
                            istekBaslangic = baslangicUc
                            istekVaris = varisUc
                            istekTaze = false
                            seciliAlt = 0
                            istekSayaci++
                        },
                        enabled = ucHazir && baslangicUc?.id != varisUc?.id,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.yol_bul))
                    }
                    if (ucHazir && baslangicUc?.id == varisUc?.id) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ayni_durak_olamaz),
                            color = UyariSari,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            when (val yd = yolDurumu) {
                YolDurumu.Bos -> Unit

                YolDurumu.Yukleniyor -> item(
                    key = "yol-yukleniyor",
                    contentType = "durum",
                ) {
                    KucukBilgi(stringResource(R.string.yol_araniyor), AcikMavi)
                }

                is YolDurumu.Hata -> {
                    item(
                        key = "yol-hata",
                        contentType = "durum",
                    ) {
                        YolHataKarti(
                            mesaj = yd.mesaj,
                            onTekrarDene = { yenidenDene() },
                        )
                    }
                    item(key = "yol-kacirdim", contentType = "buton") {
                        KacirdimButonu(
                            yukleniyor = kacirdimCalisiyor,
                            onClick = { kacirdimYenidenRota() },
                        )
                    }
                }

                is YolDurumu.Basarili -> {
                    item(key = "yol-kacirdim", contentType = "buton") {
                        KacirdimButonu(
                            yukleniyor = kacirdimCalisiyor,
                            onClick = { kacirdimYenidenRota() },
                        )
                    }
                    if (yd.hataMesaji != null) {
                        item(key = "yol-hata-bant", contentType = "uyari") {
                            BildirimCubugu(
                                metin = yd.hataMesaji,
                                renk = UyariSari,
                                arkaPlan = Palet.uyariArkaPlan,
                            )
                        }
                    }
                    if (yd.guncellemeEtiketi != null) {
                        item(key = "yol-guncelleme", contentType = "uyari") {
                            BildirimCubugu(
                                metin = yd.guncellemeEtiketi,
                                renk = AcikMavi,
                                arkaPlan = PanelRengi,
                            )
                        }
                    }
                    if (yd.bayatEtiket != null) {
                        item(key = "yol-bayat", contentType = "uyari") {
                            BildirimCubugu(
                                metin = yd.bayatEtiket,
                                renk = UyariSari,
                                arkaPlan = Palet.uyariArkaPlan,
                            )
                        }
                    }
                    // K6: direkt hat önerileri (API hata/boş yanıt verdiğinde hat kod kesişimi).
                    if (yd.direktHatlar.isNotEmpty()) {
                        item(key = "yol-direkt-baslik", contentType = "baslik") {
                            BolumBasligi(stringResource(R.string.yol_direkt_baslik))
                        }
                        items(
                            items = yd.direktHatlar,
                            key = { "direkt-${it.kod}" },
                            contentType = { "direkt-hat" },
                        ) { oneri ->
                            val hat = oneri.hat
                            DirektHatKarti(
                                oneri = oneri,
                                onTikla = hat?.let { seciliHat -> { onHatDetayAc(seciliHat) } },
                            )
                        }
                    }
                    // K8: yerel graf tahmini (RAPTOR değil, ≤1 aktarma, 400 m uçlar).
                    val yerel = yd.yerelTahmin
                    if (yerel != null) {
                        item(key = "yol-yerel-baslik", contentType = "baslik") {
                            BolumBasligi(stringResource(R.string.yerel_tahmin))
                        }
                        item(key = "yol-yerel", contentType = "yol-karti") {
                            YolAlternatifiKarti(
                                alternatif = yerel,
                                yolcuTipi = yolcuTipi,
                                etiket = stringResource(R.string.yerel_tahmin),
                            )
                        }
                    }
                    if (yd.alternatifler.isEmpty()) {
                        if (yd.direktHatlar.isEmpty() && yerel == null) {
                            item(key = "yol-bos", contentType = "durum") {
                                KucukBilgi(stringResource(R.string.rota_yok), UyariSari)
                            }
                            item(key = "yol-tekrar", contentType = "buton") {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    Button(
                                        onClick = { yenidenDene() },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(R.string.tekrar_dene))
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "yol-baslik", contentType = "baslik") {
                            BolumBasligi(stringResource(R.string.oneriler, yd.alternatifler.size))
                        }
                        // K4: 3'lü sıralama seçici (En erken varış / En az yürüme / En az aktarma).
                        item(key = "yol-siralama", contentType = "secim") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                YolSiralama.entries.forEach { secenek ->
                                    SecimCipi(
                                        metin = stringResource(yolSiralamaEtiketi(secenek)),
                                        secili = siralama == secenek,
                                        onClick = {
                                            siralama = secenek
                                            seciliAlt = 0
                                        },
                                        yogun = true,
                                    )
                                }
                            }
                        }
                        val sirali = yolAlternatifleriniSirala(yd.alternatifler, siralama)
                        val seciliGecerli = if (seciliAlt in sirali.indices) seciliAlt else -1
                        sirali.forEachIndexed { index, alternatif ->
                            item(key = "yol-$index", contentType = "yol-karti") {
                                YolAlternatifiKarti(
                                    alternatif = alternatif,
                                    yolcuTipi = yolcuTipi,
                                    secili = index == seciliGecerli,
                                    onClick = {
                                        seciliAlt = if (seciliGecerli == index) -1 else index
                                    },
                                )
                            }
                            // K7: seçili alternatifin altında ~260dp MapLibre rota haritası.
                            if (index == seciliGecerli) {
                                item(key = "yol-harita-$index", contentType = "harita") {
                                    YolHaritasi(
                                        alternatif = alternatif,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = 8.dp)
                                            .height(260.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun KacirdimButonu(yukleniyor: Boolean, onClick: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Button(
            onClick = onClick,
            enabled = !yukleniyor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (yukleniyor) {
                CircularProgressIndicator(
                    color = DugmeYazi,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(R.string.kacirdim_baska_rota))
        }
    }
}

@Composable
private fun SeciliNoktaSatiri(
    nokta: YolNoktasi,
    onDegistir: () -> Unit,
    altMesaj: String? = null,
    altUyari: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = nokta.name.ifBlank { stringResource(R.string.isimsiz_durak) },
                color = MetinRengi,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            val kodMetni = stringResource(R.string.kod_durak, nokta.code)
            val idMetni = stringResource(R.string.durak_no, nokta.id)
            val alt = if (noktaPlacMi(nokta)) {
                // Yer (plac) seçimi: kod yok; yalnızca kimlik/konum bilgisi.
                buildString {
                    if (nokta.lines.isNotEmpty()) {
                        append(nokta.lines.take(4).joinToString(", "))
                        if (nokta.lines.size > 4) append("…")
                        append(" • ")
                    }
                    append(idMetni)
                }
            } else {
                buildString {
                    if (nokta.code.isNotBlank()) append(kodMetni).append(" • ")
                    append(idMetni)
                }
            }
            Text(text = alt, color = if (noktaPlacMi(nokta)) SolukMetin else AcikMavi, fontSize = 12.sp)
            if (altMesaj != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = altMesaj,
                    color = if (altUyari) UyariSari else AcikMavi,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(onClick = onDegistir) {
            Text(stringResource(R.string.degistir), color = AcikMavi)
        }
    }
}

@Composable
private fun YolNoktasiSatiri(nokta: YolNoktasi, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nokta.name.ifBlank { stringResource(R.string.isimsiz_durak) },
                    color = MetinRengi,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val kodMetni = stringResource(R.string.kod_durak, nokta.code)
                val idMetni = stringResource(R.string.durak_no, nokta.id)
                val alt = buildString {
                    if (nokta.code.isNotBlank()) append(kodMetni).append(" • ")
                    append(idMetni)
                    if (nokta.lines.isNotEmpty()) {
                        append(" • ")
                        append(nokta.lines.take(4).joinToString(", "))
                        if (nokta.lines.size > 4) append("…")
                    }
                }
                Text(
                    text = alt,
                    color = SolukMetin,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

@Composable
private fun YolAlternatifiKarti(
    alternatif: YolAlternatifi,
    yolcuTipi: YolcuTipi,
    etiket: String? = null,
    secili: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val dil = LocalDurakDil.current
    val ucret = yolUcretiHesapla(alternatif.legs, yolcuTipi)
    val aktarmaRiskiDk = enKisaAktarmaDk(alternatif)
    val topluTasimaBacagi = ucret.binenBacakSayisi
    val aktarma = (topluTasimaBacagi - 1).coerceAtLeast(0)
    Surface(
        color = PanelRengi,
        shape = RoundedCornerShape(10.dp),
        border = if (secili) BorderStroke(1.dp, AcikMavi) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (etiket != null) {
                Surface(color = Mavi, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = etiket,
                        color = DugmeYazi,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sure_dk, alternatif.duration),
                    color = MetinRengi,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(color = Mavi, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (aktarma == 0) {
                            stringResource(R.string.aktarmasiz)
                        } else {
                            stringResource(R.string.aktarma, aktarma)
                        },
                        color = MetinRengi,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val ekBilgi = buildList {
                if (alternatif.walkingDistance > 0) {
                    add(context.getString(R.string.yurume_bilgi, alternatif.walkingDistance))
                }
                if (alternatif.waiting > 0) {
                    add(context.getString(R.string.bekleme_bilgi, alternatif.waiting))
                }
                if (alternatif.distance > 0) {
                    add(context.getString(R.string.mesafe_bilgi, alternatif.distance))
                }
                add(context.getString(R.string.ucret_bilgi_tl, ucretMetni(ucret.toplamKurus, dil.locale())))
            }.joinToString(" • ")
            if (ekBilgi.isNotBlank()) {
                Text(text = ekBilgi, color = AcikMavi, fontSize = 12.sp)
            }
            if (ucret.binenBacakSayisi > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (ucret.ucretsizAktarmaSayisi > 0) {
                        context.getString(
                            R.string.ucret_dokum_aktarmali,
                            ucret.binenBacakSayisi,
                            ucret.ucretsizAktarmaSayisi,
                        )
                    } else {
                        context.getString(R.string.ucret_dokum, ucret.binenBacakSayisi)
                    },
                    color = SolukMetin,
                    fontSize = 11.sp,
                )
            }
            if (aktarmaRiskiDk != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = context.getString(R.string.riskli_aktarma, aktarmaRiskiDk),
                    color = UyariSari,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            alternatif.legs.forEach { bacak ->
                val yurume = yolBacagiYurumeMi(bacak)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    if (yurume) {
                        Surface(
                            color = SolukMetin.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (bacak.distance > 0) {
                                    stringResource(R.string.yurume_mesafe, bacak.distance)
                                } else {
                                    stringResource(R.string.yurume)
                                },
                                color = Palet.metinYumusak,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        HatRozeti(bacak.line.code)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (yurume) {
                                stringResource(R.string.yurume)
                            } else {
                                bacak.line.name.ifBlank { bacak.line.code.ifBlank { "—" } }
                            },
                            color = MetinRengi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        val nereden = bacak.fromStop.name
                            .ifBlank { bacak.fromStop.display.ifBlank { "—" } }
                        val nereye = bacak.toStop.name
                            .ifBlank { bacak.toStop.display.ifBlank { "—" } }
                        Text(
                            text = "$nereden → $nereye",
                            color = AcikMavi,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        val bacakEk = buildList {
                            add(context.getString(R.string.sure_dk, bacak.duration))
                            if (!yurume && bacak.distance > 0) add("${bacak.distance} m")
                            if (bacak.line.stationCount > 0) {
                                add(context.getString(R.string.durak_sayisi_bilgi, bacak.line.stationCount))
                            }
                        }.joinToString(" • ")
                        Text(text = bacakEk, color = SolukMetin, fontSize = 11.sp)
                    }
                }
            }
            if (onClick != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (secili) R.string.yol_haritayi_gizle else R.string.haritada_goster,
                    ),
                    color = AcikMavi,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DirektHatKarti(
    oneri: DirektHatOnerisi,
    onTikla: (() -> Unit)?,
) {
    Surface(
        color = PanelRengi,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(if (onTikla != null) Modifier.clickable(onClick = onTikla) else Modifier),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.direkt_hat, oneri.kod),
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                HatRozeti(oneri.kod)
            }
            val hat = oneri.hat
            if (hat != null) {
                val alt = listOf(hat.name, hat.directionName)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (alt.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = alt,
                        color = AcikMavi,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val durakSayisi = oneri.durakSayisi
            if (durakSayisi != null && durakSayisi > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.durak_sayisi_bilgi, durakSayisi),
                    color = SolukMetin,
                    fontSize = 11.sp,
                )
            }
            if (hat != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.hat_detayi_ac),
                    color = AcikMavi,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CanliAraclarBolumu(
    araclar: List<Vehicle>?,
    hata: String?,
    sonGuncellemeMs: Long?,
    snapshotGosteriliyor: Boolean = false,
    tarifeTahmini: TarifeTahmini? = null,
    seciliAracAnahtari: String? = null,
    hedefEpochlar: Map<String, Long> = emptyMap(),
    simdiMs: Long = System.currentTimeMillis(),
    bayat: Boolean = false,
    onAracSec: (Vehicle) -> Unit = {},
) {
    val dil = LocalDurakDil.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.canli_araclar),
                color = MetinRengi,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (araclar != null) {
                Text(
                    text = stringResource(R.string.su_an_arac, araclar.size),
                    color = AcikMavi,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (sonGuncellemeMs != null) {
            if (bayat && hata == null) {
                // Ağ hatası olmasa bile son başarılı çekimden >45 sn geçtiyse bayat etiketi.
                BildirimCubugu(
                    metin = stringResource(
                        R.string.bayat_veri_son_guncelleme,
                        saatMetni(sonGuncellemeMs, dil.locale()),
                    ),
                    renk = UyariSari,
                    arkaPlan = Palet.uyariArkaPlan,
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.son_guncelleme,
                        saatMetni(sonGuncellemeMs, dil.locale()),
                    ),
                    color = SolukMetin,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        if (snapshotGosteriliyor && araclar != null) {
            Spacer(Modifier.height(4.dp))
            BildirimCubugu(
                metin = stringResource(R.string.son_basarili_arac),
                renk = UyariSari,
                arkaPlan = Palet.uyariArkaPlan,
            )
            Spacer(Modifier.height(4.dp))
        }
        if (araclar != null && hata != null) {
            Spacer(Modifier.height(6.dp))
            BildirimCubugu(
                metin = stringResource(R.string.bayat_araclar, hata.orEmpty()),
                renk = UyariSari,
                arkaPlan = Palet.uyariArkaPlan,
            )
        }
        when {
            araclar == null && hata == null -> {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaviMetin,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.araclar_getiriliyor), color = AcikMavi, fontSize = 14.sp)
                }
            }

            araclar == null -> {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.arac_bilgisi_alinamadi, hata.orEmpty()),
                        color = HataKirmizi,
                        fontSize = 13.sp,
                    )
                    if (tarifeTahmini != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                R.string.tarifeden_tahmin,
                                stringResource(tarifeGunRes(tarifeTahmini.gun)),
                            ),
                            color = AcikMavi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (tarifeTahmini.kalkisSaati != null) {
                                stringResource(R.string.sonraki_kalkis, tarifeTahmini.kalkisSaati)
                            } else {
                                stringResource(R.string.bugun_kalkis_yok)
                            },
                            color = MetinRengi,
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.kaynak_label,
                                if (tarifeTahmini.modelSurumu != null) {
                                    stringResource(R.string.tarife_kaynak_model, tarifeTahmini.modelSurumu)
                                } else {
                                    stringResource(R.string.tarife_kaynak_api)
                                },
                            ),
                            color = SolukMetin,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            araclar.isEmpty() -> {
                Text(
                    text = stringResource(R.string.arac_gorunmuyor),
                    color = AcikMavi,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            else -> {
                Spacer(Modifier.height(4.dp))
                araclar.forEach { arac ->
                    val anahtar = aracAnahtari(arac)
                    val kalanMetni = if (arac.timeToNearestStop > 0) {
                        hedefEpochlar[anahtar]?.let { kalanSureMetni(it, simdiMs, dil) }
                    } else {
                        null
                    }
                    AracSatiri(
                        arac = arac,
                        secili = seciliAracAnahtari == anahtar,
                        kalanMetni = kalanMetni,
                        onClick = { onAracSec(arac) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AracSatiri(
    arac: Vehicle,
    secili: Boolean = false,
    kalanMetni: String? = null,
    onClick: () -> Unit = {},
) {
    val baslik = arac.plate.ifBlank { arac.busNo.ifBlank { stringResource(R.string.arac) } }
    val konum = arac.location
    val konumMetni = if (konum != null) {
        String.format(
            Locale.getDefault(),
            "%.4f, %.4f",
            konum.latitude,
            konum.longitude,
        )
    } else {
        stringResource(R.string.konum_yok)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (secili) PanelRengi else Color.Transparent)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = baslik,
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.arac_hiz, arac.speed),
                    color = AcikMavi,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (arac.nextStopName.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.sonraki_durak, arac.nextStopName),
                    color = if (secili) MaviMetin else AcikMavi,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (kalanMetni != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.hedefe_kalan, kalanMetni),
                    color = if (secili) MaviMetin else AcikMavi,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (secili) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.secili_ilerleme),
                    color = MaviMetin,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(
                    R.string.onceki_konum,
                    arac.previousStopName.ifBlank { "—" },
                    konumMetni,
                ),
                color = SolukMetin,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

/**
 * P3: Seçili canlı aracın hat durakları üzerindeki ilerlemesi. Geçilen duraklar soluk,
 * sıradaki durak vurgulu; yatay kaydırılabilir nokta şeridi.
 */
@Composable
private fun HatIlerlemeCubugu(
    duraklar: List<LineStop>,
    ilerleme: HatIlerlemesi,
    arac: Vehicle,
) {
    val siradakiAd = ilerleme.siradakiIndex.takeIf { it in duraklar.indices }
        ?.let { duraklar[it].name }
        ?: "—"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
    ) {
        Text(
            text = stringResource(
                R.string.ilerleme_baslik,
                arac.plate.ifBlank { arac.busNo.ifBlank { stringResource(R.string.arac) } },
            ),
            color = MetinRengi,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.siradaki_durak, siradakiAd),
            color = MaviMetin,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(DurakOlcek.boslukS.dp))
        val n = duraklar.size
        // Araç noktası, geçilen son durak ile sıradaki durak arasında eğri üzerinde konumlanır.
        val hedefT = if (n <= 1) {
            0f
        } else {
            ((ilerleme.gecenSayisi - 0.5f).coerceIn(0f, (n - 1).toFloat())) / (n - 1).toFloat()
        }
        val aracAnahtar = aracAnahtari(arac)
        // Yalnızca veri güncellemesi hedefT'yi değiştirince 400 ms tek seferlik tween.
        val ilerlemeAnim = remember(aracAnahtar, n) { Animatable(hedefT) }
        LaunchedEffect(hedefT) {
            ilerlemeAnim.animateTo(hedefT, animationSpec = tween(durationMillis = 400))
        }
        val cizgiRenk = CizgiRengi
        val ilerlemeRenk = Mavi
        val vurguRenk = MaviMetin
        val gecmisRenk = CizgiRengi
        val solukRenk = SolukMetin
        val metinRenk = MetinRengi
        val aracRenk = UyariSari
        val aracIcRenk = Palet.ustBar
        val etiketKalemi = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
        val genislikDp = maxOf(340f, 96f + (n - 1).coerceAtLeast(0) * 96f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .width(genislikDp.dp)
                    .height(156.dp),
            ) {
                if (n == 0) return@Canvas
                val sol = 48.dp.toPx()
                val aralik = 96.dp.toPx()
                val tabanY = 64.dp.toPx()
                val dalgaAmp = 18.dp.toPx()
                // Şema noktaları: durak sırası korunur, hafif dalgalı yerleşim eğriyi görünür kılar.
                val noktalar = List(n) { i ->
                    val dalga = when (i % 4) {
                        1 -> dalgaAmp
                        3 -> -dalgaAmp
                        else -> 0f
                    }
                    EgriNoktasi(sol + i * aralik, tabanY + dalga)
                }
                val segmentler = catmullRomSegmentleri(noktalar)
                val tamYol = Path().apply {
                    if (segmentler.isNotEmpty()) {
                        moveTo(segmentler[0].baslangic.x, segmentler[0].baslangic.y)
                        segmentler.forEach { s ->
                            cubicTo(s.kontrol1.x, s.kontrol1.y, s.kontrol2.x, s.kontrol2.y, s.bitis.x, s.bitis.y)
                        }
                    }
                }
                drawPath(
                    path = tamYol,
                    color = cizgiRenk,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                val t = ilerlemeAnim.value.coerceIn(0f, 1f)
                if (segmentler.isNotEmpty() && t > 0f) {
                    val gecmisYol = Path()
                    val adim = 48
                    val ilk = egriNoktasi(segmentler, 0f)!!
                    gecmisYol.moveTo(ilk.x, ilk.y)
                    for (k in 1..adim) {
                        val p = egriNoktasi(segmentler, t * k / adim)!!
                        gecmisYol.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path = gecmisYol,
                        color = ilerlemeRenk,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                val etiketGenislik = 88.dp.toPx()
                val ilkSatirY = 124.dp.toPx()
                val satirAraligi = 13.sp.toPx()
                val etiketBoyutu = 10.sp.toPx()
                noktalar.forEachIndexed { index, nokta ->
                    val gecildi = index < ilerleme.gecenSayisi
                    val siradaki = index == ilerleme.siradakiIndex
                    val noktaRengi = when {
                        siradaki -> vurguRenk
                        gecildi -> gecmisRenk
                        else -> solukRenk
                    }
                    drawCircle(
                        color = noktaRengi,
                        radius = if (siradaki) 6.dp.toPx() else 4.dp.toPx(),
                        center = Offset(nokta.x, nokta.y),
                    )
                    val yaziRengi = when {
                        siradaki -> metinRenk
                        gecildi -> solukRenk.copy(alpha = 0.55f)
                        else -> solukRenk
                    }
                    etiketKalemi.color = yaziRengi.toArgb()
                    etiketKalemi.typeface = if (siradaki) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    etiketKalemi.textSize = etiketBoyutu
                    val ad = duraklar[index].name.ifBlank { duraklar[index].code }
                    val satirlar = ikiSatirMetin(etiketKalemi, ad, etiketGenislik)
                    satirlar.forEachIndexed { satirIndex, satir ->
                        drawContext.canvas.nativeCanvas.drawText(
                            satir,
                            nokta.x,
                            ilkSatirY + satirIndex * satirAraligi,
                            etiketKalemi,
                        )
                    }
                }
                val aracNoktasi = egriNoktasi(segmentler, t)
                if (aracNoktasi != null) {
                    drawCircle(
                        color = aracRenk,
                        radius = 8.dp.toPx(),
                        center = Offset(aracNoktasi.x, aracNoktasi.y),
                    )
                    drawCircle(
                        color = aracIcRenk,
                        radius = 3.dp.toPx(),
                        center = Offset(aracNoktasi.x, aracNoktasi.y),
                    )
                }
            }
        }
    }
}

/** Canvas etiketi için en fazla iki satırlık sığdırma (kelime sınırı, sığmayan "…" ile kırpılır). */
private fun ikiSatirMetin(paint: Paint, metin: String, azamiGenislik: Float): List<String> {
    val temiz = metin.trim().ifBlank { "—" }
    if (paint.measureText(temiz) <= azamiGenislik) return listOf(temiz)
    val kelimeler = temiz.split(Regex("\\s+"))
    if (kelimeler.size > 1) {
        var ilk = ""
        var kalanBaslangic = 0
        for (i in kelimeler.indices) {
            val deneme = if (ilk.isEmpty()) kelimeler[i] else "$ilk ${kelimeler[i]}"
            if (ilk.isEmpty() || paint.measureText(deneme) <= azamiGenislik) {
                ilk = deneme
                kalanBaslangic = i + 1
                if (paint.measureText(deneme) > azamiGenislik) break
            } else {
                break
            }
        }
        if (kalanBaslangic < kelimeler.size) {
            val kalan = kelimeler.subList(kalanBaslangic, kelimeler.size).joinToString(" ")
            return listOf(kirpMetin(paint, ilk, azamiGenislik), kirpMetin(paint, kalan, azamiGenislik))
        }
        return listOf(kirpMetin(paint, ilk, azamiGenislik))
    }
    return listOf(kirpMetin(paint, temiz, azamiGenislik))
}

private fun kirpMetin(paint: Paint, metin: String, azamiGenislik: Float): String {
    if (paint.measureText(metin) <= azamiGenislik) return metin
    var uzunluk = metin.length
    while (uzunluk > 1 && paint.measureText(metin.substring(0, uzunluk) + "…") > azamiGenislik) {
        uzunluk--
    }
    return metin.substring(0, uzunluk).trimEnd() + "…"
}

@Composable
private fun SeferSaatleriBolumu(
    seferler: List<TimetableEntry>?,
    hata: String?,
    yon: Int,
    seciliGun: GunTipi,
    onGunSec: (GunTipi) -> Unit,
    onTekrarDene: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        BolumBasligi(stringResource(R.string.sefer_saatleri))
        when {
            seferler == null && hata == null -> KucukBilgi(
                stringResource(R.string.sefer_saatleri_getiriliyor),
                AcikMavi,
            )

            seferler == null -> SatirHata(mesaj = hata.orEmpty(), onTekrarDene = onTekrarDene)

            seferler.isEmpty() -> KucukBilgi(stringResource(R.string.sefer_saati_yok), AcikMavi)

            else -> {
                // API aynı hat kodu için routeType 1/2 döndürüyor; yönle eşleşeni, yoksa ilkini al.
                val secilen = seferler.firstOrNull { it.routeType == yon } ?: seferler.first()
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GunTipi.entries.forEach { gun ->
                        SecimCipi(
                            metin = stringResource(gun.etiketRes),
                            secili = gun == seciliGun,
                            onClick = { onGunSec(gun) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val saatler = when (seciliGun) {
                    GunTipi.HAFTA_ICI -> secilen.lineSchedules.WORKDAY
                    GunTipi.CUMARTESI -> secilen.lineSchedules.SATURDAY
                    GunTipi.PAZAR -> secilen.lineSchedules.SUNDAY
                }
                if (saatler.isEmpty()) {
                    KucukBilgi(stringResource(R.string.bu_gun_sefer_yok), AcikMavi)
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = saatler) { saat ->
                            Surface(
                                color = PanelRengi,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = saat,
                                    color = MetinRengi,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HatDurakSatiri(stop: LineStop, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = PanelRengi,
                shape = CircleShape,
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (stop.sequenceNo > 0) stop.sequenceNo.toString() else "•",
                        color = AcikMavi,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.name.ifBlank { stringResource(R.string.isimsiz_durak) },
                    color = MetinRengi,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.kod_durak, stop.code.ifBlank { "—" }),
                    color = SolukMetin,
                    fontSize = 12.sp,
                )
            }
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

@Composable
private fun OtobusSatiri(
    bus: ApproachingBus,
    kalanMetni: String = "—",
    ilkToplamSn: Int,
) {
    // ETA halkası: ekran oturumunda ilk görülen toplam süreye göre kalan oran.
    // İlk toplam ebeveynde araç anahtarı bazında saklanır; satır poll'dan düşüp geri dönse de
    // sıfırlanmaz, böylece halka 1'e sıçramaz. Hesap saf fonksiyonda (etaHalkaOrani).
    val hedefOran = etaHalkaOrani(kalanSn = bus.timeToStop, ilkToplamSn = ilkToplamSn)
    // Darbe yalnızca veri değişince (timeToStop değişince) 1 sn tween; saniyelik geri sayım tetiklemez.
    val halka = remember { Animatable(hedefOran) }
    LaunchedEffect(bus.timeToStop) {
        halka.animateTo(hedefOran, animationSpec = tween(durationMillis = 1000))
    }
    val halkaRenk = MaviMetin
    val halkaZemin = CizgiRengi
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bus.busCode.ifBlank { "—" },
                        color = MaviMetin,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = bus.busName.ifBlank { stringResource(R.string.hat_bilgisi_yok) },
                        color = Palet.metinYumusak,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(DurakOlcek.boslukM.dp))
                Canvas(modifier = Modifier.size(44.dp)) {
                    val kalinlik = 3.dp.toPx()
                    drawArc(
                        color = halkaZemin,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = kalinlik, cap = StrokeCap.Round),
                    )
                    if (halka.value > 0f) {
                        drawArc(
                            color = halkaRenk,
                            startAngle = -90f,
                            sweepAngle = 360f * halka.value,
                            useCenter = false,
                            style = Stroke(width = kalinlik, cap = StrokeCap.Round),
                        )
                    }
                }
                Spacer(Modifier.width(DurakOlcek.boslukS.dp))
                Text(
                    text = kalanMetni,
                    color = MetinRengi,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.kalan_label,
                    bus.remainingDistance.ifBlank { "—" },
                    bus.nextStopName.ifBlank { "—" },
                ),
                color = AcikMavi,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.plaka_label, bus.plate.ifBlank { "—" }),
                color = SolukMetin,
                fontSize = 12.sp,
            )
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

/** Poll'dan düşen otobüsün 60 sn boyunca soluk kalan "az önce geçti" satırı. */
@Composable
private fun HayaletOtobusSatiri(bus: ApproachingBus) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bus.busCode.ifBlank { "—" },
                    color = Palet.metinYumusak,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = bus.busName.ifBlank { stringResource(R.string.hat_bilgisi_yok) },
                    color = SolukMetin,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.plaka_label, bus.plate.ifBlank { "—" }),
                    color = SolukMetin,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.az_once_gecti),
                color = SolukMetin,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        HorizontalDivider(color = CizgiRengi, thickness = 1.dp)
    }
}

@Composable
private fun DurakSimgesi(anahtar: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(DurakOlcek.koseKucuk.dp))
            .background(Palet.rozetRengi(anahtar)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Place,
            contentDescription = null,
            tint = Palet.rozetYazisi(),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun HatRozeti(code: String) {
    Surface(color = Palet.rozetRengi(code), shape = RoundedCornerShape(DurakOlcek.koseKucuk.dp)) {
        Text(
            text = code.ifBlank { "—" },
            color = Palet.rozetYazisi(),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = DurakOlcek.boslukM.dp, vertical = DurakOlcek.boslukXs.dp),
        )
    }
}

@Composable
private fun SecimCipi(
    metin: String,
    secili: Boolean,
    onClick: () -> Unit,
    yogun: Boolean = false,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (secili) Mavi else PanelRengi)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (yogun) 7.dp else 14.dp,
                vertical = if (yogun) 7.dp else 8.dp,
            ),
    ) {
        Text(
            text = metin,
            color = if (secili) DugmeYazi else AcikMavi,
            fontSize = if (yogun) 11.sp else 13.sp,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun FavoriYildizi(
    favoriMi: Boolean,
    onToggle: () -> Unit,
    pasifRenk: Color = SolukMetin,
) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = stringResource(
                if (favoriMi) R.string.favoriden_cikar else R.string.favorilere_ekle,
            ),
            tint = if (favoriMi) UyariSari else pasifRenk,
        )
    }
}

private fun paylasimSablonu(context: Context): PaylasimSablonu = PaylasimSablonu(
    durakKodlu = context.getString(R.string.paylasim_durak),
    durakKodsuz = context.getString(R.string.paylasim_durak_kodsuz),
    hat = context.getString(R.string.paylasim_hat),
    uygulamaAdi = context.getString(R.string.app_name),
)

@Composable
private fun GeriButonu(onGeri: () -> Unit) {
    IconButton(onClick = onGeri) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.geri),
            tint = MetinRengi,
        )
    }
}

@Composable
private fun BolumBasligi(metin: String) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
                .background(Palet.renkler.getOrNull(1) ?: Mavi),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = metin,
            color = MetinRengi,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AltBaslik(metin: String) {
    Text(
        text = metin,
        color = AcikMavi,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
    )
}

@Composable
private fun KucukBilgi(metin: String, renk: Color) {
    Text(
        text = metin,
        color = renk,
        fontSize = 14.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun SatirHata(mesaj: String, onTekrarDene: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = mesaj,
            color = HataKirmizi,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onTekrarDene) {
            Text(stringResource(R.string.tekrar_dene), color = AcikMavi, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun YolHataKarti(mesaj: String, onTekrarDene: () -> Unit) {
    Surface(
        color = PanelRengi,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = mesaj,
                color = HataKirmizi,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onTekrarDene) {
                Text(
                    text = stringResource(R.string.tekrar_dene),
                    color = AcikMavi,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun BildirimCubugu(metin: String, renk: Color, arkaPlan: Color) {
    Surface(color = arkaPlan, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = metin,
            color = renk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun YukleniyorGorunumu(mesaj: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = MaviMetin)
        Spacer(Modifier.height(14.dp))
        Text(text = mesaj, color = AcikMavi, fontSize = 15.sp)
    }
}

@Composable
private fun TamEkranHata(
    mesaj: String,
    onTekrarDene: () -> Unit,
    butonMetni: String? = null,
    butonAktif: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.veri_alinamadi),
            color = MetinRengi,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = mesaj,
            color = AcikMavi,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onTekrarDene, enabled = butonAktif) {
            Text(butonMetni ?: stringResource(R.string.tekrar_dene))
        }
    }
}

@Composable
private fun BosDurum(mesaj: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = mesaj,
            color = AcikMavi,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BosDurumKucuk(mesaj: String) {
    Text(
        text = mesaj,
        color = AcikMavi,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
    )
}

private fun SearchStop.toNearbyStop(): NearbyStop = NearbyStop(
    busStopId = id.trim(),
    busStopCode = stopCode,
    busStopName = name,
    latitude = latitude,
    longitude = longitude,
)

internal fun LineStop.toNearbyStop(): NearbyStop = NearbyStop(
    busStopId = id.trim(),
    busStopCode = code,
    busStopName = name,
    latitude = location.latitude,
    longitude = location.longitude,
)

internal fun ApiMeta.zamanMs(): Long {
    if (fetchedAt.isNotBlank()) {
        try {
            return OffsetDateTime.parse(fetchedAt).toInstant().toEpochMilli()
        } catch (_: Exception) {
            // Biçim beklenmedikse cihaz saatine düş.
        }
    }
    return System.currentTimeMillis()
}

internal fun cFallbackSorgusu(ham: String): String? {
    val eslesme = C_FALLBACK_REGEX.find(ham) ?: return null
    return "B/${eslesme.groupValues[1]}C"
}

internal fun yonAdi(context: Context, direction: Int): String = when (direction) {
    1 -> context.getString(R.string.yon_gidis)
    2 -> context.getString(R.string.yon_donus)
    else -> context.getString(R.string.yon_genel, direction)
}

internal fun favoriGrupAdRes(grup: String?): Int = when (favoriGrupNormalle(grup)) {
    FAVORI_GRUP_EV -> R.string.favori_grup_ev
    FAVORI_GRUP_OKUL -> R.string.favori_grup_okul
    else -> R.string.favori_grup_genel
}

internal fun favoriGrupFiltresiRes(filtre: FavoriGrupFiltresi): Int = when (filtre) {
    FavoriGrupFiltresi.TUMU -> R.string.favori_grup_tumu
    FavoriGrupFiltresi.GENEL -> R.string.favori_grup_genel
    FavoriGrupFiltresi.EV -> R.string.favori_grup_ev
    FavoriGrupFiltresi.OKUL -> R.string.favori_grup_okul
}

internal fun tarifeGunRes(gun: TarifeGunu): Int = when (gun) {
    TarifeGunu.HAFTA_ICI -> R.string.gun_hafta_ici
    TarifeGunu.CUMARTESI -> R.string.gun_cumartesi
    TarifeGunu.PAZAR -> R.string.gun_pazar
}

private fun varsayilanGun(): GunTipi = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.SATURDAY -> GunTipi.CUMARTESI
    Calendar.SUNDAY -> GunTipi.PAZAR
    else -> GunTipi.HAFTA_ICI
}

/** 429: sonraki tur gecikmesi max(15 sn, min(Retry-After, 60 sn)). Diğer hatalar: 15 sn. */
internal fun pollBeklemeMs(e: DurakHttpException): Long {
    if (e.httpCode != 429) return POLL_ARALIGI_MS
    val sn = (e.retryAfterSeconds ?: EN_KISA_BEKLEME_MS)
        .coerceIn(EN_KISA_BEKLEME_MS, EN_UZUN_BEKLEME_MS)
    return maxOf(POLL_ARALIGI_MS, sn * 1000L)
}

/**
 * Canlı araç satırı anahtarı: plate + lineId.
 * Plaka boşsa index'e değil içerik alanlarına dayalı sabit anahtar üretilir ("plakasiz-..." öneki
 * normal plaka anahtarlarıyla çakışmaz).
 */
private fun aracAnahtari(bus: ApproachingBus): String {
    val plaka = bus.plate.trim()
    val hat = bus.lineId.trim()
    if (plaka.isNotEmpty()) return "$plaka|$hat"
    return listOf(
        "plakasiz",
        hat,
        bus.busCode.trim(),
        bus.busName.trim(),
        bus.nextStopName.trim(),
        bus.timeToStop.toString(),
        bus.distanceToStop.toString(),
    ).joinToString("|")
}

/** Canlı hat aracı satırı anahtarı: plaka (yoksa içerik) + yön bilgisi. */
private fun aracAnahtari(arac: Vehicle): String {
    val plaka = arac.plate.trim()
    if (plaka.isNotEmpty()) return "$plaka|hat"
    return listOf(
        "plakasiz-arac",
        arac.busNo.trim(),
        arac.nextStopId.trim(),
        arac.nextStopName.trim(),
        arac.previousStopId.trim(),
        arac.previousStopName.trim(),
    ).joinToString("|")
}

internal fun mesafeMetni(mesafeMetre: Int, dil: Dil = Dil.TR): String = when {
    mesafeMetre < 0 -> "—"
    mesafeMetre < 1000 -> "$mesafeMetre m"
    else -> String.format(
        if (dil == Dil.EN) Locale.US else Locale.getDefault(),
        "%.1f km",
        mesafeMetre / 1000.0,
    )
}

internal fun saatMetni(zamanMs: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("HH:mm:ss", locale).format(Date(zamanMs))

internal fun tarihSaatMetni(zamanMs: Long, dil: Dil): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", dil.locale()).format(Date(zamanMs))

internal fun sicaklikMetni(deger: Double?): String =
    deger?.let { it.roundToInt().toString() } ?: "—"

private fun kalanBeklemeSn(bitisMs: Long, simdiMs: Long): Int {
    val kalan = bitisMs - simdiMs
    if (kalan <= 0L) return 0
    return ((kalan + 999L) / 1000L).toInt()
}

internal fun apiHataMetni(context: Context, e: Throwable): String = when (e) {
    is DurakHttpException -> when (e.httpCode) {
        429 -> {
            val sn = (e.retryAfterSeconds ?: EN_KISA_BEKLEME_MS)
                .coerceIn(EN_KISA_BEKLEME_MS, EN_UZUN_BEKLEME_MS)
            DurakDilYardimcisi.metin(context, R.string.hata_429, sn)
        }

        in 500..599 -> DurakDilYardimcisi.metin(context, R.string.hata_5xx, e.httpCode)
        else -> DurakDilYardimcisi.metin(context, R.string.hata_http, e.httpCode)
    }

    is IOException -> DurakDilYardimcisi.metin(context, R.string.hata_baglanti)
    is kotlinx.serialization.SerializationException ->
        DurakDilYardimcisi.metin(context, R.string.hata_cozumleme)
    else -> DurakDilYardimcisi.metin(context, R.string.hata_beklenmeyen, e.javaClass.simpleName)
}


private fun boyutMetni(bayt: Long): String = when {
    bayt >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bayt / 1_048_576.0)
    bayt >= 1024L -> String.format(Locale.US, "%.1f KB", bayt / 1024.0)
    else -> "$bayt B"
}

@Composable
private fun havaGunAdi(tarih: String, dil: Dil, bugunMu: Boolean): String {
    if (bugunMu) return stringResource(R.string.hava_gun_bugun)
    return remember(tarih, dil) {
        runCatching {
            val ad = LocalDate.parse(tarih).format(DateTimeFormatter.ofPattern("EEEE", dil.locale()))
            ad.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(dil.locale()) else ch.toString() }
        }.getOrDefault(tarih)
    }
}

@Composable
private fun RadyoNoktasi(secili: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(2.dp, if (secili) MaviMetin else SolukMetin, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (secili) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Mavi),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurakAyarlarEkrani(
    api: DurakApi,
    tema: DurakTemasi,
    dil: Dil,
    onTemaSec: (DurakTemasi) -> Unit,
    onDilSec: (Dil) -> Unit,
    havaOdak: Boolean,
    onGeri: () -> Unit,
) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val listeDurumu = rememberLazyListState()

    var offlineMeta by remember { mutableStateOf<OfflineModelBilgisi?>(null) }
    var offlineIndiriliyor by remember { mutableStateOf(false) }
    var offlineHata by remember { mutableStateOf(false) }
    var offlineOto by remember { mutableStateOf(AyarlarDeposu.cevrimdisiOto(context)) }
    var sesliAlarm by remember { mutableStateOf(AyarlarDeposu.sesliAlarm(context)) }

    var havaVerisi by remember { mutableStateOf<HavaVerisi?>(null) }
    var havaYukleniyor by remember { mutableStateOf(false) }
    var havaHata by remember { mutableStateOf(false) }
    var havaOto by remember { mutableStateOf(AyarlarDeposu.havaOto(context)) }

    // Veri durumu: yalnız ekran açılışında bir kez + "Yenile" ile tek kontrol; polling yok.
    var veriDurumuKontrol by remember { mutableIntStateOf(0) }
    var veriDurumu by remember { mutableStateOf<VeriDurumuOzet?>(null) }
    var sonBasariliVeriMs by remember { mutableStateOf<Long?>(null) }
    var veriDurumuKontrolEdiliyor by remember { mutableStateOf(false) }
    LaunchedEffect(veriDurumuKontrol) {
        veriDurumuKontrolEdiliyor = true
        val saglik = api.healthzDurumu()
        val son = api.sonBasariliVeriMs()
        sonBasariliVeriMs = son
        veriDurumu = veriDurumuTuret(System.currentTimeMillis(), son, saglik)
        offlineMeta = OfflineModelDeposu.metaBilgisi(context)
        veriDurumuKontrolEdiliyor = false
    }

    LaunchedEffect(Unit) {
        havaVerisi = withContext(Dispatchers.IO) { DurakHavaDeposu.oku(context) }
    }
    LaunchedEffect(havaOdak) {
        // 12 tema + dil + sesli alarm + veri durumu üstte: Hava bölümü 18. indeks.
        if (havaOdak) listeDurumu.scrollToItem(18)
    }

    Scaffold(
        containerColor = Lacivert,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.baslik_ayarlar),
                        color = MetinRengi,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = { GeriButonu(onGeri) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UstBarRengi,
                    titleContentColor = MetinRengi,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            state = listeDurumu,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item(key = "tema-baslik") {
                BolumBasligi(stringResource(R.string.ayarlar_tema))
            }
            items(
                items = DurakTemasi.entries,
                key = { "tema-${it.anahtar}" },
            ) { t ->
                val palet = t.palet
                val secili = t == tema
                // Seçili temada sabit belirgin kenarlık (animasyonlu halka genişliği yok).
                Surface(
                    color = if (secili) PanelRengi else UstBarRengi,
                    shape = RoundedCornerShape(DurakOlcek.koseBuyuk.dp),
                    border = if (secili) {
                        BorderStroke(2.dp, palet.birincil)
                    } else {
                        BorderStroke(1.dp, CizgiRengi.copy(alpha = 0.55f))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DurakOlcek.boslukL.dp, vertical = DurakOlcek.boslukXs.dp)
                        .clip(RoundedCornerShape(DurakOlcek.koseBuyuk.dp))
                        .clickable { if (!secili) onTemaSec(t) },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = DurakOlcek.boslukM.dp, vertical = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadyoNoktasi(secili = secili)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(temaAdRes(t)),
                                color = MetinRengi,
                                fontSize = 14.sp,
                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            listOf(palet.birincil, palet.arkaPlan, palet.yuzey, palet.ustBar).forEach { renk ->
                                Box(
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(renk)
                                        .border(1.dp, CizgiRengi, CircleShape),
                                )
                            }
                        }
                        Spacer(Modifier.height(DurakOlcek.boslukS.dp))
                        // Statik tema önizleme şeridi: o temanın ana renklerinden gradyan.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(DurakOlcek.koseHapYuzde))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            palet.birincil,
                                            palet.vurguMetin,
                                            palet.panel,
                                            palet.arkaPlan,
                                        ),
                                    ),
                                ),
                        )
                    }
                }
            }
            item(key = "dil-baslik") {
                BolumBasligi(stringResource(R.string.ayarlar_dil))
            }
            item(key = "dil-secim") {
                Surface(
                    color = UstBarRengi,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dil.entries.forEach { d ->
                            val secili = d == dil
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { if (!secili) onDilSec(d) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadyoNoktasi(secili = secili)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (d == Dil.TR) R.string.dil_tr else R.string.dil_en,
                                    ),
                                    color = MetinRengi,
                                    fontSize = 14.sp,
                                    fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "sesli-alarm") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ayarlar_sesli_alarm),
                            color = MetinRengi,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = stringResource(R.string.ayarlar_sesli_alarm_aciklama),
                            color = SolukMetin,
                            fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = sesliAlarm,
                        onCheckedChange = { yeni ->
                            sesliAlarm = yeni
                            AyarlarDeposu.sesliAlarmKaydet(context, yeni)
                        },
                    )
                }
            }
            item(key = "veri-durumu") {
                Column {
                    BolumBasligi(stringResource(R.string.ayarlar_veri_durumu))
                    val ozet = veriDurumu
                    if (ozet != null) {
                        Text(
                            text = stringResource(
                                if (ozet.apiSaglik) {
                                    R.string.veri_durumu_api_saglikli
                                } else {
                                    R.string.veri_durumu_api_erisilemiyor
                                },
                            ),
                            color = if (ozet.apiSaglik) AcikMavi else HataKirmizi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        val son = sonBasariliVeriMs
                        Text(
                            text = if (son != null) {
                                stringResource(R.string.veri_durumu_son_veri, tarihSaatMetni(son, dil))
                            } else {
                                stringResource(R.string.veri_durumu_son_veri_yok)
                            },
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        val yasSn = ((ozet.yasMs ?: 0L) / 1000L).toInt()
                        Text(
                            text = when (ozet.tazelik) {
                                VeriTazeligi.YOK -> stringResource(R.string.veri_durumu_tazelik_yok)
                                VeriTazeligi.TAZE -> stringResource(
                                    R.string.veri_durumu_tazelik_taze,
                                    sureMetni(yasSn, dil),
                                )
                                VeriTazeligi.BAYAT -> stringResource(
                                    R.string.veri_durumu_tazelik_bayat,
                                    sureMetni(yasSn, dil),
                                )
                            },
                            color = if (ozet.tazelik == VeriTazeligi.BAYAT) UyariSari else SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    } else if (!veriDurumuKontrolEdiliyor) {
                        Text(
                            text = stringResource(R.string.veri_durumu_api_bilinmiyor),
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                    val meta = offlineMeta
                    Text(
                        text = if (meta != null) {
                            stringResource(
                                R.string.veri_durumu_offline,
                                meta.modelVersion,
                                tarihSaatMetni(meta.guncellemeMs, dil),
                            )
                        } else {
                            stringResource(R.string.veri_durumu_offline_yok)
                        },
                        color = SolukMetin,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { veriDurumuKontrol++ },
                            enabled = !veriDurumuKontrolEdiliyor,
                        ) {
                            if (veriDurumuKontrolEdiliyor) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = DugmeYazi,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.veri_durumu_kontrol_ediliyor))
                            } else {
                                Text(stringResource(R.string.veri_durumu_yenile))
                            }
                        }
                    }
                }
            }
            item(key = "cevrimdisi") {
                Column {
                    BolumBasligi(stringResource(R.string.ayarlar_cevrimdisi))
                    val meta = offlineMeta
                    if (meta != null) {
                        Text(
                            text = stringResource(
                                R.string.cevrimdisi_ozet,
                                meta.modelVersion,
                                boyutMetni(meta.sizeBytes),
                                tarihSaatMetni(meta.guncellemeMs, dil),
                            ),
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.cevrimdisi_yok),
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                if (!offlineIndiriliyor) {
                                    kapsam.launch {
                                        offlineIndiriliyor = true
                                        offlineHata = false
                                        val basarili = try {
                                            OfflineModelDeposu.guncelle(context)
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (_: Throwable) {
                                            false
                                        }
                                        offlineMeta = OfflineModelDeposu.metaBilgisi(context)
                                        offlineIndiriliyor = false
                                        offlineHata = !basarili
                                    }
                                }
                            },
                            enabled = !offlineIndiriliyor,
                        ) {
                            if (offlineIndiriliyor) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = DugmeYazi,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.cevrimdisi_indiriliyor))
                            } else {
                                Text(stringResource(R.string.cevrimdisi_indir))
                            }
                        }
                    }
                    if (offlineHata) {
                        Text(
                            text = stringResource(R.string.cevrimdisi_hata),
                            color = HataKirmizi,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.cevrimdisi_oto),
                            color = MetinRengi,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = offlineOto,
                            onCheckedChange = { yeni ->
                                offlineOto = yeni
                                AyarlarDeposu.cevrimdisiOtoKaydet(context, yeni)
                                DurakHavaYonetici.periyodikPlanla(context)
                            },
                        )
                    }
                }
            }
            item(key = "hava") {
                Column {
                    BolumBasligi(stringResource(R.string.ayarlar_hava))
                    val veri = havaVerisi
                    if (veri != null) {
                        Text(
                            text = stringResource(R.string.hava_guncelleme, tarihSaatMetni(veri.fetchedAtMs, dil)),
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        Text(
                            text = stringResource(
                                if (veri.kayitliKonum) R.string.hava_konum_kayitli else R.string.hava_konum_merkez,
                            ),
                            color = SolukMetin,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        AltBaslik(stringResource(R.string.hava_7gun))
                        veri.gunler.forEachIndexed { index, gun ->
                            val tur = havaTuru(gun.kod)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = havaGunAdi(gun.tarih, dil, bugunMu = index == 0),
                                    color = MetinRengi,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.width(88.dp),
                                )
                                Text(text = havaTuruSimge(tur), fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(havaTuruMetinRes(tur)),
                                        color = MetinRengi,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.hava_max_min,
                                            sicaklikMetni(gun.maxC),
                                            sicaklikMetni(gun.minC),
                                        ) + " • " + (
                                            gun.yagis?.let { stringResource(R.string.hava_yagis, it) } ?: "—"
                                            ),
                                        color = AcikMavi,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.hava_veri_yok),
                            color = SolukMetin,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                if (!havaYukleniyor) {
                                    kapsam.launch {
                                        havaYukleniyor = true
                                        havaHata = false
                                        val id = DurakHavaYonetici.manuelHavaYenile(context)
                                        val basarili = withTimeoutOrNull(40_000L) {
                                            DurakHavaYonetici.manuelSonucBekle(context, id)
                                        } ?: false
                                        havaVerisi = withContext(Dispatchers.IO) { DurakHavaDeposu.oku(context) }
                                        havaYukleniyor = false
                                        havaHata = !basarili
                                    }
                                }
                            },
                            enabled = !havaYukleniyor,
                        ) {
                            if (havaYukleniyor) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = DugmeYazi,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.hava_yukleniyor))
                            } else {
                                Text(stringResource(R.string.hava_yenile))
                            }
                        }
                    }
                    if (havaHata) {
                        Text(
                            text = stringResource(R.string.hava_hata),
                            color = HataKirmizi,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.hava_oto),
                            color = MetinRengi,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = havaOto,
                            onCheckedChange = { yeni ->
                                havaOto = yeni
                                AyarlarDeposu.havaOtoKaydet(context, yeni)
                                DurakHavaYonetici.periyodikPlanla(context)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DurakListeOnizleme() {
    MaterialTheme(colorScheme = DurakTemasi.varsayilan.palet.renkSemasi) {
        DurakTemaSaglayici(DurakTemasi.varsayilan, Dil.TR) {
        DurakListeEkrani(
            konum = KonumSonucu(37.583816, 36.926011, ornekKonum = true, izinYok = false),
            durum = ListeDurumu.Basarili(
                listOf(
                    NearbyStop("4732", "10101", "ULUCAMİİ", 18, 37.58387, 36.9262),
                    NearbyStop("4733", "10102", "KSÜ AVŞAR KAMPÜSÜ", 1250, 37.58, 36.92),
                ),
            ),
            favoriler = FavoriVerisi(
                stops = listOf(FavoriDurak("4732", "10101", "ULUCAMİİ")),
                lines = listOf(
                    FavoriHat(
                        id = 944,
                        code = "H/44",
                        name = "NECİP FAZIL ŞEHİR HASTANESİ - KARACASU TOKİ - ERKENEZ - KALEDİBİ (Gidiş)",
                        direction = 1,
                        directionName = "Gidiş",
                    ),
                ),
            ),
            onTekrarDene = {},
            onAramaAc = {},
            onYolculukAc = {},
            onDuyurularAc = {},
            onAyarlarAc = {},
            havaVerisi = null,
            onHavaAc = {},
            onDurakSec = {},
            onFavoriDurakToggle = {},
            onFavoriGrupDegistir = { _, _ -> },
            onFavoriHatSec = {},
            onFavoriHatKaldir = {},
        )
        }
    }
}
