package agy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import com.android.tools.smali.dexlib2.Opcode
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.string
import app.morphe.patcher.util.matchAllMethodIndicesForEach
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import app.morphe.patcher.patch.*

private const val bridge = "Lagy/local/Connection;"
private const val original = "com.google.android.apps.antigravity"
private const val clone = "$original.morphe"

val galaxyPatch = patch(name = "Connect to an existing Linux VM",
    description = "Open a verified SSH connection to the user's Android Linux VM.") {
    compatibleWith(Compatibility(name = "Antigravity Desktop", packageName = original,
        apkFileType = ApkFileType.APKM, targets = listOf(AppTarget(version = "2026.11.30.1034257917"))))
    extendWith("extensions/galaxy.mpe")
    execute {
        resourceXml("AndroidManifest.xml").use { xml ->
            require(xml.root.attribute("android:versionCode") == "2472")
            xml.root.setAttribute("package", clone)
            xml.root.appendChild("uses-permission") {
                setAttribute("android:name", "android.permission.ACCESS_LOCAL_NETWORK")
            }
            val application = xml.elements("application").single()
            application.appendChild("activity") {
                setAttribute("android:name", "agy.local.Connection")
                setAttribute("android:exported", "false")
            }
            for (tag in listOf("permission", "uses-permission", "provider")) {
                val key = if (tag == "provider") "android:authorities" else "android:name"
                for (element in xml.elements(tag)) {
                    val value = element.attribute(key) ?: continue
                    if (value.startsWith("$original.")) element.setAttribute(key, clone + value.removePrefix(original))
                }
            }
        }
        val socket = "agy_morphe_vm_ssh"
        val http = "agy_morphe_http.socket"
        val replacements = mapOf(
            "$original.documents" to "$clone.documents",
            "$original.fileprovider" to "$clone.fileprovider",
            "zerog_vm_ssh_proxy" to socket,
            "--zerog_vm_ssh_socket_name=zerog_vm_ssh_proxy" to "--zerog_vm_ssh_socket_name=$socket",
            "zerog_http.socket" to http,
            "--zerog_http_socket_path=@zerog_http.socket" to "--zerog_http_socket_path=@$http"
        )
        for ((old, updated) in replacements) {
            Fingerprint(filters = listOf(string(old))).matchAllMethodIndicesForEach { index ->
                val ref = getInstruction<com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction>(index)
                val literal = ref.reference as com.android.tools.smali.dexlib2.iface.reference.StringReference
                if (literal.string == old) {
                    val register = (ref as OneRegisterInstruction).registerA
                    replaceInstruction(index, "const-string/jumbo v$register, \"$updated\"")
                }
            }
        }
        Fingerprint(definingClass = "Lcom/google/android/apps/antigravity/MainActivity;", name = "onCreate").method.apply {
            val start = implementation!!.instructions.indexOfFirst { it.opcode == Opcode.INVOKE_SUPER || it.opcode == Opcode.INVOKE_SUPER_RANGE }
            require(start >= 0)
            addInstructionsWithLabels(start + 1, """
            invoke-static/range {p0 .. p0}, $bridge->openIfNeeded(Landroid/app/Activity;)Z
            move-result v0
            if-eqz v0, :ready
            return-void
            :ready
            nop
        """)
        }
        Fingerprint(definingClass = "Lddc;", name = "d").method.addInstructions(0, """
            invoke-static {}, $bridge->observer()Ljava/lang/AutoCloseable;
            move-result-object v0
            return-object v0
        """)
        Fingerprint(definingClass = "Lddc;", name = "c").method.addInstructions(0, "return-void")
        Fingerprint(definingClass = "Lddc;", name = "a").method.addInstructions(0, """
            iget-object v0, p0, Lddc;->b:Landroid/content/Context;
            invoke-static {v0,p1}, $bridge->share(Landroid/content/Context;Landroid/net/Uri;)Landroid/content/Intent;
            move-result-object v0
            return-object v0
        """)
        // Peer UID is verified before dispatch; serve also verifies it.
        Fingerprint(definingClass = "Ldtb;", name = "b").method.addInstructions(0, """
            move-object/from16 v0, p0
            iget-object v1, v0, Ldtb;->c:Ldtd;
            iget-object v1, v1, Ldtd;->d:Landroid/content/Context;
            iget-object v2, v0, Ldtb;->d:Landroid/net/LocalSocket;
            invoke-static {v1, v2}, $bridge->serve(Landroid/content/Context;Landroid/net/LocalSocket;)V
            sget-object v0, Lggy;->a:Lggy;
            return-object v0
        """)
        // Enter the original retrying SSH handshake using the authenticated loopback tunnel.
        Fingerprint(definingClass = "Ldtd;", name = "m").method.addInstructions(0, """
            move-object/from16 v0, p0
            invoke-static {}, $bridge->port()I
            move-result v1
            iget-object v2, v0, Ldtd;->h:Lgtt;
            sget-object v3, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
            invoke-interface {v2, v3}, Lgtt;->e(Ljava/lang/Object;)V
            iput v1, v0, Ldtd;->k:I
            move-object/from16 v2, p2
            const/4 v3, 0x2
            move-object/from16 v4, p3
            invoke-virtual/range {v0 .. v4}, Ldtd;->l(I[BILgis;)Ljava/lang/Object;
            move-result-object v0
            return-object v0
        """)
    }
}
