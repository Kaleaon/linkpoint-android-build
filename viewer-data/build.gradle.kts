import com.sun.management.OperatingSystemMXBean
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import java.lang.management.ManagementFactory
import java.time.Duration

plugins {
    alias(libs.plugins.android.library)
    // AGP 9 has built-in Kotlin support; do NOT apply org.jetbrains.kotlin.android.
    // Intentionally omits alias(libs.plugins.kotlin.compose) so persistence and cache code
    // compiles without Compose IR overhead.
    alias(libs.plugins.kotlin.serialization)
}

val hasLocalTestSuites =
    rootProject.layout.projectDirectory.dir("app/src/test").asFile.isDirectory ||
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

    fun resolveConfiguredMaxTestForks(moduleProp: String): Int? {
        val raw =
            providers.gradleProperty(moduleProp).orNull
                ?: providers.gradleProperty("linkpoint.maxTestForks").orNull
                ?: return null
        val trimmed = raw.trim()
        val parsed =
            trimmed.toIntOrNull()
                ?: throw org.gradle.api.GradleException(
                    "Invalid integer value '$raw' for $moduleProp / linkpoint.maxTestForks.",
                )
        if (parsed < 1) {
            throw org.gradle.api.GradleException(
                "$moduleProp / linkpoint.maxTestForks must be >= 1, got $parsed.",
            )
        }
        return parsed
    }

    fun resolveConfiguredUnitTestTimeoutMinutes(defaultMinutes: Long = 10L): Long {
        val raw =
            providers.gradleProperty("linkpoint.unitTestTimeoutMinutes").orNull
                ?: return defaultMinutes
        val trimmed = raw.trim()
        val parsed =
            trimmed.toLongOrNull()
                ?: throw org.gradle.api.GradleException(
                    "Invalid integer value '$raw' for linkpoint.unitTestTimeoutMinutes.",
                )
        if (parsed < 1L) {
            throw org.gradle.api.GradleException(
                "linkpoint.unitTestTimeoutMinutes must be >= 1, got $parsed.",
            )
        }
        return parsed
    }

    val viewerDataTestDefaultMaxForksCap = 2
    val configuredViewerDataTestMaxParallelForks =
        resolveConfiguredMaxTestForks("linkpoint.viewerDataTestMaxParallelForks")
    val viewerDataUnitTestTimeoutMinutes = resolveConfiguredUnitTestTimeoutMinutes()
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

abstract class ViewerDataLintAnalysisLimiter : BuildService<BuildServiceParameters.None>

val viewerDataLintAnalysisLimiter =
    gradle.sharedServices.registrations.findByName("appLintAnalysisLimiter")?.service
        ?: gradle.sharedServices.registerIfAbsent(
            "appLintAnalysisLimiter",
            ViewerDataLintAnalysisLimiter::class.java,
        ) {
            maxParallelUsages.set(1)
        }

tasks.matching { it.name.startsWith("lintAnalyze") || it.name.startsWith("lintReport") }.configureEach {
    usesService(viewerDataLintAnalysisLimiter)
}

abstract class ViewerDataKotlinCompileLimiter : BuildService<BuildServiceParameters.None>

val viewerDataKotlinCompileLimiter =
    gradle.sharedServices.registrations.findByName("appKotlinCompileLimiter")?.service
        ?: gradle.sharedServices.registerIfAbsent(
            "appKotlinCompileLimiter",
            ViewerDataKotlinCompileLimiter::class.java,
        ) {
            maxParallelUsages.set(1)
        }

tasks.matching { it.name.startsWith("compile") && it.name.endsWith("Kotlin") }.configureEach {
    usesService(viewerDataKotlinCompileLimiter)
}

dependencies {
    api(project(":core"))
    api(project(":world"))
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
