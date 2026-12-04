# Keep this file small: broad keep rules stop R8 from shrinking.
# The OpenVPN engine (ics-openvpn based) calls into native code and reads its profile classes by name.
-keep class de.blinkt.openvpn.** { *; }
-keep class ai.bongotech.bongovpn.** { *; }
-keepclasseswithmembernames class * { native <methods>; }

-keepattributes Signature
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
