package network.marsys.conventions.coverage

import org.w3c.dom.Element
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

internal object KoverCoverageReportReader {
    fun read(file: File): CoverageReport {
        val document = documentBuilderFactory()
            .newDocumentBuilder()
            .parse(file)

        require(document.documentElement.tagName == "report") {
            "Invalid coverage report: ${file.path}"
        }

        val classes = document.getElementsByTagName("class")

        require(classes.length > 0) {
            "Coverage report does not contain any classes: ${file.path}"
        }

        return CoverageReport(
            classes = buildMap {
                for (index in 0 until classes.length) {
                    val element = classes.item(index) as Element

                    val name = element.getAttribute("name")
                        .replace('/', '.')

                    require(name.isNotBlank()) {
                        "Encountered a class without a name."
                    }

                    require(put(name, readClass(element)) == null) {
                        "Duplicate class in coverage report: $name"
                    }
                }
            },
        )
    }

    private fun readClass(element: Element): ClassCoverage =
        ClassCoverage(
            counters = buildMap {
                val children = element.childNodes

                for (index in 0 until children.length) {
                    val child = children.item(index) as? Element
                        ?: continue

                    if (child.tagName != "counter") {
                        continue
                    }

                    val metric = CoverageMetric.entries
                        .firstOrNull {
                            it.name == child.getAttribute("type")
                        }
                        ?: continue

                    val counter = CoverageCounter(
                        missed = child.getAttribute("missed").toInt(),
                        covered = child.getAttribute("covered").toInt(),
                    )

                    require(put(metric, counter) == null) {
                        "Duplicate counter for metric $metric."
                    }
                }
            },
        )

    private fun documentBuilderFactory(): DocumentBuilderFactory =
        DocumentBuilderFactory.newInstance().apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)

            setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
            setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")

            isExpandEntityReferences = false
        }
}
