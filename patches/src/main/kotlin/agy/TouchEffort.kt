package agy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.patch

private const val original = "com.google.android.apps.antigravity"
private const val touchEffortHelper = "Lagy/local/TouchEffort;"

val touchEffortPatch = patch(
    name = "Prioritize effort selection on touch",
    description = "Open the effort submenu instead of immediately selecting the model when tapping a model row."
) {
    compatibleWith(
        Compatibility(
            name = "Antigravity Desktop",
            packageName = original,
            apkFileType = ApkFileType.APKM,
            targets = listOf(AppTarget(version = "2026.11.30.1034257917"))
        )
    )
    extendWith("extensions/galaxy.mpe")
    execute {
        Fingerprint(definingClass = "Ldlr;", name = "onPageFinished").method.addInstructions(
            0,
            """
                invoke-static {p1, p2}, $touchEffortHelper->install(Landroid/webkit/WebView;Ljava/lang/String;)V
            """.trimIndent()
        )
    }
}
