# TASP Keyboard production rules
-keep class com.tasp.keyboard.ime.TaspIME { *; }
-keep class * extends android.inputmethodservice.InputMethodService { *; }
-keepclassmembers class * extends android.inputmethodservice.InputMethodService {
    public <init>(...);
}
-dontwarn com.android.billingclient.**
-keep class com.android.billingclient.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class ** implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Strip verbose logs in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
