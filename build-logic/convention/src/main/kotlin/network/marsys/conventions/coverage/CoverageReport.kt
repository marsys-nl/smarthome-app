package network.marsys.conventions.coverage

internal data class CoverageReport(
    val classes: Map<String, ClassCoverage>,
) {
    operator fun get(className: String): ClassCoverage? =
        classes[className]
}
