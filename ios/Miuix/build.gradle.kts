plugins {
    kotlin("multiplatform") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "TimetableControls"
            isStatic = true
        }
    }
    sourceSets.commonMain.dependencies {
        implementation("org.jetbrains.compose.ui:ui:1.13.0")
        implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
        implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.5-rc06")
    }
}
