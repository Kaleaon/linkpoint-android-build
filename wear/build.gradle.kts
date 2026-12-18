import com.sun.management.OperatingSystemMXBean
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import java.lang.management.ManagementFactory
import java.time.Duration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val hasWearUnitTestSources = layout.projectDirectory.dir("src/test").asFile.isDirectory




android {
    namespace = "app.linkpoint.wear"
    compileSdk = 37

    defaultConfig {
        // Must match :app's applicationId so the Wearable Data Layer pairs phone & watch.
        applicationId = "app.linkpoint.viewer"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "2.0.0"
    }

    buildTypes {
        debug {
            isPseudoLocalesEnabled = true
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // Respect repository no-R8 build policy (Dec 15, 2026 directive).
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    packaging {
        resources {
            excludes +=
                setOf(
                    "/META-INF/{AL2.0,LGPL2.1}",
                    "META-INF/LICENSE*",
                    "META-INF/NOTICE*",
                    "META-INF/DEPENDENCIES",
                    "META-INF/*.txt",
                    "DebugProbesKt.bin",
                )
        }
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

    // alongside the Gradle and Kotlin daemons. Default to 1 worker fork on
    // memory-constrained hosts (<= 10 GiB, evaluated at execution time so host
    // CPU/RAM values are not baked into the configuration cache), cap larger
    // hosts at defaultCap (2), and allow explicit override via
    // -Plinkpoint.wearTestMaxParallelForks=<N> or -Plinkpoint.maxTestForks=<N>.
    val wearTestDefaultMaxForksCap = 2
    val configuredWearTestMaxParallelForks = resolveConfiguredMaxTestForks("linkpoint.wearTestMaxParallelForks")
    val wearTestMaxHeapSize =
        providers
            .gradleProperty("linkpoint.wearTestMaxHeapSize")
            .orNull
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "1536m"


    lint {
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = false // build-only mirror: no lint tasks run here
        informational += "LintBaseline"
        informational += "ObsoleteLintCustomCheck"
        error += "LintBaselineFixed"
    }
}

dependencies {
    // Lightweight shared presence contract and PresenceStatus only (no Filament, WebRTC, or native libs).
    implementation(project(":core"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.play.services.wearable)
    implementation(libs.wear.compose.foundation)
    implementation(libs.wear.compose.material)
    implementation(libs.wear.tiles)
    implementation(libs.wear.protolayout)
    implementation(libs.wear.protolayout.material)
    implementation(libs.wear.protolayout.expression)
    implementation(libs.wear.complications.data.source.ktx)

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
        freeCompilerArgs.add("-Xreturn-value-checker=check")
    }
}
