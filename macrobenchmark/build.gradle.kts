import java.io.File

plugins {
    alias(libs.plugins.android.test)
    // AGP 9 has built-in Kotlin support: do NOT apply org.jetbrains.kotlin.android.
}

apply(from = rootProject.file("gradle/signing.gradle.kts"))

android {
    namespace = "app.linkpoint.macrobenchmark"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
        targetSdk = 37
    }

    val hasDebugSigning = project.extra["linkpointHasDebugSigning"] as Boolean
    val debugKeystoreFile = project.extra["linkpointDebugKeystoreFile"] as File?
    val debugKeystorePassword = project.extra["linkpointDebugKeystorePassword"] as String?
    val debugKeyAlias = project.extra["linkpointDebugKeyAlias"] as String?
    val debugKeyPassword = project.extra["linkpointDebugKeyPassword"] as String?

    signingConfigs {
        if (hasDebugSigning) {
            getByName("debug") {
                storeFile = debugKeystoreFile
                storePassword = debugKeystorePassword
                keyAlias = debugKeyAlias
                keyPassword = debugKeyPassword
            }
        }
    }

    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

androidComponents {
    beforeVariants(selector().all()) { variantBuilder ->
        variantBuilder.enable = variantBuilder.buildType == "benchmark"
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.junit)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
        freeCompilerArgs.add("-Xreturn-value-checker=check")
    }
}
