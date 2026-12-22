plugins {
    `java-base`

    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.multiplatform.library) apply false
    alias(libs.plugins.build.konfig) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.kover) apply true
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.marsys.smarthome.apply.ios.version) apply false
    alias(libs.plugins.marsys.smarthome.detekt) apply false
    alias(libs.plugins.marsys.smarthome.kover.baseline) apply true
    alias(libs.plugins.test.balloon) apply false
}

val ktlint = configurations.create("ktlint")

dependencies {
    ktlint(libs.ktlint) {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
}

kover {
    merge {
        allProjects {
            it.buildFile.exists()
        }
    }

    reports {
        filters {
            excludes {
                classes.addAll(
                    "*.generated.resources.*",
                    // Ignored as the scaffold is a composable method (it calculates placement, but as it is composable, it should be ui-tested)
                    "network.marsys.smarthome.shared.feature.onboarding.components.OnboardingScreenScaffoldKt",
                    // Ignored as the ColorScheme is a mere data class that conveys colors.
                    "network.marsys.smarthome.shared.library.design.theme.ColorScheme",
                )

                // Exclude code annotated by @ExcludeFromCoverage and composables
                annotatedBy("*.ExcludeFromCoverage", "*.Composable")

                // Don't include dependency injection code in coverage reports
                classes(
                    "*.di.*",
                    $$$"*$$inlined$inject$default*",
                )

                // Don't include the general entry point
                classes(
                    "network.smarthome.shared.library.SmartHomeApp*",
                )

                // Don't include generated and resource files
                classes(
                    "*.generated.resources.*",
                    "*.shared.library.resources.*",
                )
            }
        }

//        verify {
//            rule {
//                groupBy.set(GroupingEntityType.CLASS)
//
//                minBound(
//                    minValue = 100,
//                    coverageUnits = CoverageUnit.BRANCH,
//                    aggregationForGroup = AggregationType.COVERED_PERCENTAGE,
//                )
//            }
//        }
    }
}

koverBaseline {
    reportFile.set(kover.reports.total.xml.xmlFile)

    providers.gradleProperty("coverageReferenceFile")
        .orNull
        ?.let {
            referenceBaselineFile.set(
                layout.projectDirectory.file(it),
            )
        }
}

subprojects {
    configurations.configureEach {
        resolutionStrategy {
            cacheChangingModulesFor(5, "minutes")
        }
    }
}

tasks.register("ktlintCheck", JavaExec::class) {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Check Kotlin code style"
    classpath = ktlint
    mainClass.set("io.github.ktlint.core.Main")
    args(
        "**.kt",
        "**.kts",
        "!**/build/**",
    )
}
