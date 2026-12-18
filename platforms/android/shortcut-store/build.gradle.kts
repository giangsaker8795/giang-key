plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "app.funput.funput.shortcuts"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.json)
}

// Giang Key moc 6: AGP 9 leaves unit tests off unless enabled; run the full suite in CI.
androidComponents.beforeVariants {
    (it as com.android.build.api.variant.HasUnitTestBuilder).enableUnitTest = true
}
