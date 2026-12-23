# قواعد التشويش والتشفير لحماية التطبيق من الهندسة العكسية (ProGuard Rules)

# 1. حماية نقطة الدخول الرئيسية
-keep class com.schoolsystem.app.MainKt { public static void main(java.lang.String[]); }
-keep class com.schoolsystem.app.core.license.LicenseAdminAppKt { public static void main(java.lang.String[]); }

# 2. إخفاء وإعادة تسمية الكلاسات والدوال الداخلية (Obfuscation)
-repackageclasses ''
-allowaccessmodification
-renamesourcefileattribute ''
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# 3. الحفاظ على مكتبات الـ Database والـ Crypto اللازمة للعمل
-keep class org.xerial.sqlite.** { *; }
-keep class org.sqlite.** { *; }
-keep class org.mindrot.jbcrypt.** { *; }

# 4. الحفاظ على الموديلات وسلسلة التشفير
-keep class com.schoolsystem.app.domain.** { *; }
-keep class com.schoolsystem.app.core.license.LicenseStatus { *; }

# 5. إلغاء السجلات البرمجية والتأكد من صعوبة القراءة
-assumenosideeffects class java.io.PrintStream {
    public void println(java.lang.String);
}
