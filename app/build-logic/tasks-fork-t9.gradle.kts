// Isolated fork build customizations (applied at bottom of app/build.gradle.kts to minimize conflicts).
// Pass -PforkArm64Only=true in fork CI builds to compile only arm64-v8a (3-4x faster native build).
val forkArm64Only = providers.gradleProperty("forkArm64Only").orNull == "true"
if (forkArm64Only) {
    extensions.configure<com.android.build.api.dsl.ApplicationExtension>("android") {
        defaultConfig {
            ndk {
                abiFilters.clear()
                abiFilters += "arm64-v8a"
            }
        }
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a")
                isUniversalApk = false
            }
        }
    }
}
