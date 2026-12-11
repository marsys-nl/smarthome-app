package network.marsys.conventions

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

class KoverBaselinePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val configuration = extensions.create(
                "koverBaseline",
                KoverBaselineExtension::class.java,
            )

            configuration.baselineFile.convention(
                layout.projectDirectory.file(
                    "gradle/coverage/baseline.xml",
                ),
            )

            tasks.register<GenerateKoverBaselineTask>(
                "koverGenerateBaseline",
            ) {
                group = "verification"
                description = "Generates the Kover coverage baseline."

                dependsOn("koverXmlReport")

                reportFile.set(configuration.reportFile)
                baselineFile.set(configuration.baselineFile)
            }

            val verifyBaseline =
                tasks.register<VerifyKoverBaselineTask>(
                    "koverVerifyBaseline",
                ) {
                    group = "verification"
                    description = "Verifies coverage against the Kover baseline."

                    dependsOn("koverXmlReport")

                    reportFile.set(configuration.reportFile)
                    baselineFile.set(configuration.baselineFile)
                    referenceBaselineFile.set(
                        configuration.referenceBaselineFile,
                    )
                }

            tasks.matching {
                it.name == "koverVerify" || it.name == "check"
            }.configureEach {
                dependsOn(verifyBaseline)
            }
        }
    }
}
