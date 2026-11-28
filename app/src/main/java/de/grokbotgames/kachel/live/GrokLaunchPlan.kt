package de.grokbotgames.kachel.live

/**
 * Startwege für die Grok-Kachel. Reine Logik, damit sie ohne Android getestet
 * werden kann.
 *
 * Hintergrund (Stand 28.11.2026):
 * - Offizielles Android-Paket: [PACKAGE] (Play Store).
 * - Eine MobSF/Pithus-Analyse der offiziellen App (v1.1.33, März 2026) listet
 *   für [ACTIVITY] die Schemas `xai-grok://` und `com.grokapp://` sowie den
 *   Host `voice`. Daraus ergeben sich die Deep Links unten.
 * - xAI veröffentlicht dafür keine öffentliche Doku. SwitchAI öffnet Grok
 *   deshalb nur über die Haupt-Activity und führt „Grok voice input“ seit
 *   Oktober 2026 als „wait official app“.
 * - Die Kette versucht zuerst die Voice-URIs (mit gesetztem Paket, damit kein
 *   Browser greift), dann den normalen App-Start, dann den Play Store.
 */
object GrokTargets {
    const val PACKAGE: String = "ai.x.grok"
    const val ACTIVITY: String = "ai.x.grok.main.GrokActivity"

    val voiceUris: List<String> = listOf(
        "xai-grok://voice",
        "com.grokapp://voice",
        "https://grok.com/voice",
    )

    const val MARKET: String = "market://details?id=ai.x.grok"
    const val PLAY_WEB: String = "https://play.google.com/store/apps/details?id=ai.x.grok"
}

enum class GrokStepKind {
    SYSTEM_ASSISTANT_VOICE,
    SYSTEM_ASSISTANT_ASSIST,
    VOICE_URI,
    LAUNCH_APP,
    PLAY_STORE,
}

data class GrokLaunchStep(
    val kind: GrokStepKind,
    val uri: String? = null,
)

fun grokLaunchPlan(preferSystemAssistant: Boolean): List<GrokLaunchStep> {
    val steps = ArrayList<GrokLaunchStep>()
    if (preferSystemAssistant) {
        steps += GrokLaunchStep(GrokStepKind.SYSTEM_ASSISTANT_VOICE)
        steps += GrokLaunchStep(GrokStepKind.SYSTEM_ASSISTANT_ASSIST)
    }
    for (uri in GrokTargets.voiceUris) {
        steps += GrokLaunchStep(GrokStepKind.VOICE_URI, uri)
    }
    steps += GrokLaunchStep(GrokStepKind.LAUNCH_APP)
    steps += GrokLaunchStep(GrokStepKind.PLAY_STORE, GrokTargets.MARKET)
    steps += GrokLaunchStep(GrokStepKind.PLAY_STORE, GrokTargets.PLAY_WEB)
    return steps
}
