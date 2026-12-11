plugins {
    id("org.fcitx.fcitx5.android.lib-convention")
    id("org.fcitx.fcitx5.android.native-lib-convention")
}

android {
    namespace = "vn.giang.key.lib.unikey"

    defaultConfig {
        @Suppress("UnstableApiUsage")
        externalNativeBuild {
            cmake {
                targets(
                    // dummy "cmake" target
                    "cmake",
                    // fcitx5-unikey addon (built into the main Giang Key APK)
                    "unikey",
                )
            }
        }
    }

    prefab {
        create("cmake") {
            headerOnly = true
            headers = "src/main/cpp/cmake"
        }
        create("unikey") {
            libraryName = "libunikey"
            // no headers
        }
    }
}

dependencies {
    implementation(project(":lib:fcitx5"))
}
