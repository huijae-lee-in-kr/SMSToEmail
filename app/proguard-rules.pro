# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable,Signature,Annotation,EnclosingMethod,InnerClasses

# Google API Client
-keep class com.google.api.client.** { *; }
-keep interface com.google.api.client.** { *; }

# Google Gmail API
-keep class com.google.api.services.gmail.** { *; }

# JavaMail (javax.mail)
-keep class javax.mail.** { *; }
-keep class com.sun.mail.** { *; }
-keep interface javax.mail.** { *; }

# Prevent obfuscation of Room entities and DAOs (optional but safer)
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class * { @androidx.room.Entity *; }
-keep interface * { @androidx.room.Dao *; }

# Suppress warnings for missing classes from libraries
-dontwarn javax.naming.**
-dontwarn javax.servlet.**
-dontwarn org.apache.avalon.framework.logger.Logger
-dontwarn org.apache.log.**
-dontwarn org.apache.log4j.**
-dontwarn org.ietf.jgss.**
-dontwarn com.google.api.client.json.gson.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn java.lang.ClassValue
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn org.apache.http.**

# Additional rules for libraries that might be stripped too much
-keep class com.google.api.client.json.gson.GsonFactory { *; }
-keep class com.google.api.services.gmail.model.** { *; }
