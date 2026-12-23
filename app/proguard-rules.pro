# ProGuard rules for Compose Desktop
-dontwarn **
-dontoptimize

# Keep Compose & Skiko internals
-keep class androidx.compose.** { *; }
-keep class org.jetbrains.skia.** { *; }
-keep class org.jetbrains.skiko.** { *; }

# Keep App Main and Classes
-keep class com.schoolsystem.app.MainKt { public static void main(java.lang.String[]); }
-keep class com.schoolsystem.app.** { *; }

# Keep SQLite & BCrypt & Apache POI & OpenPDF
-keep class org.xerial.sqlite.** { *; }
-keep class org.sqlite.** { *; }
-keep class org.mindrot.jbcrypt.** { *; }
-keep class org.apache.poi.** { *; }
-keep class com.lowagie.** { *; }
