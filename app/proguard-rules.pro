# Keep Room entities and Kotlin metadata as needed
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# duit. 12: PdfBox-Android. JPEG2000 decoding is an optional extra module we don't ship.
-dontwarn com.gemalto.jp2.**
# PdfBox loads font/glyph resources and some filters by name.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
# Tesseract4Android JNI bridge.
-keep class com.googlecode.tesseract.android.** { *; }

# ModelText reflects over com.diniy.duit.R$string static int m_* fields at runtime.
# AGP 8+ generates non-final R fields (public static int), so match without 'final'.
-keep class com.diniy.duit.R$string {
    public static int m_*;
}
