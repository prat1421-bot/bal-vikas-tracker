# Project-specific ProGuard rules for Child Growth Tracker

# Preserve line numbers and source file attributes for readable stack traces in Play Console
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# GSON specific rules - prevents obfuscation of data models used for JSON parsing
-keep class com.pt.growthtracker.domain.model.** { *; }
-keep class com.pt.growthtracker.MainActivity$** { *; }
-keep class com.google.gson.reflect.TypeToken
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Firebase & Play Services (Usually bundled but good to have)
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.ktx.Firebase

# MPAndroidChart - prevent stripping of chart elements
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# Billing Library
-keep class com.android.billingclient.api.** { *; }

# AdMob
-keep class com.google.android.gms.ads.** { *; }

# Kotlin
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings {
    <fields>;
}

# Support for readable Crashlytics reports
# (Removed -printmapping as AGP handles this automatically and it can cause file access errors)

# Room and WorkManager fix for "Failed to create an instance of WorkDatabase"
-keep class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    <init>(...);
}
