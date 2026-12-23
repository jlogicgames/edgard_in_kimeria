import java.util.Properties
import java.io.File
import java.time.LocalDate

plugins {
    id("com.android.application") version "9.5.3"
}

val gdxVersion = project.property("gdxVersion") as String
val controllersVersion = "2.2.4"
/** The processor types libGDX ships native libraries for; one APK carries them all (D178). */
val abis = listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")

// D178: versionName is 0.0.0-yyyy-mm-dd, then .2, .3 for later releases of that day; versionCode is yyyymmddNN. Both
// come from android/version.properties, which F-Droid reads (#774); -PandroidVersionName (and -PandroidVersionCode)
// override them.
val versionFile = Properties().apply { file("version.properties").reader().use { load(it) } }
val datedName = Regex("""0\.0\.0-(\d{4})-(\d{2})-(\d{2})(?:\.([2-9]|[1-9]\d))?""")
val appVersionName = providers.gradleProperty("androidVersionName").getOrElse(versionFile.getProperty("versionName"))
val appVersionCode: Int = run {
    val match = datedName.matchEntire(appVersionName)
        ?: throw GradleException("androidVersionName must be 0.0.0-yyyy-mm-dd, optionally with .2 to .99: $appVersionName")
    val (year, month, day, number) = match.destructured
    try {
        LocalDate.of(year.toInt(), month.toInt(), day.toInt())
    } catch (e: java.time.DateTimeException) {
        throw GradleException("androidVersionName has no such date as $year-$month-$day: $appVersionName", e)
    }
    val derived = "$year$month$day${number.ifEmpty { "1" }.padStart(2, '0')}".toInt()
    val given = providers.gradleProperty("androidVersionCode").orNull
        ?: versionFile.getProperty("versionCode").takeIf { appVersionName == versionFile.getProperty("versionName") }
        ?: return@run derived
    if (given != derived.toString()) {
        throw GradleException("androidVersionCode $given does not match androidVersionName $appVersionName ($derived)")
    }
    derived
}

// D178: the release key comes from the environment (the release workflow's secrets), never from a file in the repository.
val signingVariables = listOf("ANDROID_KEYSTORE_FILE", "ANDROID_KEYSTORE_PASSWORD", "ANDROID_KEY_ALIAS", "ANDROID_KEY_PASSWORD")
val signingValues = signingVariables.associateWith { providers.environmentVariable(it).orNull?.takeIf(String::isNotEmpty) }
val missingSigning = signingValues.filterValues { it == null }.keys

// F-Droid builds the release itself, unsigned, and compares it with the published signed APK (#774). The gates are not
// run there: they ran when the release workflow built the same commit.
val fdroidBuild = providers.gradleProperty("fdroidBuild").orNull.let { it != null && it != "false" }

android {
    namespace = "com.jlogicsoftware.kimeria.android"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    enableKotlin = false

    defaultConfig {
        applicationId = "com.jlogicsoftware.kimeria"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    // Google's encrypted dependency list in the signing block is rejected by F-Droid's scanner (#774).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        create("release") {
            if (missingSigning.isEmpty()) {
                storeFile = File(signingValues.getValue("ANDROID_KEYSTORE_FILE")!!)
                storePassword = signingValues["ANDROID_KEYSTORE_PASSWORD"]
                keyAlias = signingValues["ANDROID_KEY_ALIAS"]
                keyPassword = signingValues["ANDROID_KEY_PASSWORD"]
            }
        }
    }

    buildTypes {
        debug {
            // Installs beside the release build.
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (fdroidBuild) null else signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // core is written for Java 17; Android before 14 lacks parts of it that it calls (Stream.toList).
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        // core's jar also carries ../assets as classpath resources (the desktop and web builds read them there). The
        // app reads them as Android assets, so they are left out of the jar's copy: each file is in the APK once.
        resources.excludes += rootProject.file("assets").listFiles()!!.map { if (it.isDirectory) "${it.name}/**" else it.name }
    }
}

val natives = configurations.create("natives")

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")
    implementation("com.badlogicgames.gdx-controllers:gdx-controllers-android:$controllersVersion")
    implementation("androidx.core:core:1.17.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    abis.forEach { natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-$it") }
}

/** Unpacks the native libraries of each processor type into the <abi>/ folders the APK packager reads. */
abstract class UnpackNatives : DefaultTask() {
    @get:InputFiles abstract val jars: ConfigurableFileCollection
    @get:Input abstract val abiNames: ListProperty<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations
    @get:Inject abstract val archives: ArchiveOperations

    @TaskAction fun unpack() {
        files.delete { delete(outputDir) }
        abiNames.get().forEach { abi ->
            val jar = jars.files.singleOrNull { it.name.endsWith("-natives-$abi.jar") }
                ?: throw GradleException("No native library jar for $abi")
            files.copy {
                from(archives.zipTree(jar))
                include("*.so")
                into(outputDir.get().dir(abi))
            }
        }
    }
}

/** The game's assets as the web build ships them: everything in ../assets but editor files and web-only art. */
abstract class StageAssets : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) abstract val source: DirectoryProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations

    @TaskAction fun stage() {
        files.sync {
            from(source)
            into(outputDir)
            exclude("**/.DS_Store", "**/*.tiled-session", "**/*.tiled-project", "images/ui/boss/README.md")
        }
    }
}

/** The launcher icon's picture is the web app's 512 px icon (the shield with the sun, D187), copied here so the repository holds it once. */
abstract class StageIcon : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val icon: RegularFileProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations

    @TaskAction fun stage() {
        files.sync {
            from(icon)
            into(outputDir.get().dir("drawable-nodpi"))
            rename { "ic_launcher_art.png" }
        }
    }
}

val unpackNatives = tasks.register<UnpackNatives>("unpackNatives") {
    jars.from(natives)
    abiNames.set(abis)
}
val stageAssets = tasks.register<StageAssets>("stageAssets") { source.set(rootProject.layout.projectDirectory.dir("assets")) }
val stageIcon = tasks.register<StageIcon>("stageIcon") {
    icon.set(rootProject.layout.projectDirectory.file("web/src/main/webapp/icon-512.png"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.jniLibs?.addGeneratedSourceDirectory(unpackNatives, UnpackNatives::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(stageAssets, StageAssets::outputDir)
        variant.sources.res?.addGeneratedSourceDirectory(stageIcon, StageIcon::outputDir)
    }
}

// A release APK is signed with the release key or not built at all (never with the debug key); only -PfdroidBuild makes
// an unsigned one.
fun checkReleaseSigning() {
    if (missingSigning.isNotEmpty()) {
        throw GradleException("A release build needs the release key; these environment variables are missing or empty: " +
            missingSigning.joinToString(", ") + ". See docs/DEVELOPMENT.md, \"Releasing the Android app\" (D178).")
    }
    val keystore = signingValues.getValue("ANDROID_KEYSTORE_FILE")!!
    if (!File(keystore).isAbsolute) throw GradleException("ANDROID_KEYSTORE_FILE must be an absolute path: $keystore")
    if (!File(keystore).isFile) throw GradleException("ANDROID_KEYSTORE_FILE is not a file: $keystore")
}
val requireReleaseSigning = tasks.register("requireReleaseSigning") { doFirst { checkReleaseSigning() } }
// Also checked as soon as the task graph is known, so a missing key fails before the gates run, not after them.
gradle.taskGraph.whenReady {
    if (allTasks.any { it.path == ":android:requireReleaseSigning" }) checkReleaseSigning()
}

// A release APK ships only what passes the gates that guard the other release builds.
tasks.matching { it.name == "preReleaseBuild" && !fdroidBuild }.configureEach {
    dependsOn(requireReleaseSigning)
    dependsOn(":validateSpriteArt", ":validateAllocations", ":validateTextStyle", ":validateContrast", ":validateParallax",
        ":validateWindSpots", ":validateNamedParameters", ":lwjgl3:validateLocalization")
}
