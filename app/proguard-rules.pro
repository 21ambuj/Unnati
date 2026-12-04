# ProGuard / R8 Keep Rules for UNNATI Academic Intelligence

# Keep domain models & engines used by Firestore toObject() and JSON serialization
-keep class com.shrishtiias.studentmanager.domain.model.** { *; }
-keepclassmembers class com.shrishtiias.studentmanager.domain.model.** { *; }
-keep class com.shrishtiias.studentmanager.domain.engine.** { *; }

# Keep @Keep annotated classes and members
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firebase Firestore & Auth
-keepattributes Exceptions
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.errorprone.annotations.**

# Android Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**
