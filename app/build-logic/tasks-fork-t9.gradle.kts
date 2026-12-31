// Isolated fork build customizations (applied at bottom of app/build.gradle.kts to minimize conflicts).
// Uses reflection against the "android" extension so script compilation never depends on AGP plugin classpath.
// Pass -PforkArm64Only=true in fork CI builds to compile only arm64-v8a (3-4x faster native build).
val forkArm64Only = providers.gradleProperty("forkArm64Only").orNull == "true"
if (forkArm64Only) {
    val androidExt = extensions.getByName("android")

    // Clear defaultConfig.ndk.abiFilters because AGP forbids combining it with splits.abi when universalApk=false.
    val defaultConfig = androidExt.javaClass.getMethod("getDefaultConfig").invoke(androidExt)
    val ndk = defaultConfig.javaClass.getMethod("getNdk").invoke(defaultConfig)
    @Suppress("UNCHECKED_CAST")
    val abiFilters = ndk.javaClass.getMethod("getAbiFilters").invoke(ndk) as MutableSet<String>
    abiFilters.clear()

    // Restrict splits.abi to arm64-v8a only and disable universal APK.
    val splits = androidExt.javaClass.getMethod("getSplits").invoke(androidExt)
    val abiSplit = splits.javaClass.getMethod("getAbi").invoke(splits)
    abiSplit.javaClass.getMethod("setEnable", Boolean::class.javaPrimitiveType).invoke(abiSplit, true)
    abiSplit.javaClass.getMethod("reset").invoke(abiSplit)
    abiSplit.javaClass.getMethod("include", Array<String>::class.java).invoke(abiSplit, arrayOf("arm64-v8a"))
    abiSplit.javaClass.getMethod("setUniversalApk", Boolean::class.javaPrimitiveType).invoke(abiSplit, false)
    logger.lifecycle("[fork-t9] Enabled arm64-v8a-only build (abiFilters + splits.abi)")
}
