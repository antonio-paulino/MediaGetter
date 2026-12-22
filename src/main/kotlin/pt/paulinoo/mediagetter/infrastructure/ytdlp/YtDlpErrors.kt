package pt.paulinoo.mediagetter.infrastructure.ytdlp

/** Maps raw yt-dlp output to short, user-facing messages. Pure. */
object YtDlpErrors {

    private const val UNKNOWN = "Ocorreu um erro inesperado. Verifica o URL e a ligação à internet."

    private const val USE_COOKIES = "usa os cookies do teu browser (Definições > Conta)."

    /** The first entry with a text found in the error, ignoring case, gives the message. */
    private val MESSAGES = listOf(
        // About reading the cookies; first, as they would make any video fail.
        listOf("cookie database", "cookies database", "failed to decrypt", "unsupported browser") to
            "Não foi possível ler os cookies do browser. O Firefox é o mais fiável; " +
            "em alternativa, usa um ficheiro cookies.txt (Definições > Conta).",
        listOf("netscape format") to "O ficheiro de cookies não é válido. Exporta-o no formato Netscape.",
        // About the video.
        listOf("private video") to "Este vídeo é privado. Se tens acesso, $USE_COOKIES",
        listOf("members-only", "join this channel") to "Este vídeo é só para membros do canal. Se és membro, $USE_COOKIES",
        listOf("video unavailable", "video is unavailable", "video is not available") to
            "Este vídeo não está disponível.",
        listOf("drm protected", "drm protection") to
            "Este vídeo está protegido por DRM e não pode ser descarregado.",
        listOf("no video formats found") to
            "O yt-dlp não conseguiu obter o vídeo desta página. O site pode ter mudado: " +
            "atualiza o yt-dlp nas Definições ou tenta mais tarde.",
        listOf("unsupported url") to
            "URL não suportado. Se é a página de um programa, abre um episódio e usa esse link.",
        listOf("confirm your age") to "Vídeo com restrição de idade. Para o descarregar, $USE_COOKIES",
        listOf("not a bot") to "O site quer confirmar que não és um robô. Espera um pouco ou $USE_COOKIES",
        listOf("getaddrinfo", "failed to resolve", "network is unreachable", "timed out") to
            "Sem ligação ao site. Verifica a tua internet e tenta de novo.",
        listOf("http error 429") to "Demasiados pedidos ao site. Espera uns minutos e tenta de novo.",
        listOf("http error 403") to "O site recusou o acesso. Atualiza o yt-dlp nas Definições e tenta de novo.",
        listOf("requested format is not available") to
            "Este formato já não está disponível. Abre o vídeo outra vez e escolhe outro.",
        listOf("no space left on device") to "Não há espaço livre em disco."
    )

    /** yt-dlp starts most errors with the site and video they refer to: "[youtube] abc123: ". */
    private val SOURCE = Regex("""^\[[^]]+]\s+(\S+:\s+)?""")

    /** Advice for yt-dlp's own users, which it appends to unexpected errors. */
    private const val REPORT_REQUEST = "; please report this issue"

    /** Returns a concise, human message extracted from yt-dlp's [output]. */
    fun friendly(output: String): String {
        val error = output.lineSequence()
            .firstOrNull { it.startsWith("ERROR:") }
            ?.removePrefix("ERROR:")?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return UNKNOWN
        return MESSAGES.firstOrNull { (texts, _) -> texts.any { error.contains(it, ignoreCase = true) } }
            ?.second
            ?: error.replace(SOURCE, "").substringBefore(REPORT_REQUEST)
    }

    /**
     * True when the only problem was embedding a thumbnail into a container that
     * doesn't support it — the media file itself was still produced.
     */
    fun isThumbnailEmbedFailure(output: String): Boolean =
        output.contains("Supported filetypes for thumbnail embedding", ignoreCase = true)
}
