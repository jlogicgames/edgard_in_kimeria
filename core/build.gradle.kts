val gdxVersion = project.property("gdxVersion") as String

dependencies {
    api("com.badlogicgames.gdx:gdx:$gdxVersion")
    api("com.badlogicgames.gdx-controllers:gdx-controllers-core:2.2.4")

    testImplementation("com.badlogicgames.gdx:gdx-backend-headless:$gdxVersion")
    testImplementation("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.2")
}

sourceSets {
    main {
        resources.srcDirs("../assets")
        // The web loading screen's art (#824) is drawn only by the web build, which ships it from ../assets itself
        // (web/build.gradle.kts); the desktop jar and the Android app do not carry it. The tests keep it below.
        resources.exclude("images/ui/loading-shield.png")
    }
    test {
        resources.srcDirs("../assets")
    }
}

// Test classes are shared out between several JVMs, each with its own statics (the tests stub Gdx.*). Half the cores,
// four at most, to leave the machine usable; ForkDenEscapeTest alone is the floor of the run. -PtestForks=1 is serial.
val testForks = providers.gradleProperty("testForks").map { it.toInt() }
    .getOrElse((Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4))

// Classes that read allocated bytes run in allocationTest instead: one JVM with no other test JVM beside it. The JIT
// removes allocations at a moment that depends on how busy the machine is, so parallel forks move their numbers.
val allocationTestClasses = fileTree("src/test/java") { include("**/*Test.java") }
    .filter { it.readText().contains("AllocationProbe") }
    .map { "**/" + it.nameWithoutExtension + ".class" }

val unpackTestNatives = tasks.register<JavaExec>("unpackTestNatives") {
    description = "Unpacks the libGDX natives once, before the parallel test JVMs start (see UnpackNatives)."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.jlogicsoftware.kimeria.testsupport.UnpackNatives")
}

val allocationTest = tasks.register<Test>("allocationTest") {
    group = "verification"
    description = "Runs the allocation budget tests alone, in one JVM. :core:test runs this after the others."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    include(allocationTestClasses)
}

tasks.test {
    useJUnitPlatform()
    maxParallelForks = testForks
    dependsOn(unpackTestNatives)
    finalizedBy(allocationTest)
    exclude(allocationTestClasses)
    // Tests that read a document or a data file outside the source sets (D75): an edit to that file alone must rerun
    // them. RoomCardsTest (D72) and TrapCatalogTest (D71) read both docs; HealerDialogueTest reads the text-style data.
    inputs.file("../docs/ROOM_CARDS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../docs/TRAPS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../tools/text_style.json").withPathSensitivity(PathSensitivity.RELATIVE)
}
