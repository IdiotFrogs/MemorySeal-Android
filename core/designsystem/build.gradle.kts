plugins {
    id("convention.android.compose")
    id("convention.android.screenshots")
}

android {
    namespace = "com.idiotfrogs.designsystem"
}

dependencies {
    implementation(project(":common:resource"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.kotlinx.datetime)
    implementation(libs.roborazzi.annotations)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.espresso)
}