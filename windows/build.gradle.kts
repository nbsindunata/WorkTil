import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.1.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20"
    id("org.jetbrains.compose") version "1.7.3"
}

group = "com.worktil.desktop"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation("org.apache.pdfbox:pdfbox:2.0.32")
    implementation("com.google.zxing:core:3.5.3")
}

compose.desktop {
    application {
        mainClass = "com.worktil.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "WorkTil"
            packageVersion = "1.0.0"
            description = "WorkTil — All-in-One Offline Document Utility for Windows"
            vendor = "WorkTil"
            copyright = "WorkTil"
            modules("java.desktop", "java.logging", "java.naming", "java.xml")

            windows {
                val icon = project.file("src/main/resources/worktil_icon.ico")
                if (icon.exists()) {
                    iconFile.set(icon)
                }
                menuGroup = "WorkTil"
                shortcut = true
                perUserInstall = true
            }
        }
    }
}
