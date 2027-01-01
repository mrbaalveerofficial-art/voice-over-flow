-dontoptimize
-dontwarn **
-keep public class com.socialwhisper.voiceoverflow.MainActivity { *; }
-keep public class com.socialwhisper.voiceoverflow.ShareProvider { *; }
-keep class **.R { *; }
-keep class **.R$* { *; }
-keepattributes Signature,Exceptions,InnerClasses,EnclosingMethod
# JNI symbols must retain their names.
-keep class com.socialwhisper.voiceoverflow.WhisperEar { *; }
