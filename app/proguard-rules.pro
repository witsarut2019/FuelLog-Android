# ProGuard rules for FuelLog
-keep class com.fuellog.app.data.model.** { *; }
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
