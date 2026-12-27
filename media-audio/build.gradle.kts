import app.linkpoint.buildlogic.BenchmarkReportDirArgProvider
import app.linkpoint.buildlogic.isImportBuild
import java.time.Duration

plugins {
    id("linkpoint.android-library")
    alias(libs.plugins.android.library)
    // AGP 9 has built-in Kotlin support; do NOT apply org.jetbrains.kotlin.android.
    // Intentionally omits alias(libs.plugins.kotlin.compose) and
    // alias(libs.plugins.kotlin.serialization) so audio, voice, and media subsystems
    // compile without Compose or serialization IR overhead.
}

val isImportBuild = isImportBuild(project)
val rootProjectDir = isolated.rootProject.projectDirectory
val hasCoreTestFixtures =
    !isImportBuild && rootProjectDir.dir("core/src/testFixtures").asFile.isDirectory
val hasMediaAudioTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/test").asFile.isDirectory
val hasMediaAudioBenchmarkTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/benchmarkTest/kotlin").asFile.isDirectory
val hasAnyMediaAudioUnitTestSources = hasMediaAudioTestSources || hasMediaAudioBenchmarkTestSources

android {
    namespace = "app.linkpoint.viewer.mediaaudio"


}

dependencies {
    implementation(project(":core"))
    implementation(project(":viewer-contracts"))
    implementation(project(":viewer-data"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.tracing)
    implementation(libs.androidx.core.telecom)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    // api: public LinkpointAudioProcessingFactory extends org.webrtc.AudioProcessingFactory,
    // so consumers (app androidTest) need the supertype on their compile classpath.
    api(libs.stream.webrtc.android)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.datasource.okhttp)
    implementation(libs.media3.session)
    implementation(libs.media3.cast)
    implementation(libs.androidx.mediarouter)
}

