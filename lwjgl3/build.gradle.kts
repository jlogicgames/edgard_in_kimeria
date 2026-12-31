import java.util.Properties

val gdxVersion = project.property("gdxVersion") as String
val appName = project.property("appName") as String

plugins {
    application
    id("org.beryx.runtime") version "2.0.1"
}

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    implementation("com.badlogicgames.gdx-controllers:gdx-controllers-desktop:2.2.4")
}

// A separate source set (and classpath) for the one-off font-baking tool
// below, kept off the app's own dependencies -- and so out of the shipped
// jar: the GWT/web build can't run FreeTypeFontGenerator at all, so fonts
// are pre-baked to bitmap files once on desktop here and shipped as plain
// assets for every platform, including this one. gdx-freetype itself isn't
// a runtime dependency of the game anymore, see Assets.font().
sourceSets {
    create("fontBaker") {
        java.srcDir("src/fontBaker/java")
    }
}

val fontBakerImplementation: Configuration = configurations.getByName("fontBakerImplementation")

dependencies {
    fontBakerImplementation(project(":core"))
    fontBakerImplementation("com.badlogicgames.gdx:gdx-backend-headless:$gdxVersion")
    fontBakerImplementation("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    fontBakerImplementation("com.badlogicgames.gdx:gdx-freetype:$gdxVersion")
    fontBakerImplementation("com.badlogicgames.gdx:gdx-freetype-platform:$gdxVersion:natives-desktop")
    fontBakerImplementation("com.badlogicgames.gdx:gdx-tools:$gdxVersion") {
        exclude(group = "com.badlogicgames.gdx", module = "gdx-backend-lwjgl")
    }
}

tasks.register<JavaExec>("bakeFonts") {
    description = "Regenerates assets/fonts/generated/*.fnt+.png from the .ttf sources. Run after changing a font, its sizes, or the baked charset."
    classpath = sourceSets["fontBaker"].runtimeClasspath
    mainClass.set("com.jlogicsoftware.kimeria.tools.FontBaker")
    workingDir = rootProject.file("assets")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

val validateLocalization = tasks.register<JavaExec>("validateLocalization") {
    group = "verification"
    description = "Checks all catalogs, source glyphs and every shipped bitmap-font size/page."
    classpath = sourceSets["fontBaker"].runtimeClasspath
    mainClass.set("com.jlogicsoftware.kimeria.tools.LocalizationCheck")
    workingDir = rootProject.file("assets")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

// Pictures of every room at rest, to compare the maps before and after a change (#977). The assets come from the working folder.
sourceSets {
    create("roomPictures") {
        compileClasspath += sourceSets["main"].compileClasspath
        runtimeClasspath += sourceSets["main"].runtimeClasspath
    }
}
tasks.register<JavaExec>("roomPictures") {
    description = "Draws every room of -Plevels=<level>,<level> at its first, middle and last camera into -Pout=<folder>; compare two folders with tools/compare_pictures.py."
    classpath = sourceSets["roomPictures"].runtimeClasspath
    mainClass.set("com.jlogicsoftware.kimeria.tools.RoomPictures")
    workingDir = file(providers.gradleProperty("assetsFolder").getOrElse(rootProject.file("assets").path))
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if (System.getProperty("os.name").startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
    args(providers.gradleProperty("out").getOrElse(layout.buildDirectory.dir("room-pictures").get().asFile.path),
        providers.gradleProperty("levels").getOrElse("forest-0,forest-1,forest-2,forest-3,forest-4"))
}

tasks.named("check") { dependsOn(validateLocalization) }
tasks.named("jar") { dependsOn(validateLocalization) }

// libGDX 1.14.2's gdx-backend-lwjgl3 bundles LWJGL 3.3.3, which fails to
// enumerate monitors (glfwGetPrimaryMonitor() returns NULL) on very new
// macOS releases. Force a newer LWJGL that has the GLFW/Cocoa fix.
val lwjglVersion = "3.4.3"
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.lwjgl") {
            useVersion(lwjglVersion)
        }
    }
}

// libGDX's SharedLibraryLoader calls System.load, a restricted method: JDK 24+
// warns on it and a future JDK will block it unless native access is enabled.
// The classpath is the unnamed module, hence ALL-UNNAMED.
val nativeAccessArgs = listOf("--enable-native-access=ALL-UNNAMED")

// LWJGL's default memory backend on JDK 25+ still uses sun.misc.Unsafe, which
// JDK 25 warns about (terminally deprecated). LWJGL 3.4 ships an FFM-based
// backend for JDK 25+ instead; it is only in the multi-release part of the
// jar, so pick it only when the JVM that runs the game (and, for jpackage,
// supplies the bundled JRE) is that new. Not applied to the fat jar, whose
// flattened layout drops the multi-release classes.
val lwjglMemoryArgs =
    if (JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_25))
        listOf("-Dorg.lwjgl.system.memoryBackend=org.lwjgl.system.MemoryBackendFFM")
    else listOf()

application {
    mainClass.set("com.jlogicsoftware.kimeria.lwjgl3.Lwjgl3Launcher")
}

sourceSets {
    main {
        resources.srcDirs("../assets")
    }
}

tasks.jar {
    archiveBaseName.set(appName)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "com.jlogicsoftware.kimeria.lwjgl3.Lwjgl3Launcher"
        // `java -jar` has no command line to put --enable-native-access on;
        // JDK 24+ honours this manifest attribute instead (older JDKs ignore it).
        attributes["Enable-Native-Access"] = "ALL-UNNAMED"
    }
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) } })
}

// Native installers/app-images via jpackage (bundles its own JRE, so no
// local Java install is needed to play): `.exe`/`.msi` on Windows,
// `.app`/`.dmg` on macOS, `.deb`/`.rpm`/app-image on Linux. jpackage can
// only build for the OS it runs on, so CI runs this per-OS (see
// .github/workflows/deploy-desktop.yml) rather than cross-building.
runtime {
    options.addAll(listOf("--strip-debug", "--compress", "2", "--no-header-files", "--no-man-pages"))

    launcher {
        noConsole = true
        val isMac = org.gradle.internal.os.OperatingSystem.current().isMacOsX
        jvmArgs = nativeAccessArgs + lwjglMemoryArgs + if (isMac) listOf("-XstartOnFirstThread") else listOf()
    }

    jpackage {
        imageName = appName
        installerName = appName
        // jpackage's macOS bundler rejects a leading 0 (rejects "0.0.1", the
        // project's library version) -- app-version needs its own value.
        appVersion = "1.0.0"

        val os = org.gradle.internal.os.OperatingSystem.current()
        // The shield with the sun (D187), each in the format its installer takes; tools/icon_sprites.py writes all three.
        val packagingIcon = when {
            os.isWindows -> "kimeria.ico"
            os.isMacOsX -> "kimeria.icns"
            else -> "kimeria.png"
        }
        imageOptions.addAll(listOf("--icon", rootProject.file("lwjgl3/packaging/$packagingIcon").absolutePath))
        if (os.isWindows) {
            installerOptions.addAll(listOf("--win-menu", "--win-shortcut"))
        } else if (os.isLinux) {
            installerOptions.addAll(listOf("--linux-shortcut", "--linux-package-name", appName))
        } else if (os.isMacOsX) {
            // macOS wants this at 16 characters or under.
            installerOptions.add("--mac-package-name")
            installerOptions.add("Kimeria")
        }
    }
}

// JVM arguments both `run` and `runDev` need to open a window on this machine.
val desktopLaunchArgs: List<String> = buildList {
    addAll(nativeAccessArgs)
    addAll(lwjglMemoryArgs)
    // macOS needs -XstartOnFirstThread for LWJGL3/GLFW to create a window.
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        add("-XstartOnFirstThread")
        // No -Xdock:icon: with it the Dock still showed the generic "exec" tile (measured, #820; it is an AWT option and the game loads no AWT).
        // MacDockIcon sets the shield with the sun (D187) on NSApplication itself; a packaged .app has its .icns.

        // On some very new macOS builds, LWJGL's bundled GLFW native fails
        // to enumerate monitors (glfwGetPrimaryMonitor() returns NULL,
        // crashing window creation with an NPE in Checks.check). If a
        // system GLFW is installed (e.g. `brew install glfw`), prefer it --
        // see README "Troubleshooting" for details.
        val systemGlfw = listOf("/opt/homebrew/lib/libglfw.dylib", "/usr/local/lib/libglfw.dylib")
            .map(::File).firstOrNull { it.exists() }
        if (systemGlfw != null) {
            add("-Dorg.lwjgl.glfw.libname=${systemGlfw.absolutePath}")
        }
    }
}

tasks.named<JavaExec>("run") {
    jvmArgs(desktopLaunchArgs)
    systemProperty("kimeria.debug", "true")
    standardInput = System.`in`
    workingDir = rootProject.file("assets")
}

// ---- Development only: the Swamp's trial rooms (docs/SWAMP_1.md) ----
//
// Rooms no campaign plays yet: a copy of the assets has them in place of forest-1, with a save of its own under build/, so neither the campaign
// nor the player's progress is touched. "Continue" in the menu starts them. runSwampTrial plays the trial rooms of the test fixture, runSwamp the
// level under construction (assets/tiles/swamp-1.level).
fun playInPlaceOfForest1(task: String, what: String, content: Sync.() -> Unit) {
    val copy = layout.buildDirectory.dir(task)
    val assets = tasks.register<Sync>("${task}Assets") {
        description = "Copies the assets with $what in place of forest-1 into build/$task."
        duplicatesStrategy = DuplicatesStrategy.INCLUDE // the last one wins: this list over the level's
        from(rootProject.file("assets"))
        content()
        into(copy.map { it.dir("assets") })
    }
    tasks.register<JavaExec>("run${task.replaceFirstChar { it.uppercase() }}") {
        group = "application"
        description = "Plays $what (docs/SWAMP_1.md) in a window: choose Continue."
        dependsOn(assets)
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("com.jlogicsoftware.kimeria.lwjgl3.Lwjgl3Launcher")
        jvmArgs(desktopLaunchArgs)
        val home = copy.get().dir("home").asFile
        systemProperty("user.home", home.path)
        systemProperty("kimeria.debug", "true")
        workingDir = copy.get().dir("assets").asFile
        doFirst { // a fresh save at forest-1 every time, windowed
            val save = Properties()
            save["next-level"] = "1"
            save["level-order"] = "3"
            save["fullscreen"] = "false"
            home.resolve(".prefs").mkdirs()
            home.resolve(".prefs/edgard-in-kimeria").outputStream().use { save.storeToXML(it, null) }
        }
    }
}
playInPlaceOfForest1("swampTrial", "the Swamp's trial rooms") {
    val rooms = rootProject.file("core/src/test/resources/tiles")
    from(rooms.resolve("swamp-trial")) { include("swamp-trial-*.tmx"); into("tiles/forest") }
    from(rooms) { include("swamp-trial.level"); rename { "forest-1.level" }; into("tiles") }
}
playInPlaceOfForest1("swamp", "the first level of the Swamp as far as it is built") {
    val tiles = rootProject.file("assets/tiles")
    from(tiles.resolve("swamp")) { include("*.tmx"); into("tiles/forest") } // its backdrop over the Forest's
    from(tiles) { include("swamp-1.level"); rename { "forest-1.level" }; into("tiles") }
}

// ---- Development only: hot reload / hot restart ----
//
// Everything below, and the whole src/dev tree, exists only for `./gradlew runDev`. It is a
// separate source set with its own classpath: tasks.jar, the fat jar, jpackage and CI build from
// `main` alone, so none of it can reach a release build, and core has no reference to it.
sourceSets {
    create("dev") {
        java.srcDir("src/dev/java")
    }
}

val devImplementation: Configuration = configurations.getByName("devImplementation")
val devRuntimeOnly: Configuration = configurations.getByName("devRuntimeOnly")

dependencies {
    devImplementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    devImplementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:$gdxVersion")
    // Only the launcher's MacDockIcon from main (#820), never the game or its resources.
    devImplementation(files(sourceSets["main"].output.classesDirs))
    // Not :core -- DevHost loads core itself, from freshly compiled classes, in a throwaway
    // class loader. Only what core needs from its parent loader goes here.
    devRuntimeOnly("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    devRuntimeOnly("com.badlogicgames.gdx-controllers:gdx-controllers-core:2.2.4")
    devRuntimeOnly("com.badlogicgames.gdx-controllers:gdx-controllers-desktop:2.2.4")
}

// The JVM only accepts class redefinition from an agent jar with these manifest attributes.
val devAgentJar = tasks.register<Jar>("devAgentJar") {
    archiveClassifier.set("dev-agent")
    from(sourceSets["dev"].output)
    manifest {
        attributes(
            "Premain-Class" to "com.jlogicsoftware.kimeria.lwjgl3.dev.DevAgent",
            "Can-Redefine-Classes" to "true"
        )
    }
}

tasks.register<JavaExec>("runDev") {
    systemProperty("kimeria.debug", "true")
    group = "application"
    description = "Dev only: runs the game with hot reload (state kept) and hot restart (state reset) on source and asset changes."
    dependsOn(devAgentJar)
    classpath = sourceSets["dev"].runtimeClasspath
    mainClass.set("com.jlogicsoftware.kimeria.lwjgl3.dev.DevLauncher")
    workingDir = rootProject.file("assets")
    standardInput = System.`in`
    doFirst {
        jvmArgs(desktopLaunchArgs)
        jvmArgs("-javaagent:${devAgentJar.get().archiveFile.get().asFile.absolutePath}")
        jvmArgs("-Dkimeria.dev.root=${rootProject.projectDir.absolutePath}")
    }
}
