plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.marsys.smarthome.detekt)
}

group = "network.marsys.smarthome.shared.library.design.domain"
version = libs.versions.smarthome.app.name.get()

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())

    val sdk = libs.versions.android.sdk.compile.get().split(".")
    android {
        namespace = "$group"

        compileSdk {
            version = release(sdk.first().toInt()) {
                sdk.getOrNull(1)
                    ?.toInt()
                    ?.let { minorApiLevel = it }
            }
        }

        minSdk = libs.versions.android.sdk.min.get().toInt()

        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true

        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.data.demo)
            implementation(projects.shared.library.design)
            implementation(projects.shared.library.i18n)
            implementation(projects.shared.library.i18n.memory)

            implementation(libs.compose.foundation)

            implementation(libs.marsys.smarthome.domain)
        }
    }
}
