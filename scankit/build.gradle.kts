import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.vanniktech.publish)
}

val libraryGroup = "io.github.radwanalmsora"
val libraryArtifact = "scankit"
val libraryVersion = "0.1.0"

group = libraryGroup
version = libraryVersion

kotlin {
    android {
        namespace = "io.github.radwanalmsora.scankit"
        compileSdk = 37
        minSdk = 24

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.mlkit.barcode.scanning)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

mavenPublishing {
    publishToMavenCentral()

    // Sign only when a key is provided (CI release or a local gradle.properties).
    val hasSigningKey =
        providers.gradleProperty("signingInMemoryKey").isPresent ||
            providers.gradleProperty("signing.keyId").isPresent
    if (hasSigningKey) {
        signAllPublications()
    }

    coordinates(libraryGroup, libraryArtifact, libraryVersion)

    pom {
        name.set("ScanKit")
        description.set(
            "Kotlin Multiplatform camera preview and barcode / QR code scanner " +
                "for Compose Multiplatform (Android and iOS).",
        )
        inceptionYear.set("2026")
        url.set("https://github.com/radwanalmsora/scankit")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("radwanalmsora")
                name.set("Radwan Almsora")
                url.set("https://github.com/radwanalmsora")
            }
        }
        scm {
            url.set("https://github.com/radwanalmsora/scankit")
            connection.set("scm:git:git://github.com/radwanalmsora/scankit.git")
            developerConnection.set("scm:git:ssh://git@github.com/radwanalmsora/scankit.git")
        }
    }
}
