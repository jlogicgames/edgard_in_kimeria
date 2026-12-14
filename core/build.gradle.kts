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

// --- sweepTest (D285): the statistical sweeps (@Sweep, tag "sweep"), run nightly and by :core:check, not on a pull request.
val sweepTest = tasks.register<Test>("sweepTest") {
    group = "verification"
    description = "Runs the tests tagged sweep (every-start, wrong-answer and escape sweeps). Nightly in CI; :core:check runs it too."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("sweep") }
    maxParallelForks = testForks
    dependsOn(unpackTestNatives)
    exclude(allocationTestClasses)
    // -PsweepShard=K/N (K from 1) runs the K-th of N slices of the classes that hold a @Sweep method, for the nightly matrix.
    // Classes are dealt out by their measured sweep seconds (sweep-shards.txt), longest first to the least loaded slice; a class
    // missing from the table goes to slice (hash of its name mod N). Nested classes go with their outer class.
    providers.gradleProperty("sweepShard").orNull?.let { spec ->
        val (k, n) = spec.split("/").map { it.toInt() }
        val sweepClasses = fileTree("src/test/java") { include("**/*Test.java") }
            .filter { it.readText().contains("@Sweep") }.map { it.nameWithoutExtension }.sorted()
        if (n < 1 || k < 1 || k > n || n > sweepClasses.size) throw GradleException("-PsweepShard=$spec: K/N needs 1 <= K <= N <= ${sweepClasses.size} (the classes with a @Sweep method)")
        val seconds = file("sweep-shards.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }
            .associate { it.split(" ").let { p -> p[0] to p[1].toDouble() } }
        val load = DoubleArray(n)
        val mine = mutableListOf<String>()
        sweepClasses.filter { it in seconds }.sortedByDescending { seconds[it] }.forEach { c ->
            val slice = load.indices.minByOrNull { load[it] }!!
            load[slice] += seconds[c]!!
            if (slice == k - 1) mine += c
        }
        sweepClasses.filter { it !in seconds && Math.floorMod(it.hashCode(), n) == k - 1 }.forEach { mine += it }
        if (mine.isEmpty()) throw GradleException("-PsweepShard=$spec: slice $k holds no class")
        include(mine.flatMap { listOf("**/$it.class", "**/$it\$*.class") })
    }
    inputs.file("../docs/ROOM_CARDS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../docs/TRAPS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../tools/text_style.json").withPathSensitivity(PathSensitivity.RELATIVE)
    // Not in parallel with :core:test: the same test JVMs would fight for the cores, and allocationTest wants a quiet machine.
    mustRunAfter(tasks.test)
}
tasks.named("check") { dependsOn(sweepTest) }
allocationTest { mustRunAfter(sweepTest) }
// --- end sweepTest

tasks.test {
    useJUnitPlatform {
        excludeTags("sweep") // sweep tests run in sweepTest (D285)
    }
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
