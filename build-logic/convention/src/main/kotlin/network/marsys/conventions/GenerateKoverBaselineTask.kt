package network.marsys.conventions

import network.marsys.conventions.coverage.KoverCoverageReportReader
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@UntrackedTask(because = "The baseline must only be generated explicitly.")
abstract class GenerateKoverBaselineTask : KoverBaselineTask() {
    @get:OutputFile
    abstract val baselineFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val source = reportFile.get().asFile
        val target = baselineFile.get().asFile

        require(source.canonicalFile != target.canonicalFile) {
            "The coverage report and baseline must be different files."
        }

        val report = KoverCoverageReportReader.read(source)

        val targetPath = target.toPath().toAbsolutePath()

        Files.createDirectories(targetPath.parent)

        val temporaryFile = Files.createTempFile(
            targetPath.parent,
            "kover-baseline-",
            ".xml",
        )

        try {
            Files.copy(
                source.toPath(),
                temporaryFile,
                StandardCopyOption.REPLACE_EXISTING,
            )

            Files.move(
                temporaryFile,
                targetPath,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } finally {
            Files.deleteIfExists(temporaryFile)
        }

        logger.lifecycle(
            "Kover baseline generated for ${report.classes.size} classes.",
        )

        logger.lifecycle(
            "Baseline: ${target.path}",
        )
    }
}
