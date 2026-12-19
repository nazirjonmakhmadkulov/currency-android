plugins {
    alias(libs.plugins.currency.android.library)
    alias(libs.plugins.currency.android.library.compose)
}

android {
    namespace = "com.developer.designsystem"
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    api(projects.core.common)
    api(projects.core.domain)

    implementation(libs.androidx.fragment.ktx)
    implementation(libs.material)
    implementation(libs.viewbinding.noreflection)
    implementation(libs.kotlinx.coroutines.android)
}
