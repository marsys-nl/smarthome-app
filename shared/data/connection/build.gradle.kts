plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.marsys.smarthome.detekt)
    alias(libs.plugins.test.balloon)
}

group = "network.marsys.smarthome.shared.data.connection"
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
        commonMain.dependencies {
            implementation(projects.shared.domain.connection)
            implementation(projects.shared.data.entity)
            implementation(projects.shared.library.core)
            implementation(projects.shared.library.network)
            implementation(projects.shared.library.store)

            implementation(libs.koin.compose)

            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.marsys.smarthome.api)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.expect.core)
            implementation(libs.kotlin.test)

            implementation(libs.ktor.client.mock)

            implementation(libs.test.balloon.core)
        }
    }
}
