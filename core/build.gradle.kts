import app.linkpoint.buildlogic.BenchmarkReportDirArgProvider
import app.linkpoint.buildlogic.configureAdaptiveMaxParallelForks
import app.linkpoint.buildlogic.resolveConfiguredMaxTestForks
import org.gradle.language.base.plugins.LifecycleBasePlugin
import java.time.Duration

plugins {
    id("linkpoint.build-logic")
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

val hasLocalTestSuites =
    rootProject.layout.projectDirectory.dir("app/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("world/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("core/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("mockgrid").asFile.isDirectory
val isImportBuild =
    providers.gradleProperty("linkpoint.importBuild").orNull?.toBoolean() == true ||
        !hasLocalTestSuites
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







tasks.withType<JavaCompile> { options.release.set(17) }

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
}

val coreTestDefaultMaxForksCap = 2
val configuredCoreTestMaxParallelForks =
    resolveConfiguredMaxTestForks(providers, "linkpoint.coreTestMaxParallelForks")
val coreTestMaxHeapSize =
    providers
        .gradleProperty("linkpoint.coreTestMaxHeapSize")
        .orNull
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "1024m"

tasks.withType<Test>().configureEach {
    jvmArgs(
        "-XX:MaxMetaspaceSize=512m",
        "-XX:+UseG1GC",
        "-XX:SoftRefLRUPolicyMSPerMB=50",
    )
}




