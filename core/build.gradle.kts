val gdxVersion = project.property("gdxVersion") as String
val junitVersion = project.property("junitVersion") as String
val junitPlatformVersion = project.property("junitPlatformVersion") as String
val asmVersion = project.property("asmVersion") as String

dependencies {
    api("com.badlogicgames.gdx:gdx:$gdxVersion")
    api("com.badlogicgames.gdx-controllers:gdx-controllers-core:2.2.4")

    testImplementation("com.badlogicgames.gdx:gdx-backend-headless:$gdxVersion")
    testImplementation("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    // testsupport/BrowserFloats rewrites the compiled classes to the browser's float arithmetic (#977).
    testImplementation("org.ow2.asm:asm-commons:$asmVersion")
    testImplementation("org.ow2.asm:asm-analysis:$asmVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:$junitPlatformVersion")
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
    inputs.dir("../docs/rooms").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../docs/TRAPS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../tools/text_style.json").withPathSensitivity(PathSensitivity.RELATIVE)
    // Not in parallel with :core:test: the same test JVMs would fight for the cores, and allocationTest wants a quiet machine.
    mustRunAfter(tasks.test)
}
tasks.named("check") { dependsOn(sweepTest) }
allocationTest { mustRunAfter(sweepTest) }
// --- end sweepTest

// --- levelBaseline (#977, D286): the digest of every Forest level and the room-save fixtures, checked by LevelBaselineTest (part of :core:test).
// ./gradlew :core:levelBaseline checks them alone; add -Pbaseline.update to rewrite src/test/resources/baseline/ and write the full text to build/reports/baseline/.
tasks.register<Test>("levelBaseline") {
    group = "verification"
    description = "Checks the Forest maps against the committed baseline digest of #977; -Pbaseline.update rewrites it."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("*LevelBaselineTest") }
    if (project.hasProperty("baseline.update")) systemProperty("baseline.update", "1")
    outputs.upToDateWhen { false }
}
// --- end levelBaseline

// --- roomTraces (#977, D286): 100 seeded blind and 20 armed runs in each of the 81 Forest rooms against src/test/resources/baseline/<level>/traces.txt (RoomTracesTest).
// ./gradlew :core:roomTraces is the exact check; -Ptraces.report only counts the runs that differ per room (build/reports/room-traces.txt); -Ptraces.update rewrites the record.
tasks.register<Test>("roomTraces") {
    group = "verification"
    description = "Runs every Forest room 120 times (100 blind, 20 armed) and compares with the committed traces; -Ptraces.report, -Ptraces.update."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("*RoomTracesTest.everyRoomMatchesTheRecord") }
    systemProperty("traces.mode", if (project.hasProperty("traces.update")) "update" else if (project.hasProperty("traces.report")) "report" else "exact")
    dependsOn(unpackTestNatives)
    outputs.upToDateWhen { false }
}
// --- end roomTraces

tasks.test {
    useJUnitPlatform {
        excludeTags("sweep") // sweep tests run in sweepTest (D285)
    }
    maxParallelForks = testForks
    dependsOn(unpackTestNatives)
    finalizedBy(allocationTest)
    exclude(allocationTestClasses)
    // Tests that read a document or a data file outside the source sets (D75): an edit to that file alone must rerun
    // them. RoomCardsTest (D72) and TrapCatalogTest (D71) read both docs (the cards are the files of docs/rooms); HealerDialogueTest reads the text-style data.
    inputs.file("../docs/ROOM_CARDS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("../docs/rooms").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../docs/TRAPS.md").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../tools/text_style.json").withPathSensitivity(PathSensitivity.RELATIVE)
    // RoomDifficultyTest (#1013) measures only when one of the first two is set; its tables in build/ are no outputs of this task, so a run that asks for one always runs.
    val asked = listOf("ROOM_DIFFICULTY", "ROOM_FORECAST", "ROOM_DIFFICULTY_ONLY", "ROOM_FORECAST_PLAYED").map { it to providers.environmentVariable(it) }
    asked.forEach { (name, value) -> inputs.property(name, value).optional(true) }
    if (asked.take(2).any { it.second.isPresent }) {
        outputs.upToDateWhen { false }
        outputs.doNotCacheIf("a difficulty measure was asked for") { true }
    }
}

// ---- Test shards (begin) -------------------------------------------------------------------------------------------
// -PtestShard=i/N (1-based) makes the `test` task run only shard i of N: a fixed subset of the test classes, so CI can
// run the shards as parallel jobs. Only `test`: another task (sweepTest) takes its own property, because Gradle ORs include
// patterns and two shard options on one task would run a union. Without the property
// everything runs. Classes are shared out greedily by the measured time in test-times.txt (longest first, to the
// least-loaded shard); a class missing from the table (a new test) goes to shard hash(name) mod N, so none is skipped.
// validateTestShards fails if some class is in no shard or in two. Refresh the table with tools/test_times.py (docs/DEVELOPMENT.md, "Tests in CI: shards").
val testSourceRoot = file("src/test/java")
val testClassFiles = fileTree(testSourceRoot) { include("**/*Test.java") }.files.sortedBy { it.path }
fun testClassName(f: File) = f.relativeTo(testSourceRoot).path.removeSuffix(".java").replace(File.separatorChar, '.')
val shardableClasses = testClassFiles.filterNot { it.readText().contains("AllocationProbe") }.map(::testClassName)

fun readTestTimes(): Map<String, Double> = file("test-times.txt").takeIf { it.exists() }?.readLines().orEmpty()
    .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
    .associate { l -> l.split(Regex("\\s+")).let { it[0] to it[1].toDouble() } }

/** Class name to zero-based shard index, for every class of [classes]. */
fun shardAssignment(classes: List<String>, times: Map<String, Double>, n: Int): Map<String, Int> {
    val loads = DoubleArray(n)
    val result = LinkedHashMap<String, Int>()
    val known = classes.filter { it in times }.sortedWith(compareByDescending<String> { times.getValue(it) }.thenBy { it })
    for (c in known) {
        var best = 0
        for (i in 1 until n) if (loads[i] < loads[best]) best = i
        loads[best] += times.getValue(c)
        result[c] = best
    }
    for (c in classes) if (c !in times) result[c] = Math.floorMod(c.hashCode(), n)
    return result
}

/** The include patterns of a Test task for [classes]: each class file and its nested classes. */
fun shardPatterns(classes: Collection<String>): List<String> = classes.flatMap {
    val path = it.replace('.', '/')
    listOf("$path.class", "$path\$*.class")
}

val testShardSpec = providers.gradleProperty("testShard").orNull
fun parseShard(spec: String): Pair<Int, Int> {
    val m = Regex("(\\d+)/(\\d+)").matchEntire(spec.trim())
        ?: throw GradleException("-PtestShard=$spec: expected i/N, for example 2/6")
    val i = m.groupValues[1].toInt()
    val n = m.groupValues[2].toInt()
    if (n < 1 || i < 1 || i > n) throw GradleException("-PtestShard=$spec: need 1 <= i <= N")
    return i to n
}

if (testShardSpec != null) {
    val (shard, shards) = parseShard(testShardSpec)
    val mine = shardAssignment(shardableClasses, readTestTimes(), shards).filterValues { it == shard - 1 }.keys
    tasks.test {
        include(shardPatterns(mine))
        if (mine.isEmpty()) include("no/such/Shard.class")
        doFirst { logger.lifecycle("Test shard $shard/$shards of $path: ${mine.size} classes") }
    }
}

tasks.register("validateTestShards") {
    group = "verification"
    description = "Fails if a compiled test class is in no shard or in two, for N from 1 to 8, as Gradle's include patterns see it."
    dependsOn("compileTestJava")
    val classes = shardableClasses
    val times = readTestTimes()
    val sweepRows = file("sweep-shards.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringBefore(' ') }
    val sweepNames = testClassFiles.filter { "@Sweep" in it.readText() }.map { it.nameWithoutExtension }.toSet()
    val classesDirs = sourceSets.test.get().output.classesDirs.files
    val allocationNames = allocationTestClasses.map { it.removePrefix("**/").removeSuffix(".class") }.toSet()
    val misnamed = fileTree(testSourceRoot) { include("**/*.java"); exclude("**/*Test.java") }.files
        .filter { f -> f.readText().let { "@Test" in it || "@ParameterizedTest" in it || "@RepeatedTest" in it || "@TestFactory" in it } }
        .map { it.name }
    doLast {
        if (misnamed.isNotEmpty()) throw GradleException("Test methods in files that do not end in Test.java " +
            "(no shard would pick them up reliably): $misnamed")
        for (dir in classesDirs) {
            // Every compiled test class file (nested ones too) that allocationTest does not take; this is what Gradle's scan finds.
            val compiled = fileTree(dir) { include("**/*Test.class", "**/*Test\$*.class") }.files
                .filterNot { it.name.substringBefore('$').removeSuffix(".class") in allocationNames }.toSet()
            val compiledTop = compiled.map { it.relativeTo(dir).path.substringBefore('$').removeSuffix(".class").replace(File.separatorChar, '.') }.toSet()
            if (compiledTop != classes.toSet()) throw GradleException("Compiled test classes differ from the sources: " +
                "only compiled ${compiledTop - classes.toSet()}, only in sources ${classes.toSet() - compiledTop}")
            for (n in 1..8) {
                val a = shardAssignment(classes, times, n)
                val perShard = (0 until n).map { i ->
                    fileTree(dir) { include(shardPatterns(a.filterValues { it == i }.keys)) }.files.toSet()
                }
                val counts = compiled.associateWith { f -> perShard.count { f in it } }
                val lost = counts.filterValues { it == 0 }.keys.map { it.name }
                val doubled = counts.filterValues { it > 1 }.keys.map { it.name }
                val stray = perShard.flatten().toSet() - compiled
                if (lost.isNotEmpty() || doubled.isNotEmpty() || stray.isNotEmpty())
                    throw GradleException("Shards of $n: in no shard $lost, in two $doubled, matching a class allocationTest owns ${stray.map { it.name }}")
            }
        }
        val stale = times.keys - classes.toSet()
        if (stale.isNotEmpty()) logger.warn("test-times.txt lists classes that no longer exist (refresh it): $stale")
        val staleSweeps = sweepRows - sweepNames
        if (staleSweeps.isNotEmpty()) logger.warn("sweep-shards.txt lists classes with no @Sweep method (refresh it): $staleSweeps")
        val total = classes.sumOf { times[it] ?: 0.0 }
        val floor = classes.maxOfOrNull { times[it] ?: 0.0 } ?: 0.0
        logger.lifecycle("Test shards: ${classes.size} classes; every compiled class file is in exactly one shard for N of 1..8; " +
            "table covers ${classes.count { it in times }}, ${"%.0f".format(total)} s, longest class ${"%.0f".format(floor)} s.")
    }
}
tasks.named("check") { dependsOn("validateTestShards") }
// ---- Test shards (end) ---------------------------------------------------------------------------------------------
