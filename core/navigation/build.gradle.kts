plugins {
    alias(libs.plugins.currency.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.developer.navigation"
}

dependencies {
    api(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.serialization.json)
}
