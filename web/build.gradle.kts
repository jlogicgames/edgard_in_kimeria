import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import org.teavm.gradle.api.OptimizationLevel
import org.teavm.gradle.tasks.GenerateJavaScriptTask

val gdxVersion = project.property("gdxVersion") as String
val appName = project.property("appName") as String

plugins {
    id("com.github.xpenatan.gdx-teavm") version "1.6.2"
}

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.github.xpenatan.gdx-teavm:gdx-controllers-web:1.6.2")

    // The backend's classes come with the line above, so the tests run the versions the build does.
    testImplementation("org.junit.jupiter:junit-jupiter:${project.property("junitVersion")}")
    testImplementation("org.ow2.asm:asm:${project.property("asmVersion")}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:${project.property("junitPlatformVersion")}")
}

tasks.test {
    useJUnitPlatform()
    mustRunAfter(":core:allocationTest") // which runs with no other test JVM beside it
}
// The web tests are part of the check everyone runs, in CI too.
project(":core").tasks.named("check") { dependsOn(tasks.named("test")) }

val faviconDir = layout.projectDirectory.dir("src/main/webapp")
val runtimeAssetsDir = layout.buildDirectory.dir("runtime-assets")
val prepareRuntimeAssets = tasks.register<Sync>("prepareRuntimeAssets") {
    from(rootProject.file("assets"))
    into(runtimeAssetsDir)
    exclude("**/.DS_Store", "**/*.tiled-session", "**/*.tiled-project", "images/ui/boss/README.md")
}

val releaseWebappDir = layout.buildDirectory.dir("dist/js/release/webapp")

// TeaVM's dev server defaults to port 8080 and fails outright (with a confusing HTTP 404
// from whatever else owns the port) when that is taken. Take the first free port instead.
fun isPortInUse(port: Int): Boolean {
    // A connect check catches listeners bound to one loopback address only (e.g. a dev
    // server on 127.0.0.1), which a wildcard bind test alone can miss on macOS.
    for (host in listOf("127.0.0.1", "::1")) {
        try {
            Socket().use { it.connect(InetSocketAddress(host, port), 200) }
            return true
        } catch (_: IOException) {
            // nothing listening on this address
        }
    }
    return try {
        ServerSocket(port).close()
        false
    } catch (_: IOException) {
        true
    }
}

fun firstFreePort(from: Int): Int =
    (from until from + 100).firstOrNull { !isPortInUse(it) }
        ?: throw GradleException("No free port for the dev server in $from..${from + 99}")

// Pick once per build: the plugin reads the port from several tasks, and once the dev
// server is up it holds the port, so re-probing would hand the next reader a different one.
val devServerPort: Int by lazy { firstFreePort(8080) }

gdxTeaVM {
    assets(runtimeAssetsDir.get().asFile)

    webDefaults {
        mainClass = "com.jlogicsoftware.kimeria.web.WebLauncher"
        htmlTitle = appName
        serverPort = providers.provider { devServerPort }
    }

    // Unnamed target: `./gradlew :web:gdx_teavm_web_js_run` for local dev,
    // with the TeaVM dev server rebuilding and reloading on change.
    js {
        mainClass = "com.jlogicsoftware.kimeria.web.DebugWebLauncher"
        devServer {
            enabled = true
            autoReload = true
            // Serve favicon.ico from the site root (the plugin's generated
            // index.html has no <link rel="icon">, so browsers request it).
            staticDirs.from(faviconDir)
        }
    }

    // Named "release" target: `./gradlew :web:gdx_teavm_web_js_release_build`
    // produces the static, minified output the GitHub Pages workflow deploys.
    js("release") {
        obfuscated = true
        optimization = OptimizationLevel.AGGRESSIVE
        debugInformation = false
        sourceMap = false
    }
}

// Every task that reads the runtime assets from disk: the dev servers and the run tasks
// (which do not pass through the compile tasks), the compile tasks, and the generate tasks
// behind the unnamed JS and Wasm GC builds. Matched by pattern so a renamed or added target
// keeps working; the guard below fails the build if the dev-server pattern stops matching.
fun readsRuntimeAssets(name: String): Boolean =
    name.endsWith("DevServer") ||
        (name.startsWith("gdx_teavm_web_") && (name.endsWith("_run") || name.endsWith("_compile"))) ||
        name == "generateJavaScript" || name == "generateWasmGC"
tasks.matching { readsRuntimeAssets(it.name) }.configureEach {
    dependsOn(prepareRuntimeAssets)
}
afterEvaluate {
    check(tasks.names.any { it.endsWith("DevServer") }) {
        "No TeaVM dev-server task matches the runtime-assets pattern; update readsRuntimeAssets in web/build.gradle.kts"
    }
}

val releaseCompileTaskName = "gdx_teavm_web_js_release_compile"

val verifyWebReleaseSettings = tasks.register("verifyWebReleaseSettings") {
    group = "verification"
    description = "Asserts effective TeaVM release target settings."
    doLast {
        val task = tasks.findByName(releaseCompileTaskName) as? GenerateJavaScriptTask
            ?: throw GradleException("TeaVM release compile task was not registered as a JavaScript task")
        check(task.mainClass.get() == "com.jlogicsoftware.kimeria.web.WebLauncher") {
            "Pages release must enter through WebLauncher"
        }
        check(task.optimization.get() == OptimizationLevel.AGGRESSIVE) {
            "Pages release must use TeaVM AGGRESSIVE optimization"
        }
        check(task.obfuscated.get()) { "Pages release must remain obfuscated" }
        check(!task.debugInformation.get()) { "Pages release must omit TeaVM debug information" }
        check(!task.sourceMap.get()) { "Pages release must omit source maps" }
    }
}

tasks.matching { it.name == releaseCompileTaskName }.configureEach {
    dependsOn(verifyWebReleaseSettings)
    // The TeaVM task writes into a stable directory. Clear it before every
    // compile so a removed file cannot survive from an earlier build.
    doFirst {
        val output = releaseWebappDir.get().asFile
        if (output.exists() && !output.deleteRecursively()) {
            throw GradleException("Could not remove stale Pages output directory: $output")
        }
    }
}

// The release build's generated index.html has no <link rel="icon">, so browsers
// request /favicon.ico from the root; copy it next to index.html.
tasks.matching { it.name == "gdx_teavm_web_js_release_build" }.configureEach {
    dependsOn(":lwjgl3:validateLocalization")
    doLast {
        copy {
            from(faviconDir)
            into(releaseWebappDir)
        }
        val index = releaseWebappDir.get().asFile.resolve("index.html")
        val html = index.readText()
        check(html.contains("</head>")) { "Generated index.html has no head element" }
        val appScript = "src=\"app.js\""
        check(html.contains(appScript)) { "Generated index.html has no app.js script" }
        val appHash = MessageDigest.getInstance("SHA-256")
            .digest(releaseWebappDir.get().file("app.js").asFile.readBytes())
            .joinToString("") { "%02x".format(it) }
        // Mobile browser metadata (#226): iOS reads it from the static document when a home-screen shortcut is made.
        // The template's `height: 100vh` is the large viewport on iOS (under the toolbars): use the visible one.
        check(html.contains("height: 100vh")) { "Generated index.html no longer has the 100vh body rule this build patches" }
        // Link preview (OG and Twitter card): LinkedIn, Telegram, Slack and the like read these from the static document and need absolute URLs.
        // The image is a 1200x630 frame of the game (web/src/main/webapp/og-image.png), copied next to index.html with the icons.
        val pageUrl = "https://jlogicgames.github.io/edgard_in_kimeria/"
        val shareTitle = "Edgard in Kimeria: a 1994 DOS platformer, remade"
        val shareDescription = "A remake of the 1994 MS-DOS arcade puzzle-platformer. A wandering warrior, a witch's curse and a night forest full of traps. Play free in your browser."
        val mobileHead = """
    <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
    <meta name="apple-mobile-web-app-capable" content="yes">
    <meta name="mobile-web-app-capable" content="yes">
    <meta name="apple-mobile-web-app-status-bar-style" content="black">
    <meta name="apple-mobile-web-app-title" content="Edgard in Kimeria">
    <meta name="theme-color" content="#000000">
    <link rel="manifest" href="manifest.webmanifest">
    <link rel="apple-touch-icon" href="apple-touch-icon.png">
    <link rel="icon" href="favicon.ico">
    <meta name="description" content="$shareDescription">
    <link rel="canonical" href="$pageUrl">
    <meta property="og:type" content="website">
    <meta property="og:site_name" content="Edgard in Kimeria">
    <meta property="og:title" content="$shareTitle">
    <meta property="og:description" content="$shareDescription">
    <meta property="og:url" content="$pageUrl">
    <meta property="og:image" content="${pageUrl}og-image.png">
    <meta property="og:image:type" content="image/png">
    <meta property="og:image:width" content="1200">
    <meta property="og:image:height" content="630">
    <meta property="og:image:alt" content="The Edgard in Kimeria title and the Play button, framed by two crowned shields.">
    <meta name="twitter:card" content="summary_large_image">
    <meta name="twitter:title" content="$shareTitle">
    <meta name="twitter:description" content="$shareDescription">
    <meta name="twitter:image" content="${pageUrl}og-image.png">
    """.trimEnd() + "\n    "
        check(html.contains("<title>$appName</title>")) { "Generated index.html no longer has the <title> this build patches" }
        index.writeText(html.replace("</head>", mobileHead + "</head>")
            .replace("<title>$appName</title>", "<title>Edgard in Kimeria</title>")
            .replace("height: 100vh;", "height: 100vh;\n                height: 100dvh;")
            .replace(appScript, "src=\"app.js?v=$appHash\""))
        val serverMetadata = releaseWebappDir.get().asFile.resolve("WEB-INF")
        if (serverMetadata.exists() && !serverMetadata.deleteRecursively()) {
            throw GradleException("Could not remove server-only Pages metadata: $serverMetadata")
        }
        fileTree(releaseWebappDir.get().asFile).matching {
            include("**/.DS_Store", "**/*.tiled-session", "**/*.tiled-project", "assets/images/ui/boss/README.md")
        }.files.forEach {
            if (!it.delete()) throw GradleException("Could not remove non-runtime Pages asset: $it")
        }
    }
}

tasks.register<Exec>("verifyWebReleaseArtifact") {
    group = "verification"
    description = "Validates the exact static artifact uploaded to GitHub Pages."
    dependsOn("gdx_teavm_web_js_release_build")
    workingDir = rootProject.projectDir
    commandLine(
        if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3",
        "tools/check_web_release_artifact.py",
    )
}
