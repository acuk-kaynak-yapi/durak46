# Durak46

**Kahramanmaraş'ın otobüsleri için hafif, hesapsız ve reklamsız Android uygulaması.**

Durak46; şehir içi otobüsleri takip etmeyi kolaylaştırır: yakınınızdaki durakları gösterir, canlı yaklaşan otobüs dakikalarını saniye saniye işler, haritada canlı araçları gösterir ve en sevdiğiniz durağı ana ekran widget'ına ya da yaklaşınca bildirim alarmına bağlar. Üyelik, bakiye, kart bakiyesi veya NFC yoktur — açın, bakın, otobüse binin.

> **Durum:** Kişisel kullanım için geliştirilmiş, çalışan bir Android uygulamasıdır (v1.0). Google Play'de yayınlanmamıştır; APK kaynaktan derlenir.

## Ekran Görüntüleri

> **Yer tutucu:** Henüz ekran görüntüsü eklenmedi. Uygulama çalıştıktan sonra ana sayfa, harita, durak detayı, hat detayı, tema seçenekleri ve widget ekran görüntüleri bu bölüme eklenecektir.

## Özellikler

- **Yakın duraklar:** Bulunduğunuz konuma göre en yakın durakları listeler; konum izni verilmezse şehir merkezini (Kahramanmaraş) referans alır.
- **Canlı dakikalar:** Yaklaşan otobüslerin kalan süresini, hat ve plaka bilgisiyle birlikte canlı olarak gösterir; "az önce geçti" durumunu ayırt eder.
- **Harita:** MapLibre + OpenFreeMap vektör haritasında hat güzergâhları, duraklar, kümelenmiş durak noktaları ve canlı otobüs konumları. Bir otobüse dokunup **"Otobüsü takip et"** ile onu haritada izleyebilirsiniz.
- **Hat detayı:** Hattın durakları, canlı araç listesi, araç ilerleme çubuğu, sefer saatleri ve canlı veri yoksa tarifeye dayalı tahmini sonraki kalkış bilgisi.
- **Yolculuk planlama ("Nasıl giderim?"):** İki durak arasında aktarmalı/aktarmasız güzergâh önerileri; süre, yürüme mesafesi, bekleme ve ücret bilgisi.
- **Arama ve duyurular:** Hat kodu (ör. H44, C30), durak adı veya yer arama; resmî duyuruları görüntüleme.
- **Favoriler:** Sık kullanılan durakları kaydetme ve ana sayfada öne çıkarma.
- **Widget ve alarm:** Ana ekran widget'ında favori durağın ilk üç yaklaşan otobüsü ve saniye sayacı; favori durağa otobüs yaklaşınca bildirim ("Yaklaşınca bildir").
- **Çevrimdışı veri:** İndirilebilir çevrimdışı tarife/model sayesinde internet yokken de son kayıtlı veriler ve tarife tahminleri gösterilir; bayat veri açıkça etiketlenir.
- **6 tema:** Lacivert Gece, Saf Gece, Açık Mavi, Turkuaz, Mor Akşam ve Orman Yeşili.
- **Türkçe / İngilizce:** Uygulama içinden anında dil değiştirme.
- **Haftalık hava durumu:** Open-Meteo ile 7 günlük Kahramanmaraş hava tahmini; her pazar otomatik güncellenebilir (WorkManager).

## Teknoloji

| Katman | Kullanılan teknoloji |
|---|---|
| Dil / UI | Kotlin 2.0, Jetpack Compose (Material 3) |
| Harita | MapLibre Android SDK 13, OpenFreeMap stilleri (`dark` / `liberty`) |
| Ağ | OkHttp 4, kotlinx.serialization |
| Arka plan | WorkManager (widget yenileme, haftalık hava/çevrimdışı model), AlarmManager |
| Derleme | Gradle 8.10.2 (wrapper), Android Gradle Plugin 8.7.3, JDK 17 |
| Android | minSdk 26 (Android 8.0), targetSdk / compileSdk 35, yalnızca `arm64-v8a` |

## Veri Kaynağı ve Krediler

- **Toplu taşıma verisi:** Uygulama, [mithrixa.com/ulasim-api](https://mithrixa.com/ulasim-api) adresindeki anahtarsız proxy API'yi kullanır (durak, hat, canlı araç, sefer, duyuru, güzergâh ve çevrimdışı model uçları). Bu API, [uzaylikafasi/kahramankart-ulasim-api](https://github.com/uzaylikafasi/kahramankart-ulasim-api) projesine dayanır ve o proje **MIT** lisanslıdır.
- **Veri lisansı notu:** Kaynak API kodu MIT lisanslı olsa da otobüs/durak/sefer verilerinin kullanım ve yeniden dağıtım lisansı belirsizdir. Bu proje resmî bir Kahramanmaraş Büyükşehir Belediyesi uygulaması değildir; veriler ilgili kamu kaynaklarından türetilmiş olabilir. Ticari kullanım öncesi veri sağlayıcısıyla netleştirin.
- **Harita:** © OpenStreetMap katkıcıları, © OpenFreeMap.
- **Hava durumu:** [Open-Meteo](https://open-meteo.com/) (anahtar gerektirmeyen tahmin API'si).

## Derleme

Gereksinimler: Linux/macOS, JDK 17 ve Android SDK (platform 35, build-tools). Proje, SDK ve Gradle önbelleğini proje klasörünün içinde tutacak şekilde yapılandırılmıştır:

```bash
bash build.sh assembleDebug
```

`build.sh` şunları yapar:

1. `ANDROID_SDK_ROOT` / `ANDROID_HOME` olarak proje içindeki `.android-sdk/` klasörünü kullanır.
2. `GRADLE_USER_HOME` olarak proje içindeki `.gradle-home/` klasörünü kullanır.
3. `local.properties` dosyasını SDK yoluna göre yeniden yazar (bu dosya repoya girmez).
4. Proje içinde `debug.keystore` yoksa standart Android debug anahtarıyla oluşturur (bu dosya repoya girmez).
5. Gradle wrapper'ı çalıştırır.

> **Not:** `.android-sdk/`, `.gradle-home/`, `.portable/` ve `debug.keystore` boyut veya güvenlik nedeniyle depoya dahil edilmez. Depoyu yeni klonladıysanız Android SDK'yı `.android-sdk/` klasörüne yerleştirin ya da `build.sh` içindeki yolu kendi SDK kurulumunuza göre değiştirin.

Derlenen APK: `app/build/outputs/apk/debug/app-debug.apk`

Birim testleri:

```bash
bash build.sh testDebugUnitTest
```

## Bilinen Sınırlamalar

- APK yalnızca `arm64-v8a` ABI'sını içerir (geliştirme cihazı Redmi Note 13'e göre sınırlandırılmıştır); emülatörlerde çalışmaz.
- "Yaklaşınca bildir" arka plan kontrolü yaklaşık 15 dakikada birdir ve uygulama zorla kapatılırsa çalmaz.
- Canlı veriler proxy API'nin erişilebilirliğine bağlıdır; kesinti durumunda son kayıtlı veri "bayat veri" etiketiyle gösterilir.
- Hesap, bakiye, kart yükleme ve NFC özellikleri kalıcı olarak kapsam dışıdır.

## Katkıda Bulunanlar

- <a href="https://github.com/acuk-kaynak-yapi"><img src="https://github.com/acuk-kaynak-yapi.png?size=48" width="24" alt="acuk-kaynak-yapi"></a> **acuk-kaynak-yapi** — Proje sahibi ve geliştirici
- <a href="https://github.com/anomalyco"><img src="https://github.com/anomalyco.png?size=48" width="24" alt="OpenCode (Anomaly)"></a> **OpenCode (Anomaly)** ([anomalyco](https://github.com/anomalyco)) — Yapay zekâ destekli geliştirme yardımcısı: ana ajan ve alt ajanlar (`opencode-agent[bot]`)
- <a href="https://github.com/ekrembal315-lang"><img src="https://github.com/ekrembal315-lang.png?size=48" width="24" alt="ekrembal315-lang"></a> **ekrembal315-lang** ([ekrembal315-lang](https://github.com/ekrembal315-lang)) — Takım üyesi

## Takım

- **acuk-kaynak-yapi** — Proje sahibi ve geliştirici
- **OpenCode** — Yapay zekâ destekli geliştirme ekibi (ana ajan ve alt ajanlar)
- **ekrembal315-lang** — Takım üyesi

## Lisans

Bu depodaki uygulama kaynak kodu **MIT Lisansı** altında yayınlanmıştır; ayrıntılar için [LICENSE](LICENSE) dosyasına bakın.

Bu lisans yalnızca Durak46 kaynak kodunu kapsar; üçüncü taraf API'ler, veri kümeleri, harita döşemeleri ve hava durumu servisi kendi şartlarına tabidir (bkz. *Veri Kaynağı ve Krediler*).
