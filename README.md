# MediaGetter

<img src="packaging/windows/MediaGetter.ico" width="72" align="left" alt="MediaGetter">

A clean, lightweight **desktop GUI for [yt-dlp](https://github.com/yt-dlp/yt-dlp)**.
Search YouTube or paste a URL (from any of the 1000+ sites yt-dlp supports),
pick your quality and format, and download — with real-time progress, a download
queue and a polished Material 3 interface.

<br clear="left">

Built with **Kotlin + Compose Desktop**. It drives `yt-dlp` and `ffmpeg` under the
hood. The Windows app ships with ffmpeg inside, and anything else that is missing is
fetched automatically, so there's nothing to install by hand.

---

## Features

### Download
- 🔎 **Search** YouTube or **download from a URL** (any yt-dlp-supported site)
- 📋 **Playlists & channels** of any length — choose which entries to grab; files are numbered,
  kept in their own folder, and the ones you already have are skipped
- 🚀 **One-click download** from the search results or from a link you've just copied, repeating
  the choices of your last download. Links can also be dragged in from the browser
- 🔑 **Private, members-only and age-restricted videos**, using the sign-ins of your browser
  or a `cookies.txt` file
- 🗂️ **Download queue** — parallel downloads (1–4), per-item progress and
  **cancel / retry / remove**. It survives closing the app: unfinished downloads resume
- 🎚️ Pick **video quality** (resolution, FPS, size) or **audio only**
- 🎵 **Audio conversion** — MP3 / M4A / Opus / FLAC / WAV (cover art embedded where supported)
- ✂️ **Clip a section**, 🛡️ **SponsorBlock** removal, 💬 **subtitles**, 📑 **chapters**
- ⚡ **One-click presets** — Best, 1080p, Smallest, MP3
- 🎯 **Max-compatibility mode** — prefer H.264/AAC MP4 for playback on any device
- 📊 Real-time **progress** (percentage, speed, ETA, phase)
- 📁 Per-download or default **output folder**; existing files are never overwritten

### App
- 🔔 A **notification** when the queue finishes while you're elsewhere, and progress on the
  **taskbar** button
- 🆕 Tells you when a **new version** is out (can be turned off)
- 🌙 **Light / dark theme**, persisted with the rest of your settings
- ⚙️ **Settings** in `~/.mediagetter/settings.json` (folder, default format,
  speed limit, parallel downloads, JS runtime, …)
- 🔧 Keeps **yt-dlp up to date** automatically (checked every 3 days; can be turned off)

---

## Cross-platform

MediaGetter is developed and tested on **Windows**. The code also supports **macOS and
Linux**, but those are not regularly tested. Each tool is taken from the first place
that has it:

| Tool   | 1. Bundled | 2. System (`PATH`) | 3. Auto-download |
|--------|:----------:|:------------------:|------------------|
| ffmpeg | ✅ Windows | ✅ | Windows (gyan.dev), Linux (johnvansickle), macOS (evermeet) |
| yt-dlp | —¹ | ✅ | all platforms (official release binary) |
| JavaScript runtime² | — | ✅ deno or node | deno, if enabled in Settings |

¹ Not bundled on purpose: sites change constantly, so a shipped copy would soon be stale.<br>
² yt-dlp needs one for full YouTube support; without it some formats are missing.

---

## Run / build / test

Requirements: **JDK 21** installed. Gradle finds and uses it even if `JAVA_HOME` points to
another version, and comes with the wrapper.

```bash
./gradlew run     # run from source
./gradlew test    # run the unit tests
./gradlew build   # compile + test
```

### Packaging

```bash
./gradlew createDistributable   # portable app image (folder with the launcher + bundled JRE)
./gradlew packageMsi            # Windows installer (.msi) — WiX is fetched automatically
./gradlew packageDmg            # macOS (on a Mac)
./gradlew packageDeb            # Debian/Ubuntu (on Linux)
```

The Windows installer/icon are configured in `build.gradle.kts`; `createDistributable`
works on every platform and produces a native launcher plus a trimmed bundled runtime.

On Windows, the first `run` or packaging build downloads a pinned ffmpeg (~120 MB),
checks its SHA-256 and caches it in the Gradle home. To upgrade ffmpeg, change
`ffmpegVersion` and `ffmpegSha256` in `build.gradle.kts`.

---

## Architecture

MediaGetter is a careful **GUI over the yt-dlp and ffmpeg command lines**. The code is
split into layers, and dependencies only ever point inwards:

```
        ui  ──────►  application  ──────►  domain
                          ▲                   ▲
                          └── infrastructure ─┘
```

| Package | Holds | May depend on |
|---------|-------|---------------|
| `domain` | Models and pure decisions: which tracks to pick, what the user's input means | nothing |
| `application` | What the app does: download queue, settings, tools. Declares *ports*, the interfaces it needs from the outside | `domain` |
| `infrastructure` | Implements the ports with yt-dlp, processes, files and the desktop | `application`, `domain` |
| `ui` | Compose screens, one package per feature, each driven by a view model | `application`, `domain` |

`AppContainer` is the composition root: the one place that knows the concrete classes and
wires them together. There are no global singletons holding state, so every part can be
tested with simple fakes.

### Where to look

| To change… | Go to |
|------------|-------|
| The flags passed to yt-dlp | `infrastructure/ytdlp/YtDlpArguments` |
| How yt-dlp's output is read | `VideoParser`, `ListingParser`, `ProgressParser`, `YtDlpErrors` (same package) |
| Which formats are chosen by default or by a preset | `domain/format` |
| Queue order, parallelism, cancel and retry | `application/download/DownloadQueue` |
| Where tools are found or downloaded from | `infrastructure/tools` (`ToolFactory`, `ToolCatalog`) |
| Startup and shutdown order | `application/AppSession` |
| A screen | `ui/<feature>`; shared pieces are in `ui/components` |
| Dependency versions | `gradle/libs.versions.toml` |

### Decisions worth knowing

- **Each download runs in a private hidden folder** next to its destination
  (`DownloadWorkspace`). Only the finished file leaves it, so leftovers never mix with the
  user's files and a failed download can resume.
- **Cancelling kills the whole process tree** (`ProcessRunner`): yt-dlp's executable is a
  launcher that spawns the real program, which spawns ffmpeg.
- **Files are written to the side and then moved into place** (`AtomicFiles`,
  `ToolInstaller`), so a crash or lost connection can't leave a corrupt one.
- **Only `UserFacingException` messages reach the screen.** Anything else shows a generic
  message, with the details in `~/.mediagetter/mediagetter.log` (restarted each session).

- **yt-dlp only sees a copy of the user's cookie file** (`CookieJar`), as it rewrites the one
  it is given. The copy is deleted as soon as the command ends.
- **The clipboard is only read when the window gains focus**, and only links to known media
  sites are offered. Nothing else is kept or logged.

### Tests

The suite needs no network and runs in seconds. `ArchitectureTest` fails the build if a
layer imports one it shouldn't, or if a source file outgrows 200 lines.

### Lightweight by design
- The JVM settings in `build.gradle.kts` were chosen by measuring the packaged app: a small
  initial heap, the serial collector and no optimising compiler. It also bundles a trimmed JRE.
- The few icons in use live in `AppIcons`, instead of a 38 MB library.
- `ProcessRunner` keeps only the tail of CLI output, so long downloads can't grow
  memory without bound.
- The queue is event-driven: when nothing is downloading, nothing runs.

---

## Icon

`packaging/windows/MediaGetter.ico` (16→256 px) is used by the Windows build, and
`src/main/resources/icon.png` by the window and taskbar. Regenerate the former with:

```powershell
powershell -ExecutionPolicy Bypass -File packaging\windows\make-icon.ps1
```

---

## License

Personal use. Respect each site's Terms of Service and the copyright of the
content you download.

Windows packages include unmodified [ffmpeg](https://ffmpeg.org) executables from the
[gyan.dev builds](https://github.com/GyanD/codexffmpeg/releases), licensed under the
GPL v3. The licence and build details (`ffmpeg-LICENSE.txt`, `ffmpeg-README.txt`) are
in the app's `resources` folder.
