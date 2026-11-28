package de.grokbotgames.kachel.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrokLaunchPlanTest {

    @Test
    fun packageAndActivityAreOfficial() {
        assertEquals("ai.x.grok", GrokTargets.PACKAGE)
        assertEquals("ai.x.grok.main.GrokActivity", GrokTargets.ACTIVITY)
    }

    @Test
    fun voiceUrisPreferCustomSchemesBeforeHttps() {
        assertEquals("xai-grok://voice", GrokTargets.voiceUris[0])
        assertEquals("com.grokapp://voice", GrokTargets.voiceUris[1])
        assertEquals("https://grok.com/voice", GrokTargets.voiceUris[2])
    }

    @Test
    fun defaultPlanTriesVoiceThenAppThenStore() {
        val kinds = grokLaunchPlan(preferSystemAssistant = false).map { it.kind }
        assertFalse(GrokStepKind.SYSTEM_ASSISTANT_VOICE in kinds)
        assertEquals(
            listOf(
                GrokStepKind.VOICE_URI,
                GrokStepKind.VOICE_URI,
                GrokStepKind.VOICE_URI,
                GrokStepKind.LAUNCH_APP,
                GrokStepKind.PLAY_STORE,
                GrokStepKind.PLAY_STORE,
            ),
            kinds,
        )
        val uris = grokLaunchPlan(false).mapNotNull { it.uri }
        assertEquals("xai-grok://voice", uris.first())
        assertTrue(GrokTargets.MARKET in uris)
        assertTrue(GrokTargets.PLAY_WEB in uris)
        assertTrue(uris.indexOf(GrokTargets.MARKET) < uris.indexOf(GrokTargets.PLAY_WEB))
    }

    @Test
    fun systemAssistantComesFirstWhenEnabled() {
        val plan = grokLaunchPlan(preferSystemAssistant = true)
        assertEquals(GrokStepKind.SYSTEM_ASSISTANT_VOICE, plan[0].kind)
        assertEquals(GrokStepKind.SYSTEM_ASSISTANT_ASSIST, plan[1].kind)
        assertEquals(GrokStepKind.VOICE_URI, plan[2].kind)
    }
}
