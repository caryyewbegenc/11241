-keep class vpncore.** { *; }
-dontwarn vpncore.**
-keep class go.** { *; }
-dontwarn go.**
-keep class com.sumavpn.app.data.model.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# kotlinx.serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sumavpn.app.**$$serializer { *; }
-keepclassmembers class com.sumavpn.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.sumavpn.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
