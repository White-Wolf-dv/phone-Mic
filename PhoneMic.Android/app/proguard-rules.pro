-keep class com.phonemic.android.service.** { *; }
-keep class com.phonemic.android.core.** { *; }
-keep class cn.enaium.rnnoise.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-dontwarn cn.enaium.rnnoise.**
