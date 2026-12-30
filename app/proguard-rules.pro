# Add project specific ProGuard rules here.
# Keep source line numbers for readable crash reports while hiding original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keepclassmembers class com.example.data.db.** { *; }

# Apache Commons Compress (optional transitive compressors not shipped)
-dontwarn org.apache.commons.compress.compressors.brotli.**
-dontwarn org.apache.commons.compress.compressors.snappy.**
-dontwarn org.apache.commons.compress.compressors.zstandard.**
-dontwarn org.apache.commons.compress.compressors.pack200.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.**
-keep class org.apache.commons.compress.archivers.** { *; }
-keep class org.apache.commons.compress.compressors.** { *; }

# Tukaani XZ / LZMA
-keep class org.tukaani.xz.** { *; }

# junrar (RAR v2/v3/v4 reader)
-dontwarn org.slf4j.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-keep class com.github.junrar.** { *; }

# zip4j (encrypted ZIP AES-256 / ZipCrypto support)
-keep class net.lingala.zip4j.** { *; }
