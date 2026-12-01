# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /usr/local/Cellar/android-sdk/24.3.3/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

-keepattributes LineNumberTable,SourceFile
-renamesourcefileattribute SourceFile

# Realm JNI (looks up io.realm.react.util.SSLHelper and native callbacks via JNI)
-keep class io.realm.react.** { *; }

# react-native-config loads BuildConfig fields via reflection
-keep class nl.sajansen.hymnbook2.BuildConfig { *; }

# @stripe/stripe-react-native references optional compileOnly push-provisioning SDK
-dontwarn com.stripe.android.pushProvisioning.**

# React Native JNI (libreact_devsupportjni.so looks up CxxInspectorPackagerConnection via JNI at startup)
-keep class com.facebook.react.devsupport.** { *; }