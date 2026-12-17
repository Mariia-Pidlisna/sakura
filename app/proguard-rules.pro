# Keep source file and line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room persistence entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep Kotlin reflection / metadata annotations used by Room and Compose
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firebase App Check & reCAPTCHA
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.firebase.appcheck.**
