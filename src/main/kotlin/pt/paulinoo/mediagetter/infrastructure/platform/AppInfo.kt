package pt.paulinoo.mediagetter.infrastructure.platform

import pt.paulinoo.mediagetter.domain.model.AppVersion
import java.util.Properties

/** Facts about this build of the app, filled in by Gradle. */
object AppInfo {

    const val REPOSITORY = "antonio-paulino/MediaGetter"

    val version: AppVersion? by lazy {
        AppInfo::class.java.getResourceAsStream("/app.properties")
            ?.use { Properties().apply { load(it) } }
            ?.getProperty("version")
            ?.let(AppVersion::parse)
    }
}
