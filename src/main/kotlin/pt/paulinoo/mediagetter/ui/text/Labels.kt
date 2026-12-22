package pt.paulinoo.mediagetter.ui.text

import pt.paulinoo.mediagetter.domain.format.Preset
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.domain.model.AudioFormat
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.ClipRange
import pt.paulinoo.mediagetter.domain.model.DownloadChoice
import pt.paulinoo.mediagetter.domain.model.DownloadProgress.Phase
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus
import pt.paulinoo.mediagetter.domain.model.WebBrowser

/** How domain concepts are called on screen. */

val AppTheme.label: String
    get() = when (this) {
        AppTheme.DARK -> "Escuro"
        AppTheme.LIGHT -> "Claro"
    }

val Preset.label: String
    get() = when (this) {
        Preset.BEST -> "Melhor"
        Preset.HD1080 -> "1080p"
        Preset.SMALLEST -> "Mais pequeno"
        Preset.MP3 -> "MP3"
    }

val AudioOutputFormat.label: String
    get() = when (this) {
        AudioOutputFormat.ORIGINAL -> "Original"
        AudioOutputFormat.M4A -> "M4A (AAC)"
        AudioOutputFormat.OPUS -> "Opus"
        else -> name
    }

val AudioFormat.label: String
    get() = listOf(ext.uppercase(), "${bitrate}kbps", formatFileSize(filesize)).joinNotBlank(" • ")

val TaskStatus.label: String
    get() = when (this) {
        TaskStatus.QUEUED -> "Em fila"
        TaskStatus.DOWNLOADING -> "A descarregar"
        TaskStatus.COMPLETED -> "Concluído"
        TaskStatus.FAILED -> "Erro"
        TaskStatus.CANCELLED -> "Cancelado"
    }

val Phase.label: String
    get() = when (this) {
        Phase.PREPARING -> "A preparar"
        Phase.DOWNLOADING -> "A descarregar"
        Phase.MERGING -> "A juntar faixas"
        Phase.PROCESSING -> "A finalizar"
    }

/** Joins the parts that have something to say. */
fun List<String?>.joinNotBlank(separator: String = "  •  "): String =
    filterNot { it.isNullOrBlank() }.joinToString(separator)

val WebBrowser.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

val DownloadChoice.label: String
    get() = when {
        !audioOnly -> maxHeight?.let { "${it}p" } ?: "melhor vídeo"
        audioFormat == AudioOutputFormat.ORIGINAL -> "só áudio"
        else -> audioFormat.label
    }

/** What sets this download apart from others of the same video, e.g. "1080p  •  MP4  •  45.0 MB". */
val DownloadTask.summary: String
    get() = listOf(
        when {
            !isVideo -> "Áudio"
            resolution == null -> "Vídeo"
            resolution.isLimit -> "Até ${resolution.height}p"
            else -> "${resolution.height}p"
        },
        // Once finished, say what it really is.
        outputFile?.extension?.uppercase()
            ?: options.audioFormat.takeIf { !isVideo && it != AudioOutputFormat.ORIGINAL }?.label,
        options.clip.label,
        formatFileSize(fileSize)
    ).joinNotBlank()

private val ClipRange.label: String?
    get() = if (isWholeVideo) null else "${start.trim().ifEmpty { "0:00" }}–${end.trim().ifEmpty { "fim" }}"
