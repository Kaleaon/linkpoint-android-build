import app.linkpoint.buildlogic.isImportBuild

plugins {
    id("linkpoint.android-compose-library")
    alias(libs.plugins.android.library)
    // AGP 9 has built-in Kotlin support; do NOT apply org.jetbrains.kotlin.android.
    // linkpoint.android-compose-library applies org.jetbrains.kotlin.plugin.compose.
    // Intentionally omits kotlin.serialization so Compose UI components compile without
    // serialization IR overhead.
}

val isImportBuild = isImportBuild(project)
val rootProjectDir = isolated.rootProject.projectDirectory
val hasCoreTestFixtures =
    !isImportBuild && rootProjectDir.dir("core/src/testFixtures").asFile.isDirectory
val hasViewerUiStateTestFixtures =
    !isImportBuild && rootProjectDir.dir("viewer-ui-state/src/testFixtures").asFile.isDirectory
val hasViewerUiComponentsTestSources =
    !isImportBuild && layout.projectDirectory.dir("src/test").asFile.isDirectory

android {
    namespace = "app.linkpoint.viewer.uicomponents"
}

dependencies {
    api(project(":viewer-contracts"))
    api(project(":viewer-theme"))
    api(project(":viewer-ui-state"))
    implementation(project(":core"))
    implementation(project(":viewer-data"))
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.window)
    implementation(libs.kotlinx.coroutines.android)
}
