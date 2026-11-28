# Kachel Launcher — Release-Regeln
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exception
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Kotlinx Serialization
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class de.grokbotgames.kachel.**$$serializer { *; }
-keepclassmembers class de.grokbotgames.kachel.** {
    *** Companion;
}
-keepclasseswithmembers class de.grokbotgames.kachel.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class de.grokbotgames.kachel.data.** { *; }
-keep class de.grokbotgames.kachel.live.** { *; }

# Compose / lifecycle
-dontwarn androidx.compose.**
-keep class de.grokbotgames.kachel.KachelApplication { *; }
-keep class de.grokbotgames.kachel.MainActivity { *; }

# Keep live-tile providers (registered by class)
-keep class * implements de.grokbotgames.kachel.live.LiveTileProvider { *; }

