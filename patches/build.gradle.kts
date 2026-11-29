group = "io.github.himare4092.agy"

patches {
    about {
        name = "Antigravity Linux VM"
        description = "Connect Antigravity to an existing local Linux VM"
        source = "https://github.com/Himare4092/Agy-any-android-patches"
        author = "Himare4092"
        contact = "https://github.com/Himare4092/Agy-any-android-patches/issues"
        website = "https://github.com/Himare4092/Agy-any-android-patches"
        license = "GPLv3"
    }
}

sourceSets.main { resources.srcDir(layout.buildDirectory.dir("extensionResources")) }

val buildExtension = tasks.register<Exec>("buildExtension") {
    workingDir(rootDir)
    inputs.dir(rootProject.file("extension/src"))
    inputs.file(rootProject.file("tools/build_extension.py"))
    outputs.file(layout.buildDirectory.file("extensionResources/extensions/galaxy.mpe"))
    commandLine(providers.gradleProperty("pythonExecutable").orElse("python").get(), "tools/build_extension.py")
}
tasks.processResources { dependsOn(buildExtension) }

tasks.processResources { from(rootProject.file("third-party")) { into("META-INF/third-party") } }
