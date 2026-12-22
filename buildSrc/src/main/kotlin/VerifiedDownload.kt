import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.URI
import java.security.DigestInputStream
import java.security.MessageDigest

/** Downloads a file and refuses it unless its contents are exactly the expected ones. */
abstract class VerifiedDownload : DefaultTask() {

    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputFile
    abstract val destination: RegularFileProperty

    @TaskAction
    fun download() {
        val target = destination.get().asFile
        val partial = File(target.path + ".part")
        val digest = MessageDigest.getInstance("SHA-256")

        URI(url.get()).toURL().openStream().use { input ->
            partial.outputStream().use { DigestInputStream(input, digest).copyTo(it) }
        }

        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!actual.equals(sha256.get(), ignoreCase = true)) {
            partial.delete()
            throw GradleException("Checksum mismatch for ${url.get()}: expected ${sha256.get()}, got $actual")
        }
        target.delete()
        if (!partial.renameTo(target)) throw GradleException("Could not write $target")
    }
}
