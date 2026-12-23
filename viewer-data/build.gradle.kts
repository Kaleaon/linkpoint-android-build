import app.linkpoint.buildlogic.configureAdaptiveMaxParallelForks
import app.linkpoint.buildlogic.resolveConfiguredMaxTestForks
import app.linkpoint.buildlogic.resolveConfiguredUnitTestTimeoutMinutes
import java.time.Duration

plugins {
    id("linkpoint.build-logic")
    id("linkpoint.lint-limiter")
    alias(libs.plugins.android.library)
    // AGP 9 has built-in Kotlin support; do NOT apply org.jetbrains.kotlin.android.
    // Intentionally omits alias(libs.plugins.kotlin.compose) so persistence and cache code
    // compiles without Compose IR overhead.
    alias(libs.plugins.kotlin.serialization)
}

val hasLocalTestSuites =
    rootProject.layout.projectDirectory.dir("app/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("viewer-contracts/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("world/src/test").asFile.isDirectory ||
        layout.projectDirectory.dir("src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("media-audio/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("core/src/test").asFile.isDirectory ||
        rootProject.layout.projectDirectory.dir("mockgrid").asFile.isDirectory
val isImportBuild =
    providers.gradleProperty("linkpoint.importBuild").orNull?.toBoolean() == true ||
        !hasLocalTestSuites
val hasCoreTestFixtures =
    !isImportBuild && rootProject.layout.projectDirectory.dir("core/src/testFixtures").asFile.isDirectory
val hasViewerDataTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/test").asFile.isDirectory



android {
    namespace = "app.linkpoint.viewer.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = false
        buildConfig = false
    }

    val viewerDataTestDefaultMaxForksCap = 2
    val configuredViewerDataTestMaxParallelForks =
        resolveConfiguredMaxTestForks(
            providers = providers,
            moduleProp = "linkpoint.viewerDataTestMaxParallelForks",
            globalProp = "linkpoint.maxTestForks",
        )
    val viewerDataUnitTestTimeoutMinutes = resolveConfiguredUnitTestTimeoutMinutes(providers, defaultMinutes = 10L)
    val viewerDataTestMaxHeapSize =
        providers
            .gradleProperty("linkpoint.viewerDataTestMaxHeapSize")
            .orNull
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: providers
                .gradleProperty("linkpoint.appTestMaxHeapSize")
                .orNull
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            ?: "1536m"


    lint {
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = false // build-only mirror: no lint tasks run here
        ignoreTestSources = true
        informational += "LintBaseline"
        informational += "ObsoleteLintCustomCheck"
        error += "LintBaselineFixed"
    }
}

if (isImportBuild) {
    tasks.matching { it.name.startsWith("lint") }.configureEach {
        enabled = false
    }
}

dependencies {
    api(project(":core"))
    api(project(":viewer-contracts"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.tracing)
    implementation(libs.androidx.webkit)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.coil)
    implementation(libs.coil.network.okhttp)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.datasource.okhttp)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
        freeCompilerArgs.add("-Xreturn-value-checker=check")
    }
}
