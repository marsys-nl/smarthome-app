plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.marsys.smarthome.detekt)
    alias(libs.plugins.test.balloon)
}

group = "network.marsys.smarthome.shared.infrastructure.entity"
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
            implementation(projects.shared.application.hub)
            implementation(projects.shared.data.demo)
            implementation(projects.shared.data.entity)
            implementation(projects.shared.domain.entity)
            implementation(projects.shared.library.core)
            implementation(projects.shared.library.network)

            implementation(libs.koin.compose)

            implementation(libs.ktor.client.core)

            implementation(libs.marsys.smarthome.api)
            implementation(libs.marsys.smarthome.domain)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.expect.core)
            implementation(libs.kotlinx.coroutines.test)

            implementation(libs.ktor.client.mock)

            implementation(libs.test.balloon.core)
        }

        named("androidHostTest") {
            dependencies {
                implementation(libs.junit4)
            }
        }
    }
}
