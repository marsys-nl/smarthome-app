plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.marsys.smarthome.detekt)
}

group = "network.marsys.smarthome.shared.library.network"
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

        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        androidMain.dependencies {
            implementation(libs.ktor.client.cio)
        }

        commonMain.dependencies {
            implementation(projects.shared.library.core)
            implementation(projects.shared.library.store)

            implementation(libs.koin.compose)

            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.oidc.core)
            implementation(libs.oidc.ktor)
            implementation(libs.oidc.tokenstore)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}
