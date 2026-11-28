package de.grokbotgames.kachel.live

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

data class GrokLaunchResult(
    val started: Boolean,
    val step: GrokLaunchStep?,
)

object GrokLauncher {

    fun open(context: Context, preferSystemAssistant: Boolean): GrokLaunchResult {
        val pm = context.packageManager
        for (step in grokLaunchPlan(preferSystemAssistant)) {
            val intent = intentFor(step, pm) ?: continue
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(pm) == null) continue
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return GrokLaunchResult(true, step)
        }
        Toast.makeText(
            context,
            "Grok ist nicht installiert. Bitte im Play Store nach „Grok“ suchen (ai.x.grok).",
            Toast.LENGTH_LONG,
        ).show()
        return GrokLaunchResult(false, null)
    }

    private fun isInstalled(pm: PackageManager, packageName: String): Boolean =
        runCatching { pm.getPackageInfo(packageName, 0); true }.getOrDefault(false)

    private fun intentFor(step: GrokLaunchStep, pm: PackageManager): Intent? {
        return when (step.kind) {
            GrokStepKind.SYSTEM_ASSISTANT_VOICE ->
                Intent(Intent.ACTION_VOICE_COMMAND).addCategory(Intent.CATEGORY_DEFAULT)
            GrokStepKind.SYSTEM_ASSISTANT_ASSIST ->
                Intent(Intent.ACTION_ASSIST).addCategory(Intent.CATEGORY_DEFAULT)
            GrokStepKind.VOICE_URI -> {
                val uri = step.uri?.let { Uri.parse(it) } ?: return null
                Intent(Intent.ACTION_VIEW, uri).setPackage(GrokTargets.PACKAGE)
            }
            GrokStepKind.LAUNCH_APP -> {
                // Expliziter ComponentName darf nicht verwendet werden, wenn die App
                // fehlt: resolveActivity kann trotzdem greifen, startActivity wirft
                // dann nicht immer, liefert aber einen Fehlstart (result -92).
                if (!isInstalled(pm, GrokTargets.PACKAGE)) return null
                pm.getLaunchIntentForPackage(GrokTargets.PACKAGE)
                    ?: Intent().setComponent(
                        ComponentName(GrokTargets.PACKAGE, GrokTargets.ACTIVITY),
                    ).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            }
            GrokStepKind.PLAY_STORE -> {
                val uri = step.uri?.let { Uri.parse(it) } ?: return null
                Intent(Intent.ACTION_VIEW, uri)
            }
        }
    }
}
