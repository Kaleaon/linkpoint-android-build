import app.linkpoint.buildlogic.BenchmarkReportDirArgProvider
import app.linkpoint.buildlogic.DEFAULT_JVM_UNIT_TEST_FORK_EVERY
import app.linkpoint.buildlogic.DEFAULT_JVM_UNIT_TEST_MAX_METASPACE_SIZE
import app.linkpoint.buildlogic.DEFAULT_JVM_UNIT_TEST_METHOD_TIMEOUT_SECONDS
import app.linkpoint.buildlogic.LiveLatencyReportDirArgProvider
import app.linkpoint.buildlogic.configureAdaptiveMaxParallelForks
import app.linkpoint.buildlogic.configureTestWorkerIsolation
import app.linkpoint.buildlogic.configureUnitTestMethodTimeoutWatchdog
import app.linkpoint.buildlogic.isImportBuild
import app.linkpoint.buildlogic.resolveConfiguredMaxTestForks
import app.linkpoint.buildlogic.resolveConfiguredTestForkEvery
import app.linkpoint.buildlogic.resolveConfiguredUnitTestMethodTimeoutSeconds
import app.linkpoint.buildlogic.resolveConfiguredUnitTestTimeoutMinutes
import org.gradle.api.artifacts.type.ArtifactTypeDefinition
import org.gradle.jvm.tasks.Jar
import org.gradle.language.base.plugins.LifecycleBasePlugin
import java.time.Duration

plugins {
    id("linkpoint.build-logic")
    id("linkpoint.git-hooks")
    id("linkpoint.spotless")
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

val isImportBuild = isImportBuild(project)
val hasTestFixtures =
    !isImportBuild && layout.projectDirectory.dir("src/testFixtures").asFile.isDirectory
val hasUnitTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/test").asFile.isDirectory
val hasLiveTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/liveTest").asFile.isDirectory
val hasBenchmarkTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/benchmarkTest").asFile.isDirectory
val hasSettingsTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/settingsTest").asFile.isDirectory


java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
        freeCompilerArgs.add("-Xreturn-value-checker=check")
    }
}

val mcpSchema = sourceSets.create("mcpSchema")

sourceSets.named("main") {
    compileClasspath += mcpSchema.output
    runtimeClasspath += mcpSchema.output
}



kotlin.target.compilations.getByName("main").associateWith(
    kotlin.target.compilations.getByName("mcpSchema"),
)


tasks.named<Jar>("jar") {
    from(mcpSchema.output)
}

configurations.named("apiElements") {
    outgoing.variants.matching { it.name == "classes" }.configureEach {
        // Kotlin-only source set: its java classes dir is never created
        // (compileMcpSchemaJava is NO-SOURCE) and AGP fails walking a
        // missing runtime-classpath directory, so publish only the
        // kotlin classes dir.
        mcpSchema.output.classesDirs
            .filter { it.path.replace('\\', '/').contains("/classes/kotlin/") }
            .forEach { classesDir ->
                artifact(classesDir) {
                    type = ArtifactTypeDefinition.JVM_CLASS_DIRECTORY
                    builtBy(mcpSchema.classesTaskName)
                }
            }
    }
}

// Android consumers dex the runtimeElements classes variant, not the jar:
// without this, mcpSchema classes (McpAccessScope et al.) compile but are
// missing from the APK and crash on first class load.
configurations.named("runtimeElements") {
    outgoing.variants.matching { it.name == "classes" }.configureEach {
        // Kotlin-only source set: its java classes dir is never created
        // (compileMcpSchemaJava is NO-SOURCE) and AGP fails walking a
        // missing runtime-classpath directory, so publish only the
        // kotlin classes dir.
        mcpSchema.output.classesDirs
            .filter { it.path.replace('\\', '/').contains("/classes/kotlin/") }
            .forEach { classesDir ->
                artifact(classesDir) {
                    type = ArtifactTypeDefinition.JVM_CLASS_DIRECTORY
                    builtBy(mcpSchema.classesTaskName)
                }
            }
    }
}

val mcpSchemaJar =
    tasks.register<Jar>("mcpSchemaJar") {
        archiveClassifier.set("mcp-schema")
        from(mcpSchema.output)
    }

configurations.create("mcpSchemaRuntimeElements") {
    isCanBeConsumed = true
    isCanBeResolved = false
    extendsFrom(configurations.getByName(mcpSchema.implementationConfigurationName))
    extendsFrom(configurations.getByName(mcpSchema.runtimeOnlyConfigurationName))
    outgoing.artifact(mcpSchemaJar)
}







tasks.withType<JavaCompile>().configureEach { options.release.set(17) }

dependencies {
    "mcpSchemaImplementation"(libs.kotlinx.serialization.json)
    api(project(":wear-contract"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
}

val coreTestDefaultMaxForksCap = 2
val configuredCoreTestMaxParallelForks =
    resolveConfiguredMaxTestForks(providers, "linkpoint.coreTestMaxParallelForks")
val configuredCoreTestForkEvery =
    resolveConfiguredTestForkEvery(
        providers = providers,
        moduleProp = "linkpoint.coreTestForkEvery",
        defaultForkEvery = DEFAULT_JVM_UNIT_TEST_FORK_EVERY,
    )
val coreUnitTestTimeoutMinutes = resolveConfiguredUnitTestTimeoutMinutes(providers, defaultMinutes = 15L)
val coreUnitTestMethodTimeoutSeconds =
    resolveConfiguredUnitTestMethodTimeoutSeconds(
        providers = providers,
        defaultSeconds = DEFAULT_JVM_UNIT_TEST_METHOD_TIMEOUT_SECONDS,
    )
val coreTestMaxHeapSize =
    providers
        .gradleProperty("linkpoint.coreTestMaxHeapSize")
        .orNull
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "1024m"

tasks.withType<Test>().configureEach {
    configureTestWorkerIsolation(
        test = this,
        forkEvery = configuredCoreTestForkEvery,
        maxMetaspaceSize = DEFAULT_JVM_UNIT_TEST_MAX_METASPACE_SIZE,
    )
}




