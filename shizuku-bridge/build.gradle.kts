plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "top.schlen.terminal.shizuku"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }
}

dependencies {
    testImplementation(libs.junit)
}
