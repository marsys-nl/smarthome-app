package network.marsys.conventions

import network.marsys.conventions.coverage.KoverCoverageComparator
import network.marsys.conventions.coverage.KoverCoverageReportReader
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.util.Locale

@DisableCachingByDefault(
    because = "Verification does not produce any outputs.",
)
abstract class VerifyKoverBaselineTask : KoverBaselineTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val baselineFile: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val referenceBaselineFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val current = KoverCoverageReportReader.read(
            reportFile.get().asFile,
        )

        val baseline = KoverCoverageReportReader.read(
            baselineFile.get().asFile,
        )

        val reference = referenceBaselineFile.orNull?.let {
            KoverCoverageReportReader.read(it.asFile)
        }

        val comparisons = buildMap {
            put(
                "Current coverage against baseline",
                KoverCoverageComparator.compare(
                    baseline = baseline,
                    current = current,
                ),
            )

            if (reference != null) {
                put(
                    "Baseline against reference baseline",
                    KoverCoverageComparator.compare(
                        baseline = reference,
                        current = baseline,
                    ),
                )

                put(
                    "Current coverage against reference baseline",
                    KoverCoverageComparator.compare(
                        baseline = reference,
                        current = current,
                    ),
                )
            }
        }

        comparisons.forEach { (name, result) ->
            logResult(name, result)
        }

        val failedComparisons = comparisons.filterValues {
            !it.isSuccessful
        }

        if (failedComparisons.isNotEmpty()) {
            throw GradleException(
                failedComparisons.keys.joinToString(
                    separator = "\n    ",
                    prefix = "Coverage verification failed:\n    ",
                ),
            )
        }

        logger.lifecycle("Kover baseline verification passed.")
    }

    private fun logResult(
        name: String,
        result: KoverCoverageComparator.Result,
    ) {
        logger.lifecycle("\n$name:")

        result.addedClasses.forEach {
            logger.lifecycle("    ADDED: $it")
        }

        result.removedClasses.forEach {
            logger.lifecycle("    REMOVED: $it")
        }

        result.changes.forEach { change ->
            logger.lifecycle(
                "    ${change.classification.name.uppercase()}: " +
                    "${change.className} [${change.metric}]\n" +
                    "        Missed:     " +
                    "${change.baseline.missed} -> " +
                    "${change.current.missed}\n" +
                    "        Covered:    " +
                    "${change.baseline.covered} -> " +
                    "${change.current.covered}\n" +
                    "        Coverage:   " +
                    "${format(change.baseline.percentage)} -> " +
                    format(change.current.percentage),
            )
        }

        logger.lifecycle(
            "    Improvements: ${result.improvements.size}",
        )

        logger.lifecycle(
            "    Regressions:  ${result.regressions.size}",
        )

        logger.lifecycle(
            if (result.isSuccessful) {
                "    PASSED"
            } else {
                "    FAILED"
            },
        )
    }

    private fun format(percentage: Double): String =
        String.format(
            Locale.ROOT,
            "%.4f%%",
            percentage,
        )
}
