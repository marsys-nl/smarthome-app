package network.marsys.conventions

import org.gradle.api.file.RegularFileProperty

abstract class KoverBaselineExtension {
    abstract val reportFile: RegularFileProperty
    abstract val baselineFile: RegularFileProperty
    abstract val referenceBaselineFile: RegularFileProperty
}
