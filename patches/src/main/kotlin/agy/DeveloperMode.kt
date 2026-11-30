package agy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.patch

private const val original = "com.google.android.apps.antigravity"
private const val developerModeHelper = "Lagy/local/DeveloperMode;"

val developerModePatch = patch(
    name = "Enable developer mode and feature flags",
    description = "Show the Developer settings tab and seed feature flags (excluding cli-hosted-session, disable-mcp-app-frame-mounter, enable-workspace-scoped-jetski-extension, enterprise-disabled, and project-4k) when unset."
) {
    compatibleWith(
        Compatibility(
            name = "Antigravity Desktop",
            packageName = original,
            apkFileType = ApkFileType.APKM,
            targets = listOf(AppTarget(version = "2026.11.03.1014295909"))
        )
    )
    extendWith("extensions/galaxy.mpe")
    execute {
        val hook = "invoke-static {p1, p2}, $developerModeHelper->install(Landroid/webkit/WebView;Ljava/lang/String;)V"
        Fingerprint(definingClass = "Ldhu;", name = "onPageStarted").method.addInstructions(0, hook)
        Fingerprint(definingClass = "Ldhu;", name = "onPageFinished").method.addInstructions(0, hook)
    }
}
