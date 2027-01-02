package com.huseyin.durak46

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.floor
import kotlin.math.roundToInt

private const val HARITA_MIN_ZOOM = 11
private const val HARITA_MAX_ZOOM = 19
private const val HARITA_VARSAYILAN_ZOOM = 15.0
private const val HARITA_DURAK_MIN_ZOOM = 14
private const val HARITA_MARKER_LIMITI = 200
private const val HARITA_IDLE_GECIKME_MS = 500L
private const val HARITA_STIL_ZAMAN_ASIMI_MS = 15_000L

private const val KAYNAK_HAT = "durak46_hat"
private const val KAYNAK_HAT_DURAK = "durak46_hat_duraklari"
private const val KAYNAK_KUME = "durak46_kumeler"
private const val KAYNAK_DURAK_TEKIL = "durak46_duraklar"
private const val KAYNAK_ARAC = "durak46_araclar"
private const val KAYNAK_KONUM = "durak46_konum"

private const val KATMAN_HAT_ALTI = "durak46_hat_alti"
private const val KATMAN_HAT = "durak46_hat_cizgi"
private const val KATMAN_HAT_DURAK = "durak46_hat_duraklari"
private const val KATMAN_KUME_DAIRE = "durak46_kume_daire"
private const val KATMAN_KUME_SEMBOL = "durak46_kume_sembol"
private const val KATMAN_DURAK_TEKIL = "durak46_duraklar"
private const val KATMAN_ARAC = "durak46_araclar"
private const val KATMAN_KONUM = "durak46_konum"

// Ek (favori) hatlar: en fazla 4; her biri kendi kaynağı+katmanı, sabit ayırt edici renk.
private const val MAKS_EK_HAT = 4
private val EK_HAT_KAYNAKLARI = List(MAKS_EK_HAT) { "durak46_ekhat_$it" }
private val EK_HAT_KATMAN_ALTI = List(MAKS_EK_HAT) { "durak46_ekhat_alti_$it" }
private val EK_HAT_KATMANLARI = List(MAKS_EK_HAT) { "durak46_ekhat_cizgi_$it" }
private val EK_HAT_RENKLERI = listOf(
    0xFFFF9800.toInt(), // turuncu
    0xFF66BB6A.toInt(), // yeşil
    0xFFBA68C8.toInt(), // mor
    0xFFF06292.toInt(), // pembe
)

private const val IKON_DURAK = "durak46_ikon_durak"
private const val IKON_DURAK_SECILI = "durak46_ikon_durak_secili"
private const val IKON_HAT_DURAK = "durak46_ikon_hat_durak"
private const val IKON_ARAC = "durak46_ikon_arac"
private const val IKON_KONUM = "durak46_ikon_konum"

/** Haritada gösterilen hat bağlamı (lineId = yön; ör. H/44 Gidiş 944, Dönüş 9621). */
internal data class HaritaHatBaglami(
    val lineId: Int,
    val code: String,
    val name: String,
    val direction: Int,
    val directionName: String,
)

/** Haritada gösterilen araç + ait olduğu hat bağlamı (araç kartında hat kodu için). */
internal data class HaritaArac(
    val hat: HaritaHatBaglami,
    val arac: Vehicle,
)

/** Tek hattın son çekilen araç listesi; birleştirme girdisi. */
internal data class HatAracGrubu(
    val hat: HaritaHatBaglami,
    val araclar: List<Vehicle>,
)

/** Anahtar: hat yönü + araç plakası/no. Aynı plaka farklı/işletme hatlarında karışmaz. */
internal fun haritaAracAnahtari(hat: HaritaHatBaglami, arac: Vehicle): String =
    "${ekHatAnahtari(hat)}|${hat.code.trim()}|${vehicleAnahtari(arac)}"

internal fun haritaAracAnahtari(arac: HaritaArac): String =
    haritaAracAnahtari(arac.hat, arac.arac)

/**
 * Ana hat + etkin ek hatların araç listelerini tek listede, hat sırasını koruyarak birleştirir.
 * Birleştirmede anahtar hat yönü + araç anahtarıdır; böylece aynı plaka iki farklı hatta
 * görünse bile ara değerleme/interpolasyon yanlış aracı eşlemez.
 */
internal fun haritaAraclariBirlestir(gruplar: List<HatAracGrubu>): List<HaritaArac> {
    val gorulen = HashSet<String>()
    val sonuc = ArrayList<HaritaArac>()
    for (grup in gruplar) {
        for (ham in grup.araclar) {
            val arac = if (ham.lineCode.isBlank() && grup.hat.code.isNotBlank()) {
                ham.copy(lineCode = grup.hat.code)
            } else {
                ham
            }
            val anahtar = haritaAracAnahtari(grup.hat, arac)
            if (gorulen.add(anahtar)) sonuc.add(HaritaArac(grup.hat, arac))
        }
    }
    return sonuc
}

/** Haritanın o anki görünümü; merkez + zoom rememberSaveable'a kaydedilir, bbox in-bounds içindir. */
internal data class HaritaGorunum(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
    val zoomDouble: Double,
    val merkezLat: Double,
    val merkezLng: Double,
) {
    val zoom: Int get() = zoomDouble.toInt().coerceIn(HARITA_MIN_ZOOM, HARITA_MAX_ZOOM)

    fun gecerli(): Boolean =
        south.isFinite() && west.isFinite() && north.isFinite() && east.isFinite() &&
            merkezLat.isFinite() && merkezLng.isFinite() && zoomDouble.isFinite() &&
            south in -90.0..90.0 && north in -90.0..90.0 &&
            west in -180.0..180.0 && east in -180.0..180.0 &&
            south < north && west < east
}

/**
 * MapLibre kamera dinleyicisinden okunan görünüm/zoom state'i. Her sekme girişinde yeniden
 * yaratılır; kalıcı kamera bilgisi kök ekrandaki rememberSaveable state'lerindedir.
 */
@Stable
private class HaritaGorunumDurumu(ilkZoom: Int) {
    var gorunum by mutableStateOf<HaritaGorunum?>(null)
    var zoomInt by mutableIntStateOf(ilkZoom)

    /** Kamera bearing'i (0=kuzey yukarı). Pusula düğmesi bunu gösterir/döndürür. */
    var bearing by mutableDoubleStateOf(0.0)

    fun bearingiOku(map: MapLibreMap) {
        val b = map.cameraPosition.bearing
        if (b.isFinite()) {
            val normalized = ((b % 360.0) + 360.0) % 360.0
            if (kotlin.math.abs(normalized - bearing) > 0.5) bearing = normalized
        }
    }

    fun tazele(map: MapLibreMap) {
        bearingiOku(map)
        val g = haritaGorunumuOku(map) ?: return
        if (g != gorunum) {
            gorunum = g
            val yeniZoom = g.zoom
            if (yeniZoom != zoomInt) zoomInt = yeniZoom
        }
    }
}

private fun haritaGorunumuOku(map: MapLibreMap): HaritaGorunum? {
    val kamera = map.cameraPosition
    val hedef = kamera.target ?: return null
    val zoom = kamera.zoom
    if (!zoom.isFinite()) return null
    val sinirlar = runCatching { map.projection.visibleRegion.latLngBounds }.getOrNull()
        ?: return null
    val g = HaritaGorunum(
        south = sinirlar.latitudeSouth,
        west = sinirlar.longitudeWest,
        north = sinirlar.latitudeNorth,
        east = sinirlar.longitudeEast,
        zoomDouble = zoom.coerceIn(HARITA_MIN_ZOOM.toDouble(), HARITA_MAX_ZOOM.toDouble()),
        merkezLat = hedef.latitude,
        merkezLng = hedef.longitude,
    )
    return g.takeIf { it.gecerli() }
}

private fun baslangicKamerasi(lat: Double, lng: Double, zoom: Double): CameraPosition =
    CameraPosition.Builder()
        .target(LatLng(lat, lng))
        .zoom(zoom)
        .bearing(0.0)
        .tilt(0.0)
        .build()

private fun gecerliKonum(lat: Double, lng: Double): Boolean =
    lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0

private fun bosOzellikler(): FeatureCollection = FeatureCollection.fromFeatures(emptyList())

/**
 * OpenFreeMap koyu stilinin üzerine Durak46 GeoJSON kaynak/katmanlarını ekler; yalnızca
 * stil tam yüklendikten sonra çağrılır. Marker ikonları Canvas bitmap'lerinden bir kez yüklenir.
 */
private fun haritaKatmanlariniKur(style: Style, ikonlar: HaritaIkonlari, palet: TemaPaleti) {
    style.addImage(IKON_DURAK, ikonlar.durak)
    style.addImage(IKON_DURAK_SECILI, ikonlar.seciliDurak)
    style.addImage(IKON_HAT_DURAK, ikonlar.hatDurak)
    style.addImage(IKON_ARAC, ikonlar.arac)
    style.addImage(IKON_KONUM, ikonlar.konum)

    style.addSource(GeoJsonSource(KAYNAK_HAT, bosOzellikler()))
    style.addSource(GeoJsonSource(KAYNAK_HAT_DURAK, bosOzellikler()))
    style.addSource(GeoJsonSource(KAYNAK_KUME, bosOzellikler()))
    style.addSource(GeoJsonSource(KAYNAK_DURAK_TEKIL, bosOzellikler()))
    style.addSource(GeoJsonSource(KAYNAK_ARAC, bosOzellikler()))
    style.addSource(GeoJsonSource(KAYNAK_KONUM, bosOzellikler()))
    EK_HAT_KAYNAKLARI.forEach { style.addSource(GeoJsonSource(it, bosOzellikler())) }

    // Alt katman: geniş kontrast hale; üst katman: tema vurgu rengiyle kalın rota çizgisi.
    style.addLayer(
        LineLayer(KATMAN_HAT_ALTI, KAYNAK_HAT).withProperties(
            PropertyFactory.lineColor(palet.haritaHatHalo.argbInt()),
            PropertyFactory.lineOpacity(0.85f),
            PropertyFactory.lineWidth(10f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        LineLayer(KATMAN_HAT, KAYNAK_HAT).withProperties(
            PropertyFactory.lineColor(palet.haritaHat.argbInt()),
            PropertyFactory.lineWidth(6f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    // Ek hatlar: ana hattın altında, sabit renkler; halo beyaz yarı saydam kontrast verir.
    EK_HAT_KAYNAKLARI.forEachIndexed { i, kaynak ->
        style.addLayer(
            LineLayer(EK_HAT_KATMAN_ALTI[i], kaynak).withProperties(
                PropertyFactory.lineColor(AndroidColor.WHITE),
                PropertyFactory.lineOpacity(0.55f),
                PropertyFactory.lineWidth(8f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
        style.addLayer(
            LineLayer(EK_HAT_KATMANLARI[i], kaynak).withProperties(
                PropertyFactory.lineColor(EK_HAT_RENKLERI[i]),
                PropertyFactory.lineWidth(4.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }
    style.addLayer(
        SymbolLayer(KATMAN_HAT_DURAK, KAYNAK_HAT_DURAK).withProperties(
            PropertyFactory.iconImage(IKON_HAT_DURAK),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        CircleLayer(KATMAN_KUME_DAIRE, KAYNAK_KUME).withProperties(
            PropertyFactory.circleRadius(16f),
            PropertyFactory.circleColor(palet.haritaKume.argbInt()),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleStrokeColor(palet.haritaKumeCizgi.argbInt()),
        ),
    )
    style.addLayer(
        SymbolLayer(KATMAN_KUME_SEMBOL, KAYNAK_KUME).withProperties(
            PropertyFactory.textField(Expression.get("etiket")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textColor(AndroidColor.WHITE),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_CENTER),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true),
        ),
    )
    style.addLayer(
        SymbolLayer(KATMAN_DURAK_TEKIL, KAYNAK_DURAK_TEKIL).withProperties(
            PropertyFactory.iconImage(
                Expression.switchCase(
                    Expression.eq(Expression.get("secili"), 1),
                    Expression.literal(IKON_DURAK_SECILI),
                    Expression.literal(IKON_DURAK),
                ),
            ),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        SymbolLayer(KATMAN_ARAC, KAYNAK_ARAC).withProperties(
            PropertyFactory.iconImage(IKON_ARAC),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconRotate(Expression.get("bearing")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        SymbolLayer(KATMAN_KONUM, KAYNAK_KONUM).withProperties(
            PropertyFactory.iconImage(IKON_KONUM),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
}

private fun Style.geojsonGuncelle(kaynakId: String, ozellikler: List<Feature>) {
    getSourceAs<GeoJsonSource>(kaynakId)?.setGeoJson(FeatureCollection.fromFeatures(ozellikler))
}

private fun durakOzellikleri(
    duraklar: List<InBoundsStop>?,
    zoom: Int,
    seciliDurakId: String?,
): Pair<List<Feature>, List<Feature>> {
    val kumeler = haritaKumeleri(duraklar.orEmpty(), zoom)
    val tekiller = ArrayList<Feature>(kumeler.size)
    val kumeOzellikleri = ArrayList<Feature>()
    for (kume in kumeler) {
        if (kume.adet == 1) {
            val stop = kume.duraklar.first()
            val lat = stop.location.latitude
            val lng = stop.location.longitude
            if (!gecerliKonum(lat, lng)) continue
            tekiller.add(
                Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
                    addStringProperty("id", stop.busStopId)
                    addStringProperty("code", stop.busStopCode)
                    addStringProperty("name", stop.name)
                    addNumberProperty("lat", lat)
                    addNumberProperty("lng", lng)
                    addNumberProperty("secili", if (stop.busStopId == seciliDurakId) 1 else 0)
                },
            )
        } else {
            val lat = kume.latitude
            val lng = kume.longitude
            if (!gecerliKonum(lat, lng)) continue
            kumeOzellikleri.add(
                Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
                    addNumberProperty("adet", kume.adet)
                    addStringProperty("etiket", if (kume.adet > 999) "999" else kume.adet.toString())
                    addNumberProperty("lat", lat)
                    addNumberProperty("lng", lng)
                },
            )
        }
    }
    return tekiller to kumeOzellikleri
}

private fun hatSekliOzellikleri(noktalar: List<ShapePoint>?): List<Feature> {
    val gecerli = noktalar.orEmpty().mapNotNull { nokta ->
        if (!gecerliKonum(nokta.latitude, nokta.longitude)) return@mapNotNull null
        Point.fromLngLat(nokta.longitude, nokta.latitude)
    }
    if (gecerli.size < 2) return emptyList()
    return listOf(Feature.fromGeometry(LineString.fromLngLats(gecerli)))
}

private fun hatDuraklariOzellikleri(duraklar: List<LineStop>?): List<Feature> =
    duraklar.orEmpty().mapNotNull { stop ->
        val lat = stop.location.latitude
        val lng = stop.location.longitude
        if (!gecerliKonum(lat, lng)) return@mapNotNull null
        Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
            addStringProperty("id", stop.id)
            addStringProperty("code", stop.code)
            addStringProperty("name", stop.name)
            addNumberProperty("lat", lat)
            addNumberProperty("lng", lng)
        }
    }

/**
 * Araçları ait oldukları hattın şekli üzerine yerleştirir (shape-snap). Şekli olmayan
 * hatlarda/araçlarda ham konum korunur; ana hat dışındaki ek hatlarda durak listesi
 * olmadığından kelepçeleme yalnız ana hatta uygulanır.
 */
private fun araclariSekleYerlestir(
    araclar: List<HaritaArac>,
    sekiller: Map<String, List<ShapePoint>>,
    duraklar: Map<String, List<LineStop>>,
): List<HaritaArac> = araclar.map { haritaArac ->
    val anahtar = ekHatAnahtari(haritaArac.hat)
    val sekil = sekiller[anahtar] ?: return@map haritaArac
    haritaArac.copy(
        arac = araciSekleYerlestir(
            arac = haritaArac.arac,
            sekil = sekil,
            duraklar = duraklar[anahtar].orEmpty(),
        ),
    )
}

private fun aracOzellikleri(araclar: List<HaritaArac>?): List<Feature> =
    araclar.orEmpty().mapIndexedNotNull { idx, haritaArac ->
        val arac = haritaArac.arac
        val konum = arac.location ?: return@mapIndexedNotNull null
        val lat = konum.latitude
        val lng = konum.longitude
        if (!gecerliKonum(lat, lng)) return@mapIndexedNotNull null
        Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
            addNumberProperty("idx", idx)
            addNumberProperty("bearing", arac.directionAngle.toDouble())
            // Özelliklerde araç anahtarı + hat kodu taşınır; tıklama güncel listeyle
            // anahtar üzerinden eşleşir (çoklu hatta indeks kaymasına karşı).
            addStringProperty("key", haritaAracAnahtari(haritaArac))
            addStringProperty(
                "line",
                haritaArac.arac.lineCode.ifBlank { haritaArac.hat.code },
            )
        }
    }

/**
 * İki ardışık araç konumunu oran (0..1) ile ara değerler. 15 sn'lik polling adımlarında
 * marker'ın teleport yapması yerine kısa kayma animasyonu için saf (test edilebilir) yardımcı.
 * Konumlardan biri geçersizse yeni konum aynen döner.
 */
internal fun araciAraDegerle(eski: Vehicle, yeni: Vehicle, oran: Double): Vehicle {
    val o = oran.coerceIn(0.0, 1.0)
    val eskiKonum = eski.location ?: return yeni
    val yeniKonum = yeni.location ?: return yeni
    if (!gecerliKonum(eskiKonum.latitude, eskiKonum.longitude) ||
        !gecerliKonum(yeniKonum.latitude, yeniKonum.longitude)
    ) {
        return yeni
    }
    return yeni.copy(
        location = LineStopLocation(
            latitude = eskiKonum.latitude + (yeniKonum.latitude - eskiKonum.latitude) * o,
            longitude = eskiKonum.longitude + (yeniKonum.longitude - eskiKonum.longitude) * o,
        ),
    )
}

private fun konumOzellikleri(konum: KonumSonucu?): List<Feature> {
    val k = konum ?: return emptyList()
    if (!gecerliKonum(k.latitude, k.longitude)) return emptyList()
    return listOf(Feature.fromGeometry(Point.fromLngLat(k.longitude, k.latitude)))
}

private fun ozelliktenDurak(ozellik: Feature): NearbyStop? {
    val id = ozellik.getStringProperty("id")?.takeIf { it.isNotBlank() } ?: return null
    val lat = ozellik.getNumberProperty("lat")?.toDouble() ?: return null
    val lng = ozellik.getNumberProperty("lng")?.toDouble() ?: return null
    if (!gecerliKonum(lat, lng)) return null
    return NearbyStop(
        busStopId = id,
        busStopCode = ozellik.getStringProperty("code").orEmpty(),
        busStopName = ozellik.getStringProperty("name").orEmpty(),
        latitude = lat,
        longitude = lng,
    )
}

/** MapLibre style image olarak eklenen Canvas bitmap ikonları (tema paletinden renklenir). */
internal class HaritaIkonlari(context: Context, private val palet: TemaPaleti) {
    private val resources = context.resources
    private val yogunluk = resources.displayMetrics.density
    private val yogunlukDpi = resources.displayMetrics.densityDpi

    val durak: Bitmap by lazy { durakCiz(secili = false) }
    val seciliDurak: Bitmap by lazy { durakCiz(secili = true) }
    val hatDurak: Bitmap by lazy {
        noktaCiz(
            capDp = 10f,
            dolgu = palet.haritaHatDurak.argbInt(),
            cizgi = AndroidColor.WHITE,
            cizgiDp = 1.5f,
        )
    }
    val konum: Bitmap by lazy {
        noktaCiz(
            capDp = 12f,
            dolgu = palet.haritaHat.argbInt(),
            cizgi = AndroidColor.WHITE,
            cizgiDp = 2.5f,
        )
    }
    val arac: Bitmap by lazy { aracCiz() }

    private fun dp(deger: Float): Float = deger * yogunluk

    private fun yeniBitmap(boyutDp: Float, cizim: (Canvas, Float) -> Unit): Bitmap {
        val px = dp(boyutDp).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        bitmap.density = yogunlukDpi
        val canvas = Canvas(bitmap)
        cizim(canvas, px / 2f)
        return bitmap
    }

    private fun durakCiz(secili: Boolean): Bitmap = yeniBitmap(if (secili) 42f else 32f) { canvas, m ->
        val dolgu = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palet.haritaDurak.argbInt()
            style = Paint.Style.FILL
        }
        if (secili) {
            val halka = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palet.haritaDurakHalka.argbInt()
                style = Paint.Style.STROKE
                strokeWidth = dp(3f)
            }
            canvas.drawCircle(m, m, m - dp(2f), halka)
            val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = dp(2.5f)
            }
            val yari = m - dp(7.5f)
            canvas.drawCircle(m, m, yari, dolgu)
            canvas.drawCircle(m, m, yari, cizgi)
            yaziCiz(canvas, "D", m, m, dp(16f), 0xFFFFFFFF.toInt())
        } else {
            val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = dp(2f)
            }
            val yari = m - dp(2.5f)
            canvas.drawCircle(m, m, yari, dolgu)
            canvas.drawCircle(m, m, yari, cizgi)
            yaziCiz(canvas, "D", m, m, dp(15f), 0xFFFFFFFF.toInt())
        }
    }

    private fun noktaCiz(capDp: Float, dolgu: Int, cizgi: Int, cizgiDp: Float): Bitmap {
        val boyutDp = capDp + cizgiDp * 2f + 2f
        return yeniBitmap(boyutDp) { canvas, m ->
            val yari = m - dp(cizgiDp) - dp(0.5f)
            val dolguBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dolgu
                style = Paint.Style.FILL
            }
            val cizgiBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cizgi
                style = Paint.Style.STROKE
                strokeWidth = dp(cizgiDp)
            }
            canvas.drawCircle(m, m, yari, dolguBoya)
            canvas.drawCircle(m, m, yari, cizgiBoya)
        }
    }

    private fun aracCiz(): Bitmap = yeniBitmap(36f) { canvas, m ->
        val yari = m - dp(2f)
        val dolgu = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palet.haritaArac.argbInt()
            style = Paint.Style.FILL
        }
        val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = dp(2f)
        }
        canvas.drawCircle(m, m, yari, dolgu)
        canvas.drawCircle(m, m, yari, cizgi)
        // Ok yukarı (kuzey) bakar; MapLibre icon-rotate directionAngle ile döner.
        val ok = Path().apply {
            moveTo(m, m - dp(8f))
            lineTo(m + dp(6f), m + dp(5f))
            lineTo(m, m + dp(2f))
            lineTo(m - dp(6f), m + dp(5f))
            close()
        }
        val okBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palet.haritaAracOk.argbInt()
            style = Paint.Style.FILL
        }
        canvas.drawPath(ok, okBoya)
    }

    private fun yaziCiz(canvas: Canvas, metin: String, x: Float, y: Float, boyutPx: Float, renk: Int) {
        val boya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = renk
            textSize = boyutPx
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val fm = boya.fontMetrics
        canvas.drawText(metin, x, y - (fm.ascent + fm.descent) / 2f, boya)
    }
}

internal data class HaritaKume(
    val latitude: Double,
    val longitude: Double,
    val duraklar: List<InBoundsStop>,
) {
    val adet: Int get() = duraklar.size
}

/**
 * Ek bağımlılıksız grid kümeleme:
 * zoom < 15 → lat/lng hücresi zoom'a göre kümele; zoom >= 15 → tek tek (<= 200 marker),
 * 200'ü aşarsa hücre boyutunu ikiye katlayarak küme sayısını ~200'e indir.
 */
internal fun haritaKumeleri(duraklar: List<InBoundsStop>, zoom: Int): List<HaritaKume> {
    val gecerli = duraklar
        .filter { stop ->
            stop.busStopId.isNotBlank() &&
                stop.location.latitude.isFinite() &&
                stop.location.longitude.isFinite() &&
                stop.location.latitude in -90.0..90.0 &&
                stop.location.longitude in -180.0..180.0
        }
        .distinctBy { it.busStopId }
    if (gecerli.isEmpty()) return emptyList()
    val z = zoom.coerceIn(HARITA_MIN_ZOOM, HARITA_MAX_ZOOM)
    if (z >= 15 && gecerli.size <= HARITA_MARKER_LIMITI) {
        return gecerli.map { stop ->
            HaritaKume(
                latitude = stop.location.latitude,
                longitude = stop.location.longitude,
                duraklar = listOf(stop),
            )
        }
    }
    var hucre = 90.0 / (1 shl z) // 256px tile'da ~64px'lik grid hücresi (derece)
    var sonuc = gridKumeleri(gecerli, hucre)
    var carpan = 1
    while (sonuc.size > HARITA_MARKER_LIMITI && carpan < 1024) {
        carpan *= 2
        hucre *= 2.0
        sonuc = gridKumeleri(gecerli, hucre)
    }
    return sonuc
}

private fun gridKumeleri(duraklar: List<InBoundsStop>, hucre: Double): List<HaritaKume> {
    val gruplar = LinkedHashMap<Pair<Long, Long>, MutableList<InBoundsStop>>()
    for (stop in duraklar) {
        val satir = floor(stop.location.latitude / hucre).toLong()
        val sutun = floor(stop.location.longitude / hucre).toLong()
        gruplar.getOrPut(satir to sutun) { ArrayList() }.add(stop)
    }
    return gruplar.values.map { grup ->
        var latToplam = 0.0
        var lngToplam = 0.0
        for (stop in grup) {
            latToplam += stop.location.latitude
            lngToplam += stop.location.longitude
        }
        HaritaKume(
            latitude = latToplam / grup.size,
            longitude = lngToplam / grup.size,
            duraklar = grup,
        )
    }
}

/**
 * Harita kökü: MapLibre MapView + OpenFreeMap koyu stil + GeoJSON katmanları
 * (hat çizgisi, durak/küme sembolleri, canlı araç okları, kullanıcı konumu),
 * isteğe bağlı hat bağlamı (15 sn araç polling'i), attribution ve bilgi kartları.
 * MapView yalnızca bu composable yaşarken vardır; sekmeden çıkınca onDestroy edilir.
 */
@Composable
internal fun HaritaEkrani(
    api: DurakApi,
    tema: DurakTemasi,
    konum: KonumSonucu?,
    ilkMerkezLat: Double,
    ilkMerkezLng: Double,
    ilkZoom: Double,
    hatBaglami: HaritaHatBaglami?,
    seciliDurakId: String?,
    hatBaglamiYerlesti: Boolean,
    tumFavoriHatlar: List<HaritaHatBaglami> = emptyList(),
    ekHatlar: List<HaritaHatBaglami> = emptyList(),
    onEkHatToggle: (HaritaHatBaglami) -> Unit = {},
    onDurakSec: (NearbyStop) -> Unit,
    onDurakSecildi: (String) -> Unit,
    onGorunumKaydet: (HaritaGorunum) -> Unit,
    onBaglamYerlesti: () -> Unit,
    onHatBaglamiKapat: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val dil = LocalDurakDil.current
    val palet = tema.palet
    val baslangicLat = if (ilkMerkezLat.isFinite()) {
        ilkMerkezLat
    } else {
        konum?.latitude ?: KonumSonucu.MERKEZ_LAT
    }
    val baslangicLng = if (ilkMerkezLng.isFinite()) {
        ilkMerkezLng
    } else {
        konum?.longitude ?: KonumSonucu.MERKEZ_LNG
    }
    val baslangicZoom = if (ilkZoom.isFinite()) {
        ilkZoom.coerceIn(HARITA_MIN_ZOOM.toDouble(), HARITA_MAX_ZOOM.toDouble())
    } else {
        HARITA_VARSAYILAN_ZOOM
    }

    val gorunumDurumu = remember {
        HaritaGorunumDurumu(
            baslangicZoom.roundToInt().coerceIn(HARITA_MIN_ZOOM, HARITA_MAX_ZOOM),
        )
    }
    val zoomInt = gorunumDurumu.zoomInt
    val ikonlar = remember(tema) { HaritaIkonlari(context, palet) }
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        val secenekler = MapLibreMapOptions.createFromAttributes(context).apply {
            camera(baslangicKamerasi(baslangicLat, baslangicLng, baslangicZoom))
            minZoomPreference(HARITA_MIN_ZOOM.toDouble())
            maxZoomPreference(HARITA_MAX_ZOOM.toDouble())
            compassEnabled(false)
            logoEnabled(false)
            attributionEnabled(false)
            rotateGesturesEnabled(true)
            tiltGesturesEnabled(false)
        }
        MapView(context, secenekler).apply {
            onCreate(null)
            setBackgroundColor(palet.haritaArkaPlan.argbInt())
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var stil by remember { mutableStateOf<Style?>(null) }
    var stilHata by remember { mutableStateOf<String?>(null) }

    var inBounds by remember { mutableStateOf<List<InBoundsStop>?>(null) }
    var inBoundsHata by remember { mutableStateOf<String?>(null) }
    var inBoundsYukleniyor by remember { mutableStateOf(false) }

    val baglam = hatBaglami
    var sekilNoktalari by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<List<ShapePoint>?>(null)
    }
    var sekilHata by remember(baglam?.lineId, baglam?.direction) { mutableStateOf<String?>(null) }
    var sekilYukleniyor by remember(baglam?.lineId, baglam?.direction) { mutableStateOf(false) }

    var hatDuraklari by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<List<LineStop>?>(null)
    }
    var hatDuraklariHata by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<String?>(null)
    }

    // Hat başına araç/hata/son güncelleme: anahtar = ekHatAnahtari(hat) ("lineId/direction").
    var hatAraclari by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<Map<String, List<Vehicle>>>(emptyMap())
    }
    var hatAracSonGuncelleme by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<Map<String, Long>>(emptyMap())
    }
    var hatAracHatalari by remember(baglam?.lineId, baglam?.direction) {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var seciliArac by remember(baglam?.lineId, baglam?.direction) { mutableStateOf<HaritaArac?>(null) }
    // Takip modu: seçili aracı her güncellemede kamerayla izler; kullanıcı haritayı sürüklerse kapanır.
    var takipAktif by remember(baglam?.lineId, baglam?.direction) { mutableStateOf(false) }
    var oncekiAraclar by remember { mutableStateOf<List<HaritaArac>?>(null) }
    var ekSekiller by remember { mutableStateOf<Map<String, List<ShapePoint>>>(emptyMap()) }
    var ekHatLimitHatasi by remember { mutableStateOf(false) }

    val etkinEkHatlar = ekHatlar
        .filter { hat ->
            hat.lineId != baglam?.lineId || hat.direction != baglam.direction
        }
        .take(MAKS_EK_HAT)

    // Ana hat (varsa) + etkin ek hatlar: araçları çekilecek ve haritada gösterilecek hatlar.
    // Hiçbiri yoksa istek atılmaz ve genel haritada araç gösterilmez (varsayılan korunur).
    val izlenecekHatlar = remember(baglam, etkinEkHatlar) {
        (listOfNotNull(baglam) + etkinEkHatlar).distinctBy { ekHatAnahtari(it) }
    }
    val izlenecekAnahtarlar = remember(izlenecekHatlar) {
        izlenecekHatlar.map { ekHatAnahtari(it) }.toSet()
    }
    val araclar: List<HaritaArac>? = if (hatAraclari.isEmpty() && hatAracHatalari.isEmpty()) {
        null
    } else {
        haritaAraclariBirlestir(
            izlenecekHatlar.mapNotNull { hat ->
                hatAraclari[ekHatAnahtari(hat)]?.let { HatAracGrubu(hat, it) }
            },
        )
    }
    val aracHata = izlenecekHatlar.firstNotNullOfOrNull { hat ->
        hatAracHatalari[ekHatAnahtari(hat)]
    }
    val aracSonGuncellemeMs = izlenecekHatlar
        .mapNotNull { hat -> hatAracSonGuncelleme[ekHatAnahtari(hat)] }
        .maxOrNull()
    val guncelAraclar by rememberUpdatedState(araclar)

    // Shape-snap girdileri: hat yönü anahtarı başına şekil ve (ana hat için) durak listesi.
    val aracSekilleri = remember(baglam, sekilNoktalari, ekSekiller) {
        buildMap<String, List<ShapePoint>> {
            val b = baglam
            val noktalar = sekilNoktalari
            if (b != null && !noktalar.isNullOrEmpty()) {
                put(ekHatAnahtari(b), noktalar)
            }
            ekSekiller.forEach { (anahtar, sekil) ->
                if (sekil.isNotEmpty()) put(anahtar, sekil)
            }
        }
    }
    val aracDuraklari = remember(baglam, hatDuraklari) {
        val b = baglam
        val duraklar = hatDuraklari
        if (b != null && !duraklar.isNullOrEmpty()) {
            mapOf(ekHatAnahtari(b) to duraklar)
        } else {
            emptyMap()
        }
    }

    val guncelOnDurakSec by rememberUpdatedState(onDurakSec)
    val guncelOnDurakSecildi by rememberUpdatedState(onDurakSecildi)
    val guncelOnGorunumKaydet by rememberUpdatedState(onGorunumKaydet)
    val guncelOnBaglamYerlesti by rememberUpdatedState(onBaglamYerlesti)

    // MapView yaşam döngüsü: onCreate remember'da; start/resume/pause/stop Activity'ye bağlı,
    // onDestroy sekmeden çıkılıp composition bittiğinde. DisposableEffect sırası gereği
    // dinleyiciler ve map callback'i önce kapanır, onDestroy en sonda çağrılır.
    DisposableEffect(lifecycleOwner, mapView) {
        var basladi = false
        var devamEdiyor = false
        fun durumaUygula() {
            val durum = lifecycleOwner.lifecycle.currentState
            val olmaliDevam = durum.isAtLeast(Lifecycle.State.RESUMED)
            val olmaliBasla = durum.isAtLeast(Lifecycle.State.STARTED)
            if (olmaliDevam && !devamEdiyor) {
                if (!basladi) {
                    mapView.onStart()
                    basladi = true
                }
                mapView.onResume()
                devamEdiyor = true
            }
            if (!olmaliDevam && devamEdiyor) {
                mapView.onPause()
                devamEdiyor = false
            }
            if (!olmaliBasla && basladi) {
                mapView.onStop()
                basladi = false
            }
        }
        val gozlemci = LifecycleEventObserver { _, _ -> durumaUygula() }
        lifecycleOwner.lifecycle.addObserver(gozlemci)
        durumaUygula()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(gozlemci)
            if (devamEdiyor) {
                mapView.onPause()
                devamEdiyor = false
            }
            if (basladi) {
                mapView.onStop()
                basladi = false
            }
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        val hataDinleyici = object : MapView.OnDidFailLoadingMapListener {
            override fun onDidFailLoadingMap(error: String?) {
                if (stil == null) {
                    val ayrinti = error.orEmpty().trim()
                    stilHata = if (ayrinti.isEmpty()) {
                        context.getString(R.string.harita_yuklenemedi)
                    } else {
                        context.getString(R.string.harita_yuklenemedi_detay, ayrinti)
                    }
                }
            }
        }
        mapView.addOnDidFailLoadingMapListener(hataDinleyici)
        onDispose { mapView.removeOnDidFailLoadingMapListener(hataDinleyici) }
    }

    DisposableEffect(mapView) {
        var iptal = false
        mapView.getMapAsync { map ->
            if (iptal) return@getMapAsync
            mapLibreMap = map
            map.setMinZoomPreference(HARITA_MIN_ZOOM.toDouble())
            map.setMaxZoomPreference(HARITA_MAX_ZOOM.toDouble())
            map.uiSettings.apply {
                setCompassEnabled(false)
                setLogoEnabled(false)
                setAttributionEnabled(false)
                setRotateGesturesEnabled(true)
                setTiltGesturesEnabled(false)
            }
            map.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    baslangicKamerasi(baslangicLat, baslangicLng, baslangicZoom),
                ),
            )
            mapView.post { if (!iptal) gorunumDurumu.tazele(map) }
        }
        onDispose { iptal = true }
    }

    // Stil yükleme/geçişi: MapView yeniden yaratılmaz; tema değişince setStyle ile stil değişir,
    // callback'te tema renkleri ve katmanlar yeniden kurulur.
    LaunchedEffect(mapLibreMap, tema) {
        val map = mapLibreMap ?: return@LaunchedEffect
        stil = null
        stilHata = null
        mapView.setBackgroundColor(palet.haritaArkaPlan.argbInt())
        val yuklenenStil = withTimeoutOrNull(HARITA_STIL_ZAMAN_ASIMI_MS) {
            suspendCancellableCoroutine<Style?> { cont ->
                map.setStyle(Style.Builder().fromUri(palet.haritaStilUri)) { yeniStil ->
                    if (cont.isActive) cont.resume(yeniStil)
                }
            }
        }
        if (yuklenenStil == null) {
            if (stilHata == null) {
                stilHata = context.getString(R.string.harita_stili_yuklenemedi)
            }
            return@LaunchedEffect
        }
        val kurulum = runCatching { haritaKatmanlariniKur(yuklenenStil, ikonlar, palet) }
        if (kurulum.isSuccess) {
            stil = yuklenenStil
            stilHata = null
            mapView.post { gorunumDurumu.tazele(map) }
        } else {
            stilHata = context.getString(R.string.harita_katmanlari_yuklenemedi)
        }
    }

    // İlk karede kamera idle olayı gelmezse görünümü bir kez daha okumayı dene.
    LaunchedEffect(stil, mapLibreMap) {
        if (stil == null || mapLibreMap == null) return@LaunchedEffect
        repeat(10) {
            val map = mapLibreMap ?: return@LaunchedEffect
            gorunumDurumu.tazele(map)
            if (gorunumDurumu.gorunum != null) return@LaunchedEffect
            delay(100)
        }
    }

    // Tıklama + kamera idle: sekme/hat bağlamı değişince dinleyici tazelenir; tüm
    // veriler style-loaded olduktan sonra state üzerinden buraya bağlanır.
    DisposableEffect(mapLibreMap, baglam?.lineId, baglam?.direction) {
        val map = mapLibreMap ?: return@DisposableEffect onDispose {}
        val dokunmaPayi = 10f * context.resources.displayMetrics.density
        val tiklamaDinleyici = object : MapLibreMap.OnMapClickListener {
            override fun onMapClick(latLng: LatLng): Boolean {
                val dokunulan = latLng
                val ekran = map.projection.toScreenLocation(dokunulan)
                val alan = RectF(
                    ekran.x - dokunmaPayi,
                    ekran.y - dokunmaPayi,
                    ekran.x + dokunmaPayi,
                    ekran.y + dokunmaPayi,
                )
                fun ilkOzellik(vararg katmanlar: String): Feature? {
                    for (katman in katmanlar) {
                        val ozellik = runCatching {
                            map.queryRenderedFeatures(alan, katman).firstOrNull()
                        }.getOrNull()
                        if (ozellik != null) return ozellik
                    }
                    return null
                }

                ilkOzellik(KATMAN_ARAC)?.let { ozellik ->
                    val anahtar = ozellik.getStringProperty("key")
                    val idx = ozellik.getNumberProperty("idx")?.toInt()
                    val arac = anahtar?.let { k ->
                        guncelAraclar?.firstOrNull { haritaAracAnahtari(it) == k }
                    } ?: idx?.let { guncelAraclar?.getOrNull(it) }
                    if (arac != null) {
                        seciliArac = arac
                        takipAktif = true
                        return true
                    }
                }

                ilkOzellik(KATMAN_DURAK_TEKIL)?.let { ozellik ->
                    val durak = ozelliktenDurak(ozellik)
                    if (durak != null) {
                        guncelOnDurakSecildi(durak.busStopId)
                        guncelOnDurakSec(durak)
                        return true
                    }
                }

                ilkOzellik(KATMAN_KUME_SEMBOL, KATMAN_KUME_DAIRE)?.let { ozellik ->
                    val lat = ozellik.getNumberProperty("lat")?.toDouble()
                    val lng = ozellik.getNumberProperty("lng")?.toDouble()
                    if (lat != null && lng != null && gecerliKonum(lat, lng)) {
                        val hedefZoom = maxOf(map.cameraPosition.zoom + 2.0, 15.0)
                            .coerceAtMost(HARITA_MAX_ZOOM.toDouble())
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), hedefZoom),
                            300,
                        )
                        return true
                    }
                }

                ilkOzellik(KATMAN_HAT_DURAK)?.let { ozellik ->
                    val durak = ozelliktenDurak(ozellik)
                    if (durak != null) {
                        guncelOnDurakSec(durak)
                        return true
                    }
                }
                return false
            }
        }
        val kameraDinleyici = object : MapLibreMap.OnCameraIdleListener {
            override fun onCameraIdle() {
                gorunumDurumu.tazele(map)
            }
        }
        // Pusula iğnesi döndürme sırasında canlı aksın; tam görünüm hâlâ idle'da tazelenir.
        val kameraHareketDinleyici = object : MapLibreMap.OnCameraMoveListener {
            override fun onCameraMove() {
                gorunumDurumu.bearingiOku(map)
            }
        }
        // Kullanıcı haritayı sürüklerse/döndürürse takip modu sessizce kapanır (API animasyonu sayılmaz).
        val kameraBaslangicDinleyici = object : MapLibreMap.OnCameraMoveStartedListener {
            override fun onCameraMoveStarted(reason: Int) {
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    takipAktif = false
                }
            }
        }
        map.addOnMapClickListener(tiklamaDinleyici)
        map.addOnCameraIdleListener(kameraDinleyici)
        map.addOnCameraMoveListener(kameraHareketDinleyici)
        map.addOnCameraMoveStartedListener(kameraBaslangicDinleyici)
        onDispose {
            map.removeOnMapClickListener(tiklamaDinleyici)
            map.removeOnCameraIdleListener(kameraDinleyici)
            map.removeOnCameraMoveListener(kameraHareketDinleyici)
            map.removeOnCameraMoveStartedListener(kameraBaslangicDinleyici)
        }
    }

    // In-bounds: kamera idle olduktan 500 ms sonra istek; yeni görünüm gelince önceki iptal.
    // zoom < 14'te durak isteği ertelenir; varsa önceki duraklar kümeleme ile sınırlı kalır.
    LaunchedEffect(api) {
        snapshotFlow { gorunumDurumu.gorunum }
            .filterNotNull()
            .collectLatest { gorunum ->
                if (!gorunum.gecerli()) return@collectLatest
                guncelOnGorunumKaydet(gorunum)
                if (gorunum.zoomDouble < HARITA_DURAK_MIN_ZOOM.toDouble()) {
                    inBoundsYukleniyor = false
                    return@collectLatest
                }
                delay(HARITA_IDLE_GECIKME_MS)
                inBoundsYukleniyor = true
                try {
                    val sonuc = api.stopsInBounds(
                        south = gorunum.south,
                        west = gorunum.west,
                        north = gorunum.north,
                        east = gorunum.east,
                    )
                    inBounds = sonuc.data
                    inBoundsHata = null
                    inBoundsYukleniyor = false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    inBoundsHata = apiHataMetni(context, e)
                    inBoundsYukleniyor = false
                }
            }
    }

    // Genel durak marker'ları: zoom < 15 küme, zoom >= 15 tek tek (en fazla ~200 marker).
    LaunchedEffect(stil, inBounds, zoomInt, seciliDurakId) {
        val aktifStil = stil ?: return@LaunchedEffect
        val (tekiller, kumeler) = durakOzellikleri(inBounds, zoomInt, seciliDurakId)
        aktifStil.geojsonGuncelle(KAYNAK_DURAK_TEKIL, tekiller)
        aktifStil.geojsonGuncelle(KAYNAK_KUME, kumeler)
    }

    // --- Hat bağlamı (yalnızca hatBaglami varken çekilir) ---
    // Yön/hat değişince önceki hattın çizgi/durak/araç kaynaklarını temizle (hayalet katman kalmasın).
    LaunchedEffect(baglam?.lineId, baglam?.direction) {
        val aktif = stil ?: return@LaunchedEffect
        aktif.geojsonGuncelle(KAYNAK_HAT, emptyList())
        aktif.geojsonGuncelle(KAYNAK_HAT_DURAK, emptyList())
        // KAYNAK_ARAC'ı birleşik araç efekti yönetir; ek hatlar açıkken ana hat değişince
        // ek hatların araçları bir kare bile kaybolmasın.
    }
    LaunchedEffect(baglam?.lineId, baglam?.direction) {
        val b = baglam ?: return@LaunchedEffect
        sekilYukleniyor = true
        sekilHata = null
        sekilNoktalari = null
        try {
            val sonuc = api.lineShape(b.lineId, b.direction)
            if (sonuc.data.size < 2) {
                sekilNoktalari = emptyList()
                sekilHata = context.getString(R.string.hat_sekli_bulunamadi)
            } else {
                sekilNoktalari = sonuc.data
            }
            sekilYukleniyor = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            sekilHata = context.getString(R.string.hat_sekli_alinamadi, apiHataMetni(context, e))
            sekilYukleniyor = false
        }
    }

    LaunchedEffect(stil, sekilNoktalari) {
        val aktifStil = stil ?: return@LaunchedEffect
        aktifStil.geojsonGuncelle(KAYNAK_HAT, hatSekliOzellikleri(sekilNoktalari))
    }

    // "Haritada göster": hat şeklinin tamamı overlay kartlarının altında kalmayacak şekilde fit et.
    // Kenar boşlukları asimetrik (üstte durum/bağlam kartı, altta attribution); başarısız fit'te
    // yerleşti işaretlenmez, merkez+zoom yedeği denenir.
    LaunchedEffect(stil, sekilNoktalari, hatBaglamiYerlesti, mapLibreMap, tema) {
        if (stil == null || mapLibreMap == null || hatBaglamiYerlesti) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val noktalar = sekilNoktalari ?: return@LaunchedEffect
        if (noktalar.size < 2) return@LaunchedEffect
        val latLnglar = noktalar.mapNotNull { nokta ->
            if (!gecerliKonum(nokta.latitude, nokta.longitude)) return@mapNotNull null
            LatLng(nokta.latitude, nokta.longitude)
        }
        if (latLnglar.size < 2) return@LaunchedEffect
        var deneme = 0
        while ((mapView.width <= 0 || mapView.height <= 0) && deneme < 50) {
            delay(50)
            deneme++
        }
        val gen = mapView.width
        val yuk = mapView.height
        if (gen <= 0 || yuk <= 0) return@LaunchedEffect
        val yogunluk = context.resources.displayMetrics.density
        val sol = (20f * yogunluk).toInt().coerceAtMost(gen / 5)
        val sag = (20f * yogunluk).toInt().coerceAtMost(gen / 5)
        val ust = (180f * yogunluk).toInt().coerceAtMost((yuk * 0.36f).toInt())
        val alt = (96f * yogunluk).toInt().coerceAtMost((yuk * 0.28f).toInt())
        val sinirlar = LatLngBounds.Builder().includes(latLnglar).build()
        val fitBasarili = runCatching {
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(sinirlar, sol, ust, sag, alt))
            true
        }.getOrDefault(false)
        if (fitBasarili) {
            guncelOnBaglamYerlesti()
        } else {
            val minLat = latLnglar.minOf { it.latitude }
            val maxLat = latLnglar.maxOf { it.latitude }
            val minLng = latLnglar.minOf { it.longitude }
            val maxLng = latLnglar.maxOf { it.longitude }
            val merkez = LatLng((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
            val kapsam = maxOf(maxLat - minLat, maxLng - minLng)
            val yedekZoom = when {
                kapsam <= 0.02 -> 15.0
                kapsam <= 0.05 -> 14.0
                kapsam <= 0.12 -> 13.0
                kapsam <= 0.25 -> 12.0
                else -> 11.0
            }
            // Yedek kamera hareketi denenir; fit başarısız olduğu için yerleşti işaretlenmez.
            runCatching {
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(merkez, yedekZoom))
            }
        }
    }

    LaunchedEffect(baglam?.lineId, baglam?.direction) {
        val b = baglam ?: return@LaunchedEffect
        hatDuraklariHata = null
        try {
            hatDuraklari = api.lineStops(b.lineId, b.direction).data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            hatDuraklariHata = apiHataMetni(context, e)
        }
    }

    LaunchedEffect(stil, hatDuraklari) {
        val aktifStil = stil ?: return@LaunchedEffect
        aktifStil.geojsonGuncelle(KAYNAK_HAT_DURAK, hatDuraklariOzellikleri(hatDuraklari))
    }

    // Canlı araçlar: ana hat + etkin ek hatlar (en fazla 5 hat). Her hat için STARTED'da
    // 15 sn polling; hatlar arası 800 ms kademeli başlangıç (istek patlaması olmasın).
    // En kötü durum 5 hat × 4 istek/dk = 20 istek/dk; diğer ekran istekleriyle birlikte
    // 90 istek/dk sınırının oldukça altında kalır. 429'da pollBeklemeMs uygulanır.
    LaunchedEffect(izlenecekHatlar, lifecycleOwner) {
        // Artık etkin olmayan hatların eski kayıtlarını temizle (hayalet araç/hata kalmasın).
        hatAraclari = hatAraclari.filterKeys { it in izlenecekAnahtarlar }
        hatAracSonGuncelleme = hatAracSonGuncelleme.filterKeys { it in izlenecekAnahtarlar }
        hatAracHatalari = hatAracHatalari.filterKeys { it in izlenecekAnahtarlar }
        if (izlenecekHatlar.isEmpty()) return@LaunchedEffect
        coroutineScope {
            izlenecekHatlar.forEachIndexed { index, hat ->
                launch {
                    if (index > 0) delay(index * 800L)
                    val anahtar = ekHatAnahtari(hat)
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (currentCoroutineContext().isActive) {
                            var beklemeMs = POLL_ARALIGI_MS
                            try {
                                val sonuc = api.lineVehicles(hat.lineId, hat.direction)
                                hatAraclari = hatAraclari + (
                                    anahtar to sonuc.data.map { arac ->
                                        if (arac.lineCode.isBlank() && hat.code.isNotBlank()) {
                                            arac.copy(lineCode = hat.code)
                                        } else {
                                            arac
                                        }
                                    }
                                )
                                hatAracSonGuncelleme = hatAracSonGuncelleme +
                                    (anahtar to sonuc.meta.zamanMs())
                                hatAracHatalari = hatAracHatalari - anahtar
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: DurakHttpException) {
                                beklemeMs = pollBeklemeMs(e)
                                hatAracHatalari = hatAracHatalari +
                                    (anahtar to apiHataMetni(context, e))
                            } catch (e: Exception) {
                                hatAracHatalari = hatAracHatalari +
                                    (anahtar to apiHataMetni(context, e))
                            }
                            delay(beklemeMs)
                        }
                    }
                }
            }
        }
    }

    // Seçili araç her turda tazelenir; hattı kapatılınca listede bulunmazsa seçim kapanır.
    LaunchedEffect(araclar) {
        val secili = seciliArac ?: return@LaunchedEffect
        val guncel = araclar?.firstOrNull {
            haritaAracAnahtari(it) == haritaAracAnahtari(secili)
        }
        seciliArac = guncel
    }

    LaunchedEffect(stil, araclar, aracSekilleri, aracDuraklari) {
        val aktifStil = stil ?: return@LaunchedEffect
        val hedefler = araclar.orEmpty()
        val oncekiler = oncekiAraclar
        oncekiAraclar = hedefler
        if (oncekiler.isNullOrEmpty() || oncekiler.size != hedefler.size) {
            aktifStil.geojsonGuncelle(
                KAYNAK_ARAC,
                aracOzellikleri(araclariSekleYerlestir(hedefler, aracSekilleri, aracDuraklari)),
            )
            return@LaunchedEffect
        }
        // 15 sn polling adımı: marker teleport yerine ~1.6 sn kayarak ilerler.
        // Eşleşme anahtarı hat yönü + araç anahtarıdır; çoklu hatta plaka çakışması
        // yanlış aracın konumunu sıçratmaz.
        val adimSayisi = 10
        for (adim in 1..adimSayisi) {
            if (!currentCoroutineContext().isActive) return@LaunchedEffect
            val oran = adim.toDouble() / adimSayisi
            val araDegerler = hedefler.map { yeni ->
                val anahtar = ekHatAnahtari(yeni.hat)
                val sekil = aracSekilleri[anahtar]
                val durak = aracDuraklari[anahtar].orEmpty()
                val eski = oncekiler.firstOrNull {
                    haritaAracAnahtari(it) == haritaAracAnahtari(yeni)
                }
                if (eski != null) {
                    yeni.copy(
                        arac = araciSekildeAraDegerle(
                            eski = eski.arac,
                            yeni = yeni.arac,
                            oran = oran,
                            sekil = sekil,
                            duraklar = durak,
                        ),
                    )
                } else if (sekil != null) {
                    yeni.copy(arac = araciSekleYerlestir(yeni.arac, sekil, durak))
                } else {
                    yeni
                }
            }
            aktifStil.geojsonGuncelle(
                KAYNAK_ARAC,
                aracOzellikleri(araDegerler),
            )
            if (adim < adimSayisi) delay(180)
        }
    }

    // Takip modu: seçili araç güncellendikçe kamera yumuşakça araca kayar (zoom/bearing korunur).
    LaunchedEffect(seciliArac, takipAktif, mapLibreMap, aracSekilleri, aracDuraklari) {
        if (!takipAktif) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val secili = seciliArac ?: return@LaunchedEffect
        val anahtar = ekHatAnahtari(secili.hat)
        val konumArac = aracSekilleri[anahtar]?.let { sekil ->
            araciSekleYerlestir(secili.arac, sekil, aracDuraklari[anahtar].orEmpty()).location
        } ?: secili.arac.location
        if (konumArac == null || !gecerliKonum(konumArac.latitude, konumArac.longitude)) {
            return@LaunchedEffect
        }
        runCatching {
            map.animateCamera(
                CameraUpdateFactory.newLatLng(LatLng(konumArac.latitude, konumArac.longitude)),
                900,
            )
        }
    }

    LaunchedEffect(seciliArac) {
        if (seciliArac == null) takipAktif = false
    }

    // --- Ek (favori) hatlar: şekiller ana hat şekliyle aynı cache politikasından (24 saat) çekilir. ---
    LaunchedEffect(etkinEkHatlar, api) {
        for (hat in etkinEkHatlar) {
            val anahtar = ekHatAnahtari(hat)
            if (ekSekiller.containsKey(anahtar)) continue
            try {
                val sekil = api.lineShape(hat.lineId, hat.direction).data
                ekSekiller = ekSekiller + (anahtar to sekil)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Şekli alınamayan ek hat çizilmez; çip üzerinde görünmeye devam eder, uygulama bozulmaz.
                ekSekiller = ekSekiller + (anahtar to emptyList())
            }
        }
    }

    LaunchedEffect(stil, ekSekiller, etkinEkHatlar) {
        val aktifStil = stil ?: return@LaunchedEffect
        EK_HAT_KAYNAKLARI.forEachIndexed { i, kaynak ->
            val hat = etkinEkHatlar.getOrNull(i)
            val sekil = hat?.let { ekSekiller[ekHatAnahtari(it)] }
            aktifStil.geojsonGuncelle(kaynak, hatSekliOzellikleri(sekil))
        }
    }

    // Konum noktası (mevcut DurakKonum state'inden; yeni GPS dinleme yok, accuracy dairesi yok).
    LaunchedEffect(stil, konum) {
        val aktifStil = stil ?: return@LaunchedEffect
        aktifStil.geojsonGuncelle(KAYNAK_KONUM, konumOzellikleri(konum))
    }

    val secilenArac = seciliArac
    // Kart kapanırken çıkış animasyonu boyunca içeriği korumak için son seçili araç hatırlanır.
    var sonSecilenArac by remember { mutableStateOf<HaritaArac?>(null) }
    SideEffect { if (secilenArac != null) sonSecilenArac = secilenArac }
    val konumHedefi = konum

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )

        // Sol üst: hat bağlamı, şekil/araç/durak durum bildirimleri (hepsi inline; tam ekran hata yok).
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            stilHata?.let { hata ->
                HaritaDurumKarti(
                    metin = hata,
                    hata = true,
                )
            }
            // Ek hat çipleri: favori hatları ana hatla birlikte (farklı renklerde) göster/kapat.
            val gorunenFavoriler = tumFavoriHatlar.filter { hat ->
                hat.lineId != baglam?.lineId || hat.direction != baglam.direction
            }
            if (gorunenFavoriler.isNotEmpty()) {
                val aktifAnahtarlar = etkinEkHatlar.map { ekHatAnahtari(it) }.toSet()
                Row(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    gorunenFavoriler.forEach { hat ->
                        val anahtar = ekHatAnahtari(hat)
                        val aktifIndex = etkinEkHatlar.indexOfFirst { ekHatAnahtari(it) == anahtar }
                        val aktifMi = aktifIndex >= 0
                        val noktaRengi = if (aktifMi) {
                            Color(EK_HAT_RENKLERI[aktifIndex])
                        } else {
                            SolukMetin
                        }
                        Surface(
                            color = Palet.ustBar.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable {
                                if (!aktifMi && etkinEkHatlar.size >= MAKS_EK_HAT) {
                                    ekHatLimitHatasi = true
                                } else {
                                    ekHatLimitHatasi = false
                                    onEkHatToggle(hat)
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(noktaRengi),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = hat.code.ifBlank { stringResource(R.string.hat) },
                                    color = if (aktifMi) Palet.metin else SolukMetin,
                                    fontSize = 12.sp,
                                    fontWeight = if (aktifMi) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
            if (ekHatLimitHatasi) {
                HaritaDurumKarti(
                    metin = stringResource(R.string.ek_hat_limit, MAKS_EK_HAT),
                    uyari = true,
                )
            }
            if (baglam != null) {
                HaritaBaglamKarti(
                    baglam = baglam,
                    aracSayisi = hatAraclari[ekHatAnahtari(baglam)]?.size,
                    sonGuncellemeMs = hatAracSonGuncelleme[ekHatAnahtari(baglam)],
                    onKapat = onHatBaglamiKapat,
                )
            }
            if (baglam != null) {
                when {
                    sekilYukleniyor -> HaritaDurumKarti(stringResource(R.string.hat_sekli_getiriliyor))
                    sekilHata != null -> HaritaDurumKarti(
                        metin = sekilHata.orEmpty(),
                        hata = true,
                    )
                }
                if (hatDuraklariHata != null) {
                    HaritaDurumKarti(
                        stringResource(R.string.hat_duraklari_alinamadi, hatDuraklariHata.orEmpty()),
                        hata = true,
                    )
                }
            }
            val aracListesi = araclar
            if (aracListesi != null && aracHata != null) {
                HaritaDurumKarti(
                    stringResource(R.string.bayat_araclar, aracHata.orEmpty()),
                    uyari = true,
                )
            } else if (aracListesi == null && aracHata != null) {
                HaritaDurumKarti(
                    stringResource(R.string.araclar_alinamadi_15, aracHata.orEmpty()),
                    hata = true,
                )
            }
            val durakListesi = inBounds
            when {
                durakListesi == null && zoomInt < HARITA_DURAK_MIN_ZOOM -> HaritaDurumKarti(
                    stringResource(R.string.duraklar_icin_yakinlastir),
                )
                inBoundsHata != null && durakListesi != null -> HaritaDurumKarti(
                    stringResource(R.string.bayat_duraklar_guncellenemedi, inBoundsHata.orEmpty()),
                    uyari = true,
                )
                inBoundsHata != null -> HaritaDurumKarti(
                    stringResource(R.string.duraklar_alinamadi, inBoundsHata.orEmpty()),
                    hata = true,
                )
                durakListesi == null && inBoundsYukleniyor -> HaritaDurumKarti(
                    stringResource(R.string.duraklar_getiriliyor),
                )
                durakListesi != null && durakListesi.isEmpty() -> HaritaDurumKarti(
                    stringResource(R.string.bolgede_durak_yok),
                )
            }
        }

        // Sağ üst: pusula (yalnız harita döndürülünce görünür; dokununca kuzeyi yukarı alır) + konuma ortala.
        val kameraBearing = gorunumDurumu.bearing
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
        if (kameraBearing > 1.0 && kameraBearing < 359.0) {
            Surface(
                shape = CircleShape,
                color = palet.ustBar.copy(alpha = 0.90f),
                shadowElevation = 4.dp,
            ) {
                IconButton(
                    onClick = {
                        val map = mapLibreMap
                        if (map != null && stil != null) {
                            runCatching {
                                val yeni = CameraPosition.Builder(map.cameraPosition)
                                    .bearing(0.0)
                                    .build()
                                map.animateCamera(
                                    CameraUpdateFactory.newCameraPosition(yeni),
                                    300,
                                )
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.harita_kuzey),
                        color = Palet.metin,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.rotate((-kameraBearing).toFloat()),
                    )
                }
            }
        }
        Surface(
            shape = CircleShape,
            color = palet.ustBar.copy(alpha = 0.90f),
            shadowElevation = 4.dp,
        ) {
            IconButton(
                onClick = {
                    val map = mapLibreMap
                    if (map != null && stil != null) {
                        val lat = konumHedefi?.latitude ?: KonumSonucu.MERKEZ_LAT
                        val lng = konumHedefi?.longitude ?: KonumSonucu.MERKEZ_LNG
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(lat, lng),
                                map.cameraPosition.zoom,
                            ),
                            300,
                        )
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = stringResource(R.string.konumuma_git),
                    tint = palet.metin,
                )
            }
        }

        } // sağ üst düğmeler sütunu (pusula + konum)

        // Seçili otobüs alt bilgi kartı (plaka/busNo, hız, sonraki+önceki durak, süre).
        // Görünüp kaybolurken 250 ms fade + hafif dikey slide; sürekli animasyon yok.
        AnimatedVisibility(
            visible = secilenArac != null,
            enter = fadeIn(tween(durationMillis = 250)) +
                slideInVertically(tween(durationMillis = 250)) { yukseklik -> yukseklik / 4 },
            exit = fadeOut(tween(durationMillis = 200)) +
                slideOutVertically(tween(durationMillis = 200)) { yukseklik -> yukseklik / 4 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 40.dp),
        ) {
            val gosterilenArac = secilenArac ?: sonSecilenArac
            if (gosterilenArac != null) {
                AracBilgiKarti(
                    arac = gosterilenArac,
                    takipAktif = takipAktif,
                    onTakipToggle = { takipAktif = !takipAktif },
                    onKapat = { seciliArac = null },
                )
            }
        }

        // Attribution: sol alt, yarı saydam koyu zemin (Compose overlay; MapLibre attribution kapalı).
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palet.arkaPlan.copy(alpha = 0.60f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = stringResource(R.string.harita_attribution),
                color = palet.metinYumusak,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun HaritaBaglamKarti(
    baglam: HaritaHatBaglami,
    aracSayisi: Int?,
    sonGuncellemeMs: Long?,
    onKapat: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        color = Palet.ustBar.copy(alpha = 0.90f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${baglam.code.ifBlank { stringResource(R.string.hat) }} • " +
                        baglam.directionName.ifBlank { yonAdi(context, baglam.direction) },
                    color = Palet.metin,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.width(8.dp))
                if (aracSayisi != null) {
                    Text(
                        text = stringResource(R.string.arac_sayisi_harita, aracSayisi),
                        color = AcikMavi,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = stringResource(R.string.kapat),
                    color = MaviMetin,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onKapat)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
            if (baglam.name.isNotBlank()) {
                Text(
                    text = baglam.name,
                    color = AcikMavi,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 240.dp),
                )
            }
            if (sonGuncellemeMs != null) {
                Text(
                    text = stringResource(
                        R.string.son_guncelleme,
                        saatMetni(sonGuncellemeMs, LocalDurakDil.current.locale()),
                    ),
                    color = SolukMetin,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun HaritaDurumKarti(
    metin: String,
    hata: Boolean = false,
    uyari: Boolean = false,
) {
    val renk = when {
        uyari -> UyariSari
        hata -> HataKirmizi
        else -> AcikMavi
    }
    val arkaPlan = when {
        uyari -> Palet.uyariArkaPlan.copy(alpha = 0.90f)
        hata -> Palet.hataArkaPlan.copy(alpha = 0.90f)
        else -> Palet.ustBar.copy(alpha = 0.90f)
    }
    Surface(
        color = arkaPlan,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = metin,
            color = renk,
            fontSize = 11.sp,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun AracBilgiKarti(
    arac: HaritaArac,
    takipAktif: Boolean,
    onTakipToggle: () -> Unit,
    onKapat: () -> Unit,
) {
    val aracVerisi = arac.arac
    val baslik = aracVerisi.plate.ifBlank { aracVerisi.busNo }.ifBlank { stringResource(R.string.arac) }
    // Takip çipi renk geçişi kısa tween (220 ms); konum/ölçek animasyonu yok.
    val takipZemin by animateColorAsState(
        targetValue = if (takipAktif) Palet.birincil else Palet.ustBar,
        animationSpec = tween(durationMillis = 220),
        label = "takipCipiZemin",
    )
    val takipYazi by animateColorAsState(
        targetValue = if (takipAktif) Palet.birincilUzeri else Palet.metin,
        animationSpec = tween(durationMillis = 220),
        label = "takipCipiYazi",
    )
    Surface(
        color = Palet.yuzey.copy(alpha = 0.95f),
        shape = RoundedCornerShape(DurakOlcek.koseKart.dp),
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = baslik,
                    color = Palet.metin,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = Palet.panel,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.arac_hat_kodu,
                            arac.arac.lineCode.ifBlank {
                                arac.hat.code.ifBlank { stringResource(R.string.hat) }
                            },
                        ),
                        color = AcikMavi,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.arac_hiz, aracVerisi.speed),
                    color = AcikMavi,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                IconButton(onClick = onKapat, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.kapat),
                        tint = SolukMetin,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (aracVerisi.busNo.isNotBlank() && aracVerisi.busNo != baslik) {
                Text(
                    text = stringResource(R.string.arac_no, aracVerisi.busNo),
                    color = SolukMetin,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.harita_onceki_sonraki,
                    aracVerisi.nextStopName.ifBlank { "—" },
                    aracVerisi.previousStopName.ifBlank { "—" },
                ),
                color = Palet.metinYumusak,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = takipZemin,
                shape = RoundedCornerShape(DurakOlcek.koseHapYuzde),
                modifier = Modifier.clickable(onClick = onTakipToggle),
            ) {
                Text(
                    text = stringResource(if (takipAktif) R.string.takip_devam else R.string.takip_et),
                    color = takipYazi,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            if (aracVerisi.timeToNearestStop > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.hedefe_kalan_tilde,
                        sureMetni(aracVerisi.timeToNearestStop, LocalDurakDil.current),
                    ),
                    color = UyariSari,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

// --- Yolculuk rota haritası (seçili alternatifin altında ~260dp) ---

private const val YOL_KAYNAK_HAT = "durak46_yol_hat"
private const val YOL_KAYNAK_YURUME = "durak46_yol_yurume"
private const val YOL_KAYNAK_AKTARMA = "durak46_yol_aktarma"
private const val YOL_KAYNAK_UC = "durak46_yol_uc"
private const val YOL_KATMAN_HAT = "durak46_yol_hat_katman"
private const val YOL_KATMAN_YURUME = "durak46_yol_yurume_katman"
private const val YOL_KATMAN_AKTARMA = "durak46_yol_aktarma_katman"
private const val YOL_KATMAN_UC = "durak46_yol_uc_katman"
private const val YOL_IKON_AKTARMA = "durak46_yol_ikon_aktarma"

internal data class YolHaritaGeometrisi(
    val transitHatlar: List<List<LatLng>>,
    val yurumeHatlar: List<List<LatLng>>,
    val aktarmaNoktalari: List<LatLng>,
    val ucNoktalari: List<LatLng>,
    val tumNoktalar: List<LatLng>,
)

/**
 * YolBacagi modelinde hat şekli/lineId alanı yok; transit bacaklar FS -> TS düz
 * segment, yürüme bacakları (type 1000 / code "Y") kesikli çizgi olarak çizilir.
 * Aktarma noktaları ardışık toplu taşıma bacaklarının birleştiği duraklardır.
 */
internal fun yolHaritaGeometrisi(alternatif: YolAlternatifi): YolHaritaGeometrisi {
    val transit = ArrayList<List<LatLng>>()
    val yurume = ArrayList<List<LatLng>>()
    val aktarma = ArrayList<LatLng>()
    val tum = ArrayList<LatLng>()
    val topluBacaklar = ArrayList<YolBacagi>()
    var ilkNokta: LatLng? = null
    var sonNokta: LatLng? = null
    for (bacak in alternatif.legs) {
        val fs = bacak.fromStop
        val ts = bacak.toStop
        if (!gecerliKonum(fs.lat, fs.lng) || !gecerliKonum(ts.lat, ts.lng)) continue
        val a = LatLng(fs.lat, fs.lng)
        val b = LatLng(ts.lat, ts.lng)
        if (ilkNokta == null) ilkNokta = a
        sonNokta = b
        tum.add(a)
        tum.add(b)
        if (yolBacagiYurumeMi(bacak)) {
            yurume.add(listOf(a, b))
        } else {
            transit.add(listOf(a, b))
            topluBacaklar.add(bacak)
        }
    }
    topluBacaklar.forEachIndexed { index, bacak ->
        if (index > 0) {
            val nokta = LatLng(bacak.fromStop.lat, bacak.fromStop.lng)
            if (gecerliKonum(nokta.latitude, nokta.longitude) &&
                aktarma.none { kotlin.math.abs(it.latitude - nokta.latitude) < 1e-6 && kotlin.math.abs(it.longitude - nokta.longitude) < 1e-6 }
            ) {
                aktarma.add(nokta)
            }
        }
        if (index < topluBacaklar.lastIndex) {
            val nokta = LatLng(bacak.toStop.lat, bacak.toStop.lng)
            if (gecerliKonum(nokta.latitude, nokta.longitude) &&
                aktarma.none { kotlin.math.abs(it.latitude - nokta.latitude) < 1e-6 && kotlin.math.abs(it.longitude - nokta.longitude) < 1e-6 }
            ) {
                aktarma.add(nokta)
            }
        }
    }
    val uclar = listOfNotNull(ilkNokta, sonNokta).distinct()
    return YolHaritaGeometrisi(
        transitHatlar = transit,
        yurumeHatlar = yurume,
        aktarmaNoktalari = aktarma,
        ucNoktalari = uclar,
        tumNoktalar = tum.distinct(),
    )
}

private fun cizgiOzellikleri(cizgiler: List<List<LatLng>>): List<Feature> =
    cizgiler.mapNotNull { noktalar ->
        val gecerli = noktalar
            .filter { gecerliKonum(it.latitude, it.longitude) }
            .map { Point.fromLngLat(it.longitude, it.latitude) }
        if (gecerli.size < 2) null else Feature.fromGeometry(LineString.fromLngLats(gecerli))
    }

private fun noktaOzellikleri(noktalar: List<LatLng>): List<Feature> =
    noktalar
        .filter { gecerliKonum(it.latitude, it.longitude) }
        .map { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) }

private fun yolHaritaKatmanlariniKur(style: Style, ikonlar: HaritaIkonlari, palet: TemaPaleti) {
    style.addImage(YOL_IKON_AKTARMA, ikonlar.hatDurak)
    style.addSource(GeoJsonSource(YOL_KAYNAK_HAT, bosOzellikler()))
    style.addSource(GeoJsonSource(YOL_KAYNAK_YURUME, bosOzellikler()))
    style.addSource(GeoJsonSource(YOL_KAYNAK_AKTARMA, bosOzellikler()))
    style.addSource(GeoJsonSource(YOL_KAYNAK_UC, bosOzellikler()))

    style.addLayer(
        LineLayer(YOL_KATMAN_HAT, YOL_KAYNAK_HAT).withProperties(
            PropertyFactory.lineColor(palet.haritaHat.argbInt()),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        LineLayer(YOL_KATMAN_YURUME, YOL_KAYNAK_YURUME).withProperties(
            PropertyFactory.lineColor(palet.solukMetin.argbInt()),
            PropertyFactory.lineWidth(4f),
            PropertyFactory.lineDasharray(arrayOf(2f, 2f)),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        SymbolLayer(YOL_KATMAN_AKTARMA, YOL_KAYNAK_AKTARMA).withProperties(
            PropertyFactory.iconImage(YOL_IKON_AKTARMA),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        CircleLayer(YOL_KATMAN_UC, YOL_KAYNAK_UC).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor(palet.haritaDurak.argbInt()),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
        ),
    )
}

private fun kamerayiSigdir(map: MapLibreMap, noktalar: List<LatLng>) {
    if (noktalar.isEmpty()) return
    if (noktalar.size == 1) {
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(noktalar[0], 14.0))
        return
    }
    val builder = LatLngBounds.Builder()
    noktalar.forEach { builder.include(it) }
    runCatching { map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 56)) }
}

@Composable
internal fun YolHaritasi(
    alternatif: YolAlternatifi,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palet = Palet
    val geometri = remember(alternatif) { yolHaritaGeometrisi(alternatif) }
    val ilk = geometri.tumNoktalar.firstOrNull()
    val ilkLat = ilk?.latitude ?: KonumSonucu.MERKEZ_LAT
    val ilkLng = ilk?.longitude ?: KonumSonucu.MERKEZ_LNG

    val ikonlar = remember(palet) { HaritaIkonlari(context, palet) }
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        val secenekler = MapLibreMapOptions.createFromAttributes(context).apply {
            camera(baslangicKamerasi(ilkLat, ilkLng, 13.0))
            minZoomPreference(HARITA_MIN_ZOOM.toDouble())
            maxZoomPreference(HARITA_MAX_ZOOM.toDouble())
            compassEnabled(false)
            logoEnabled(false)
            attributionEnabled(false)
            rotateGesturesEnabled(false)
            tiltGesturesEnabled(false)
        }
        MapView(context, secenekler).apply {
            onCreate(null)
            setBackgroundColor(palet.haritaArkaPlan.argbInt())
        }
    }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var stil by remember { mutableStateOf<Style?>(null) }
    var stilHata by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        var basladi = false
        var devamEdiyor = false
        fun durumaUygula() {
            val durum = lifecycleOwner.lifecycle.currentState
            val olmaliDevam = durum.isAtLeast(Lifecycle.State.RESUMED)
            val olmaliBasla = durum.isAtLeast(Lifecycle.State.STARTED)
            if (olmaliDevam && !devamEdiyor) {
                if (!basladi) {
                    mapView.onStart()
                    basladi = true
                }
                mapView.onResume()
                devamEdiyor = true
            }
            if (!olmaliDevam && devamEdiyor) {
                mapView.onPause()
                devamEdiyor = false
            }
            if (!olmaliBasla && basladi) {
                mapView.onStop()
                basladi = false
            }
        }
        val gozlemci = LifecycleEventObserver { _, _ -> durumaUygula() }
        lifecycleOwner.lifecycle.addObserver(gozlemci)
        durumaUygula()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(gozlemci)
            if (devamEdiyor) {
                mapView.onPause()
                devamEdiyor = false
            }
            if (basladi) {
                mapView.onStop()
                basladi = false
            }
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        var iptal = false
        mapView.getMapAsync { map ->
            if (iptal) return@getMapAsync
            mapLibreMap = map
            map.setMinZoomPreference(HARITA_MIN_ZOOM.toDouble())
            map.setMaxZoomPreference(HARITA_MAX_ZOOM.toDouble())
            map.uiSettings.apply {
                setCompassEnabled(false)
                setLogoEnabled(false)
                setAttributionEnabled(false)
                setRotateGesturesEnabled(false)
                setTiltGesturesEnabled(false)
            }
        }
        onDispose { iptal = true }
    }

    LaunchedEffect(mapLibreMap, palet) {
        val map = mapLibreMap ?: return@LaunchedEffect
        stil = null
        stilHata = false
        mapView.setBackgroundColor(palet.haritaArkaPlan.argbInt())
        val yuklenen = withTimeoutOrNull(HARITA_STIL_ZAMAN_ASIMI_MS) {
            suspendCancellableCoroutine<Style?> { cont ->
                map.setStyle(Style.Builder().fromUri(palet.haritaStilUri)) { yeni ->
                    if (cont.isActive) cont.resume(yeni)
                }
            }
        }
        if (yuklenen == null) {
            stilHata = true
            return@LaunchedEffect
        }
        val kurulum = runCatching { yolHaritaKatmanlariniKur(yuklenen, ikonlar, palet) }
        if (kurulum.isSuccess) {
            stil = yuklenen
            stilHata = false
        } else {
            stilHata = true
        }
    }

    LaunchedEffect(stil, alternatif) {
        val style = stil ?: return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val guncel = geometri
        style.geojsonGuncelle(YOL_KAYNAK_HAT, cizgiOzellikleri(guncel.transitHatlar))
        style.geojsonGuncelle(YOL_KAYNAK_YURUME, cizgiOzellikleri(guncel.yurumeHatlar))
        style.geojsonGuncelle(YOL_KAYNAK_AKTARMA, noktaOzellikleri(guncel.aktarmaNoktalari))
        style.geojsonGuncelle(YOL_KAYNAK_UC, noktaOzellikleri(guncel.ucNoktalari))
        mapView.post { kamerayiSigdir(map, guncel.tumNoktalar) }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )
        if (stilHata) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palet.haritaArkaPlan.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.harita_yuklenemedi),
                    color = palet.solukMetin,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

internal fun ekHatAnahtari(hat: HaritaHatBaglami): String = "${hat.lineId}/${hat.direction}"

internal fun vehicleAnahtari(arac: Vehicle): String {
    val plaka = arac.plate.trim()
    if (plaka.isNotEmpty()) return "$plaka|${arac.busNo.trim()}"
    return listOf(
        "plakasiz",
        arac.busNo.trim(),
        arac.nextStopName.trim(),
        arac.previousStopName.trim(),
    ).joinToString("|")
}
