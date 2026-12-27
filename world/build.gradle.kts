import app.linkpoint.buildlogic.BenchmarkReportDirArgProvider
import app.linkpoint.buildlogic.isImportBuild
import java.time.Duration

plugins {
    id("linkpoint.android-library")
    id("linkpoint.kotlin-compile-limiter")
    alias(libs.plugins.android.library)
    // AGP 9 has built-in Kotlin support; do NOT apply org.jetbrains.kotlin.android.
    // Intentionally omits alias(libs.plugins.kotlin.compose) and
    // alias(libs.plugins.kotlin.serialization) so 3D rendering code compiles without
    // Compose or serialization IR overhead.
}

val isImportBuild = isImportBuild(project)
val rootProjectDir = isolated.rootProject.projectDirectory
val hasCoreTestFixtures =
    !isImportBuild && rootProjectDir.dir("core/src/testFixtures").asFile.isDirectory
val hasWorldTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/test").asFile.isDirectory
val hasWorldBenchmarkTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/benchmarkTest/kotlin").asFile.isDirectory
val hasWorldTestFixtures =
    !isImportBuild && layout.projectDirectory.dir("src/testFixtures").asFile.isDirectory
val hasAnyWorldUnitTestSources = hasWorldTestSources || hasWorldBenchmarkTestSources

android {
    namespace = "app.linkpoint.viewer.world"

    testFixtures {
        enable = hasWorldTestFixtures
    }


}

dependencies {
    implementation(project(":core"))
    implementation(project(":viewer-contracts"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.tracing)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.filament.android)
    implementation(libs.arcore)
    if (hasWorldTestFixtures) {
        testFixturesImplementation(project(":core"))
        testFixturesImplementation(project(":viewer-contracts"))
        testFixturesImplementation(libs.kotlinx.coroutines.android)
    }
}

