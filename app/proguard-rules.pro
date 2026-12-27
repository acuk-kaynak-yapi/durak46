# Durak46 release (R8) kuralları.
# Temel optimize kural dosyası korunur: getDefaultProguardFile("proguard-android-optimize.txt").
# Amaç: kotlinx.serialization, MapLibre (JNI/reflection), OkHttp ve WorkManager'ı
# küçültme sırasında bozmamak; uygulama sınıflarını gereksiz yere dışarıda bırakmamak.

# ---------- Ortak: anotasyon ve imza bilgileri ----------
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions

# ---------- kotlinx.serialization ----------
-dontnote kotlinx.serialization.**
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault

# @Serializable sınıfların Companion nesneleri
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Companion (varsayılan veya adlandırılmış) üzerindeki serializer() metotları
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# @Serializable object'lerin INSTANCE.serializer() erişimi
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    public static <1>$$serializer INSTANCE;
}

# Uygulamanın @Serializable veri sınıfları ve üretilen serializer'ları
-keep @kotlinx.serialization.Serializable class com.huseyin.durak46.** { *; }
-keep class com.huseyin.durak46.**$$serializer { *; }
-keepclassmembers class com.huseyin.durak46.** {
    *** Companion;
    static **$* *;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.huseyin.durak46.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Özel serializer'lar (ör. EsnekDizeSerializer)
-keep class com.huseyin.durak46.** implements kotlinx.serialization.KSerializer { *; }

# ---------- MapLibre GL Native ----------
# Native kütüphane (libmaplibre.so) JNI üzerinden Java tarafına geri çağrı yapar ve
# stil/katman/geoJSON nesnelerinde reflection kullanır; paketi bütünüyle koru.
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**
-dontwarn com.google.auto.value.**
-dontwarn com.google.gson.**
-dontwarn com.mapbox.**
-dontnote org.maplibre.**
-dontwarn com.sun.xml.internal.ws.spi.db.*

# ---------- OkHttp / Okio ----------
# OkHttp 4.12 kendi consumer kurallarını taşır (PublicSuffixDatabase, platform sınıfları);
# buradakiler niyet belgesi ve olası isteğe bağlı sağlayıcılar için.
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-dontwarn okhttp3.**
-dontwarn okhttp3.internal.platform.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.*

# ---------- WorkManager ----------
# Worker'lar WorkManager tarafından sınıf adıyla (reflection) yaratılır;
# kurucu ve sınıf adları korunmalı. Uygulama worker'ları da bu kapsamda.
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    <init>(...);
}
-keep class com.huseyin.durak46.DurakWidgetYenileWorker { *; }
-keep class com.huseyin.durak46.DurakHavaYenileWorker { *; }
-dontwarn androidx.work.**
