// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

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
