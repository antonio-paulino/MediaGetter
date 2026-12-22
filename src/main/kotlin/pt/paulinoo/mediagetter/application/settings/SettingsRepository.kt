package pt.paulinoo.mediagetter.application.settings

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import pt.paulinoo.mediagetter.application.port.SettingsStorage
import pt.paulinoo.mediagetter.domain.model.Settings
import kotlin.time.Duration.Companion.milliseconds

/** The single source of truth for the user's settings. */
class SettingsRepository(private val storage: SettingsStorage) {

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()
    val current: Settings get() = _settings.value

    /** Guards against saving the defaults over settings that were never read. */
    @Volatile
    private var loaded = false

    fun load() {
        _settings.value = storage.load()
        loaded = true
    }

    fun update(transform: (Settings) -> Settings) = _settings.update(transform)

    /** Saves changes as they settle, until cancelled. */
    suspend fun autosave() {
        _settings.collectLatest {
            delay(SAVE_DELAY)
            flush()
        }
    }

    fun flush() {
        if (loaded) storage.save(current)
    }

    private companion object {
        val SAVE_DELAY = 400.milliseconds
    }
}
