# Aplikasi ini sumber terbuka: buang kode yang tidak dipakai, tetapi biarkan namanya.
-dontobfuscate
# Gson membaca field model dan tipe generik lewat refleksi.
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class com.resik.client.data.** { *; }
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**# Credential Manager memuat penyedia Google lewat nama kelas.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
