package agy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.stringOption

private const val original = "com.google.android.apps.antigravity"
private const val appLanguageHelper = "Lagy/local/AppLanguage;"

val appLanguagePatch = patch(
    name = "Change app language",
    description = "Translate the Antigravity UI into Japanese, Simplified Chinese, Traditional Chinese, or Korean."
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

    val languageOption = stringOption(
        key = "language",
        default = "ja",
        values = mapOf(
            "Japanese (日本語)" to "ja",
            "Chinese (Simplified / 简体中文)" to "zh-CN",
            "Chinese (Traditional / 繁體中文)" to "zh-TW",
            "Korean (한국어)" to "ko"
        ),
        title = "App language",
        description = "Select the UI language to apply to Antigravity.",
        required = true
    )

    execute {
        val lang = languageOption.value ?: "ja"
        val resourcePath = "i18n/$lang.json"
        val stream = object {}.javaClass.classLoader.getResourceAsStream(resourcePath)
            ?: error("Unsupported language option: $lang (missing $resourcePath)")
        val target = resourceFile("assets/agy_i18n.json", copy = false)
        target.parentFile?.mkdirs()
        stream.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val hook = "invoke-static {p1, p2}, $appLanguageHelper->install(Landroid/webkit/WebView;Ljava/lang/String;)V"
        Fingerprint(definingClass = "Ldhu;", name = "onPageFinished").method.addInstructions(0, hook)
    }
}
