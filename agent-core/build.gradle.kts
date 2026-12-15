plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("top.schlen.terminal:runtime-api")
    testImplementation(libs.junit)
}
