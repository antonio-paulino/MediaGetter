package pt.paulinoo.mediagetter

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/** Keeps the layers honest: dependencies only ever point inwards. */
class ArchitectureTest {

    private val root = File("src/main/kotlin/pt/paulinoo/mediagetter")
    private val sources = root.walk().filter { it.extension == "kt" }.toList()

    private fun violations(layer: String, vararg forbidden: String): List<String> =
        sources.filter { it.relativeTo(root).invariantSeparatorsPath.startsWith("$layer/") }.flatMap { file ->
            file.readLines()
                .filter { line -> line.startsWith("import ") && forbidden.any { line.startsWith("import $it") } }
                .map { "${file.name}: $it" }
        }

    private fun layer(name: String) = "pt.paulinoo.mediagetter.$name"

    @Test
    fun `sources are found`() = assertTrue(sources.size > 30)

    @Test
    fun `the domain depends on nothing but itself`() = assertEquals(
        emptyList<String>(),
        violations("domain", layer("application"), layer("infrastructure"), layer("ui"), "androidx.", "org.")
    )

    @Test
    fun `the application only knows its ports`() = assertEquals(
        emptyList<String>(),
        violations("application", layer("infrastructure"), layer("ui"), "androidx.", "org.json")
    )

    @Test
    fun `infrastructure and ui don't know each other`() = assertEquals(
        emptyList<String>(),
        violations("infrastructure", layer("ui"), "androidx.") + violations("ui", layer("infrastructure"))
    )

    @Test
    fun `files stay small enough to read in one sitting`() = assertEquals(
        emptyList<String>(),
        sources.filter { it.readLines().size > 200 }.map { it.name }
    )
}
