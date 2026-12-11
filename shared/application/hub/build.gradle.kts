plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.marsys.smarthome.detekt)
    alias(libs.plugins.test.balloon)
}

group = "network.marsys.smarthome.shared.application.hub"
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
            implementation(projects.shared.library.core)
            implementation(projects.shared.library.store)

            implementation(libs.koin.compose)

            implementation(libs.kotlinx.coroutines.core)

            implementation(libs.marsys.smarthome.domain)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.expect.core)

            implementation(libs.test.balloon.core)
        }

        named("androidHostTest") {
            dependencies {
                implementation(libs.junit4)
            }
        }
    }
}
