# Top Notch Lock Work Orders - release (R8) rules.

# Data model: vendor rule / company profile JSON is read and written by field and enum
# name, and Room entities map to columns by field name. Keep them exactly as written.
-keep class com.topnotchlock.workorder.data.** { *; }

# Enum names are persisted (Appearance settings, extraction strategies).
-keepclassmembers enum com.topnotchlock.workorder.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# PdfBox-Android loads fonts, CMaps and glyph lists reflectively / from assets.
-keep class com.tom_roush.** { *; }
-dontwarn com.tom_roush.**
-dontwarn org.bouncycastle.**
-dontwarn com.gemalto.jp2.**
-dontwarn javax.xml.**
-dontwarn org.slf4j.**

# ML Kit text recognition (ships its own consumer rules; these silence optional deps).
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
