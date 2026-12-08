import com.android.build.api.dsl.CommonExtension
import com.android.build.api.variant.AndroidComponentsExtension
import com.idiotfrogs.memoryseal.libs
import io.github.takahirom.roborazzi.RoborazziExtension

plugins {
    id("io.github.takahirom.roborazzi")
}

val android = extensions.getByType(CommonExtension::class.java)
val androidComponents = extensions.getByType(AndroidComponentsExtension::class.java)
android.testOptions.unitTests.isIncludeAndroidResources = true

extensions.configure<RoborazziExtension> {
    outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
    generateComposePreviewRobolectricTests {
        enable.set(true)
        includePrivatePreviews.set(true)

        androidComponents.finalizeDsl { _ ->
            packages.set(listOf(requireNotNull(android.namespace)))
        }
    }
}

dependencies {
    add("testImplementation", libs.findLibrary("robolectric").get())
    add("testImplementation", libs.findLibrary("composable-preview-scanner").get())
    add("testImplementation", libs.findLibrary("roborazzi-compose-preview-scanner-support").get())
    add("testImplementation", libs.findLibrary("androidx-compose-ui-test-junit4").get())
}
