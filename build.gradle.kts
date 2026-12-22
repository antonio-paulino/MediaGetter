import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

group = "pt.paulinoo"
version = "2.1.0"

val mainClassName = "pt.paulinoo.mediagetter.MainKt"

repositories {
    google()
    mavenCentral()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3)
    implementation(libs.coroutines.core)
    implementation(libs.coil.compose)
    implementation(libs.coil.network)
    implementation(libs.okhttp)
    implementation(libs.json)
    implementation(libs.slf4j.api)
    runtimeOnly(libs.slf4j.simple)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

kotlin {
    jvmToolchain(21)
}

tasks.processResources {
    val properties = mapOf("version" to version.toString())
    inputs.properties(properties)
    filesMatching("app.properties") { expand(properties) }
}

tasks.test {
    useJUnitPlatform()
}

// --- Bundled ffmpeg ---
// Windows packages ship their own ffmpeg so the app works right after installing.
// To upgrade it, change both values (the digest is on the GitHub release page).
val ffmpegVersion = "9.1"
val ffmpegSha256 = "b9bbbb3acece000cbeec994f856649354e52c773807841e78908374b24d658fd"

val hostIsWindows = System.getProperty("os.name").startsWith("Windows")
val bundledResources = layout.buildDirectory.dir("app-resources")

val downloadFfmpeg by tasks.registering(VerifiedDownload::class) {
    url = "https://github.com/GyanD/codexffmpeg/releases/download/" +
        "$ffmpegVersion/ffmpeg-$ffmpegVersion-essentials_build.zip"
    sha256 = ffmpegSha256
    // In the Gradle home, so `clean` doesn't cost another ~120 MB download.
    destination = gradle.gradleUserHomeDir.resolve("caches/mediagetter/ffmpeg-$ffmpegVersion.zip")
}

val bundleFfmpeg by tasks.registering(Sync::class) {
    from(zipTree(downloadFfmpeg.flatMap { it.destination })) {
        include("*/bin/ffmpeg.exe", "*/bin/ffprobe.exe", "*/LICENSE", "*/README.txt")
        eachFile {
            path = when (name) {
                "LICENSE" -> "ffmpeg-LICENSE.txt"
                "README.txt" -> "ffmpeg-README.txt"
                else -> name
            }
        }
        includeEmptyDirs = false
    }
    // Compose only packages the folder matching the target platform.
    into(bundledResources.map { it.dir("windows-x64") })
}

if (hostIsWindows) {
    tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(bundleFfmpeg) }
}

// --- Packaging ---
compose.desktop {
    application {
        mainClass = mainClassName

        // Keep the footprint small. Measured on the packaged app: starting from a small
        // heap and skipping the optimising compiler takes a fifth off the memory in use
        // and halves the CPU time, as an app that mostly waits never earns it back.
        jvmArgs += listOf(
            "-Xms24m", "-Xmx512m", "-XX:MaxMetaspaceSize=128m",
            "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1"
        )

        nativeDistributions {
            // Each system builds only its own.
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Dmg, TargetFormat.Deb)
            if (hostIsWindows) appResourcesRootDir = bundledResources
            packageName = "MediaGetter"
            packageVersion = project.version.toString()
            description = "Descarrega vídeo e áudio do YouTube"
            vendor = "paulinoo"

            windows {
                iconFile = file("packaging/windows/MediaGetter.ico")
                // Identifies the app across versions, so that updates replace it. Never change.
                upgradeUuid = "f5e2d123-7994-4205-b3f2-48daac505b1d"
                menuGroup = "MediaGetter"
                shortcut = true
                dirChooser = true
            }
            macOS {
                iconFile = file("packaging/macos/MediaGetter.icns")
                bundleID = "pt.paulinoo.mediagetter"
            }
            linux {
                iconFile = file("src/main/resources/icon.png")
                shortcut = true
            }
        }
    }
}

tasks.register<Jar>("uberJar") {
    description = "Builds a single runnable JAR with every dependency (no bundled ffmpeg)."
    group = "build"
    archiveClassifier = "uber"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest { attributes["Main-Class"] = mainClassName }
    from(sourceSets.main.get().output)
    from(configurations.runtimeClasspath.map { files -> files.map { if (it.isDirectory) it else zipTree(it) } })
    // Signatures of individual libraries don't hold for the merged JAR.
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}
