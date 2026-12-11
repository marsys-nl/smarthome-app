import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.BOOLEAN
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING

plugins {
    alias(libs.plugins.android.multiplatform.library)
    alias(libs.plugins.build.konfig)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.marsys.smarthome.detekt)
}

group = "network.marsys.smarthome.shared.library.core"
version = libs.versions.smarthome.app.name.get()

buildkonfig {
    packageName = "$group"
    exposeObjectWithName = "SmartHomeConfig"

    defaultConfigs {
        buildConfigField(
            type = BOOLEAN,
            name = "DEBUG",
            value = "${libs.versions.smarthome.app.name.get().contains("SNAPSHOT")}",
        )

        buildConfigField(
            type = STRING,
            name = "VERSION_NAME",
            value = "v${libs.versions.smarthome.app.name.get()}",
        )
    }
}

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
            implementation(libs.androidx.lifecycle.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
