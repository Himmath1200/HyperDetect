# --- TensorFlow Lite -------------------------------------------------------
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.gpu.** { *; }
-dontwarn org.tensorflow.lite.gpu.**

# --- kotlinx.serialization -------------------------------------------------
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.mevonics.hyperdetect.** {
    *** Companion;
}
-keepclasseswithmembers class com.mevonics.hyperdetect.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Firebase / Firestore models ------------------------------------------
-keep class com.mevonics.hyperdetect.data.model.** { *; }
-keepclassmembers class com.mevonics.hyperdetect.data.model.** {
    <init>();
}

# --- Retrofit / OkHttp -----------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Signature, Exceptions
