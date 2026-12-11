package network.marsys.conventions.coverage

internal data class CoverageCounter(
    val missed: Int,
    val covered: Int,
) {
    init {
        require(missed >= 0) {
            "Missed count must not be negative."
        }

        require(covered >= 0) {
            "Covered count must not be negative."
        }
    }

    val total: Long
        get() = missed.toLong() + covered

    val percentage: Double
        get() = if (total == 0L) {
            100.0
        } else {
            covered.toDouble() / total * 100
        }

    val fullyCovered: Boolean
        get() = missed == 0

    fun hasLowerCoverageThan(other: CoverageCounter): Boolean =
        when {
            fullyCovered ->
                false

            other.fullyCovered ->
                true

            else ->
                covered.toLong() * other.missed <
                    other.covered.toLong() * missed
        }

    companion object {
        val Zero = CoverageCounter(
            missed = 0,
            covered = 0,
        )
    }
}
