import app.linkpoint.buildlogic.GIT_HOOKS_INSTALLED_CONFIGURATION_NAME
import app.linkpoint.buildlogic.InstallGitHooksTask
import app.linkpoint.buildlogic.ResolveVerificationDependenciesTask
import app.linkpoint.buildlogic.isImportBuild
import org.gradle.api.artifacts.component.ModuleComponentIdentifier

plugins {
    id("linkpoint.build-logic")
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.appdistribution) apply false
    id("linkpoint.spotless")
}

val isImportBuild = isImportBuild(project)
val isJvmOnly =
    providers.gradleProperty("linkpoint.jvmOnly").orNull?.toBoolean() == true


if (!isImportBuild && layout.projectDirectory.dir(".githooks").asFile.isDirectory) {
    val installGitHooks =
        tasks.register<InstallGitHooksTask>("installGitHooks") {
            group = "build setup"
            description =
                "Configures git core.hooksPath and the android-strings and gradle-verification-metadata XML merge drivers, " +
                "and ensures gradlew, hook scripts, and the merge drivers are executable."
            repoDir.set(layout.projectDirectory)
            hookFiles.from(
                layout.projectDirectory.dir(".githooks").asFileTree,
                layout.projectDirectory.file("gradlew"),
                layout.projectDirectory.file("tools/ci/merge_strings_xml.py"),
                layout.projectDirectory.file("tools/ci/merge_verification_metadata_xml.py"),
            )
            expectedHooksPath.set(".githooks")
            expectedMergeDriverName.set("Android string XML key-level merge driver")
            expectedMergeDriverCommand.set("python3 tools/ci/merge_strings_xml.py %O %A %B %L")
            expectedVerificationMergeDriverName.set(
                "Gradle verification metadata XML component-level merge driver",
            )
            expectedVerificationMergeDriverCommand.set(
                "python3 tools/ci/merge_verification_metadata_xml.py %O %A %B %L",
            )
            markerFile.set(layout.buildDirectory.file("git-hooks-installed.marker"))
            val gitMarker = layout.projectDirectory.file(".git").asFile
            val ciEnv = providers.environmentVariable("CI")
            val gitHooksDir = layout.projectDirectory.dir(".githooks").asFile
            onlyIf { gitMarker.exists() && gitHooksDir.isDirectory && !ciEnv.isPresent }
            outputs.upToDateWhen { task ->
                (task as InstallGitHooksTask).checkGitHooksConfigured()
            }
        }

    configurations.create(GIT_HOOKS_INSTALLED_CONFIGURATION_NAME) {
        isCanBeConsumed = true
        isCanBeResolved = false
        outgoing.artifact(installGitHooks.flatMap { it.markerFile }) {
            builtBy(installGitHooks)
        }
    }
}
