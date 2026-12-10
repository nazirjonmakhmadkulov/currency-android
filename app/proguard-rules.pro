# Project-specific R8 rules for the release build.
#
# Keep this file as small as possible: every extra -keep lowers the
# optimization/obfuscation percentage reported by Google Play. AndroidX,
# Retrofit, WorkManager, Hilt, Room, Firebase and the Yandex Ads SDK all ship
# their own consumer rules, so they must not be duplicated here.

# Keep line numbers so Crashlytics can map stack traces back to the sources
# (original names are restored from the uploaded mapping file).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Annotations and generic signatures are required by SimpleXML and Retrofit,
# which read them reflectively.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,AnnotationDefault

# SimpleXML (Retrofit converter) fills DTOs by reflection over annotated fields
# and constructor parameters. SimpleXML does not rely on class names, so
# obfuscation is still allowed; only the annotated members must survive.
-keep,allowobfuscation class com.developer.network.model.** { *; }

# SimpleXML reads annotation elements reflectively (attribute/element names,
# inline flags). Without this R8 removes the annotation methods as unused and,
# with them, the values in the annotations above, so parsing silently breaks.
-keep,allowobfuscation @interface org.simpleframework.xml.** { *; }
-dontwarn org.simpleframework.**

# The navigation graph (navigation.xml) refers to Fragment classes by their
# fully qualified names, and R8 cannot see those references. Keep the names and
# the no-arg constructor, otherwise navigation crashes after minification.
-keep class com.developer.** extends androidx.fragment.app.Fragment { <init>(...); }
