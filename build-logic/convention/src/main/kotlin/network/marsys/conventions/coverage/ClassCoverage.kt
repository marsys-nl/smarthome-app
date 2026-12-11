package network.marsys.conventions.coverage

internal data class ClassCoverage(
    val counters: Map<CoverageMetric, CoverageCounter>,
) {
    operator fun get(metric: CoverageMetric): CoverageCounter =
        counters[metric] ?: CoverageCounter.Zero

    val fullyCovered: Boolean
        get() = counters.values.all { it.fullyCovered }

    companion object {
        val Empty = ClassCoverage(
            counters = emptyMap(),
        )
    }
}
