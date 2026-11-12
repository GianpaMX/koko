import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "io.github.gianpamx.koko.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "io.github.gianpamx.koko"
            packageVersion = "1.0.0"

            macOS { iconFile.set(project.file("icons/koko.icns")) }
            windows { iconFile.set(project.file("icons/koko.ico")) }
            linux { iconFile.set(project.file("icons/koko.png")) }
        }
    }
}