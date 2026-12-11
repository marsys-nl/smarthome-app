package network.marsys.conventions.coverage

internal object KoverCoverageComparator {
    fun compare(
        baseline: CoverageReport,
        current: CoverageReport,
    ): Result {
        val changes = buildList {
            current.classes.toSortedMap().forEach { (className, coverage) ->
                val previous = baseline[className]
                    ?: ClassCoverage.Empty

                CoverageMetric.entries.forEach { metric ->
                    val before = previous[metric]
                    val after = coverage[metric]

                    if (before != after) {
                        add(
                            Change(
                                className = className,
                                metric = metric,
                                baseline = before,
                                current = after,
                            ),
                        )
                    }
                }
            }
        }

        return Result(
            changes = changes,
            addedClasses = (
                current.classes.keys - baseline.classes.keys
                ).sorted(),
            removedClasses = (
                baseline.classes.keys - current.classes.keys
                ).sorted(),
        )
    }

    data class Result(
        val changes: List<Change>,
        val addedClasses: List<String>,
        val removedClasses: List<String>,
    ) {
        val regressions: List<Change>
            get() = changes.filter {
                it.classification == Change.Classification.Regression
            }

        val improvements: List<Change>
            get() = changes.filter {
                it.classification == Change.Classification.Improvement
            }

        val isSuccessful: Boolean
            get() = regressions.isEmpty()
    }

    data class Change(
        val className: String,
        val metric: CoverageMetric,
        val baseline: CoverageCounter,
        val current: CoverageCounter,
    ) {
        val hasMoreMissedItems: Boolean
            get() = current.missed > baseline.missed

        val hasLowerCoverage: Boolean
            get() = current.hasLowerCoverageThan(baseline)

        val classification: Classification
            get() = when {
                hasMoreMissedItems || hasLowerCoverage ->
                    Classification.Regression

                current.missed < baseline.missed ||
                    baseline.hasLowerCoverageThan(current) ->
                    Classification.Improvement

                else ->
                    Classification.Neutral
            }

        enum class Classification {
            Regression,
            Improvement,
            Neutral,
        }
    }
}
