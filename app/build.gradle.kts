import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.time.Duration.Companion.milliseconds

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kspPlugin)
    alias(libs.plugins.zygoteloader)
}

val moduleVersion = "1.7.2"
val gitCommit = runCatching {
    val process = ProcessBuilder("git", "rev-parse", "--short=8", "HEAD")
        .directory(rootProject.projectDir)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
    process.waitFor()
    if (process.exitValue() == 0) output else ""
}.getOrDefault("")

android {
    namespace = "com.wmods.wppenhacer"
    //noinspection GradleDependency
    compileSdk = 37
    ndkVersion = "28.2.13676358"

    flavorDimensions += "version"

    productFlavors {
        create("whatsapp") {
            dimension = "version"
            applicationIdSuffix = ""
            isDefault = true
        }
        create("business") {
            dimension = "version"
            applicationIdSuffix = ".w4b"
            resValue("string", "app_name", "Wa Enhancer Business")
        }
    }

    defaultConfig {
        applicationId = "com.wmods.wppenhacer"
        minSdk = 28
        //noinspection OldTargetApi
        targetSdk = 34
        versionCode = 172
        versionName = moduleVersion
        buildConfigField("String", "GIT_COMMIT", "\"$gitCommit\"")
        multiDexEnabled = true

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        signingConfigs.create("config") {
            val androidStoreFile = project.findProperty("androidStoreFile") as String?
            if (!androidStoreFile.isNullOrBlank()) {
                val missing = listOf(
                    "androidStorePassword",
                    "androidKeyAlias",
                    "androidKeyPassword"
                ).filter { (project.findProperty(it) as String?).isNullOrBlank() }
                if (missing.isNotEmpty()) {
                    throw GradleException(
                        "Incomplete release signing configuration: missing ${missing.joinToString(", ")}"
                    )
                }
                storeFile = rootProject.file(androidStoreFile)
                storePassword = project.property("androidStorePassword") as String
                keyAlias = project.property("androidKeyAlias") as String
                keyPassword = project.property("androidKeyPassword") as String
            }
        }

        ndk {
            abiFilters.add("armeabi-v7a")
            abiFilters.add("arm64-v8a")
            abiFilters.add("x86_64")
        }

        buildConfigField("Boolean", "RESET_ON_INSTALL", "true")

    }

    packaging {
        resources {
            excludes += "META-INF/*.kotlin_module"
            excludes += "META-INF/AL2.0"
            excludes += "META-INF/LGPL2.1"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            excludes += "okhttp3/**"
            excludes += "kotlin/**"
            excludes += "org/**"
            excludes += "**.properties"
            excludes += "**.bin"
        }

        jniLibs {
            useLegacyPackaging = false
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {

        debug {
            isMinifyEnabled = false
            //noinspection NotShrinkingResources
            isShrinkResources = false
            signingConfig =
                if (signingConfigs["config"].storeFile != null) signingConfigs["config"] else signingConfigs["debug"]
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        release {
            // R8 shrinks unused library code and strips debug logging. App classes and
            // reflection/hook runtimes are kept explicitly in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            // Never fall back to the debug key for release builds. Missing signing
            // configuration fails the build in the task-graph check below.
            signingConfig = signingConfigs["config"]
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
        aidl = true
        resValues = true
    }


    lint {
        disable += "SelectedPhotoAccess"
        baseline = file("lint-baseline.xml")
    }

    androidResources.additionalParameters += listOf("--allow-reserved-package-id", "--package-id", "0x64")
    // Ship only the languages the app is translated to; libraries bring ~90 others
    androidResources.localeFilters += listOf(
        "en", "ar", "de", "es", "fr", "id", "in", "it", "iw", "pt", "ru", "tr", "zh"
    )

}

/**
 * Zygisk module packaging.
 *
 * ZygoteLoader loads the module dex (all classes*.dex from the APK) into the
 * target process through Zygisk and calls [ZygiskEntry] after specialization.
 * The generated ZIP already contains module.prop, zygisk/<abi>.so, the
 * classes*.dex files, native libs and customize scripts.
 *
 * This task repackages that ZIP and adds the installable APKs under apk/.
 */
val zygiskModuleZip = layout.buildDirectory.file("outputs/zygisk/WaEnhancer-$moduleVersion-zygisk.zip")
val zygiskWhatsAppZip = layout.buildDirectory.file("outputs/zygisk/WaEnhancer-WhatsApp-$moduleVersion-zygisk.zip")
val zygiskBusinessZip = layout.buildDirectory.file("outputs/zygisk/WaEnhancer-Business-$moduleVersion-zygisk.zip")
val zygoteLoaderZip = layout.buildDirectory.file(
    "outputs/magisk/whatsapp/release/WaEnhancer-$moduleVersion-zygisk.zip"
)
val zygoteLoaderBusinessZip = layout.buildDirectory.file(
    "outputs/magisk/business/release/WaEnhancer-$moduleVersion-zygisk.zip"
)
val whatsappApk = layout.buildDirectory.file(
    "outputs/apk/whatsapp/release/WaEnhancer-$moduleVersion.apk"
)
val businessApk = layout.buildDirectory.file(
    "outputs/apk/business/release/WaEnhancer-Business-$moduleVersion.apk"
)

data class ZygiskModuleVariant(
    val output: org.gradle.api.provider.Provider<org.gradle.api.file.RegularFile>,
    val source: org.gradle.api.provider.Provider<org.gradle.api.file.RegularFile>,
    val targetPackages: Set<String>,
    val apkEntry: String,
    val apk: org.gradle.api.provider.Provider<org.gradle.api.file.RegularFile>,
)

val zygiskVariants = listOf(
    // Default ZIP hooks both WhatsApp and WhatsApp Business using the regular module flavor.
    ZygiskModuleVariant(
        zygiskModuleZip, zygoteLoaderZip,
        setOf("com.whatsapp", "com.whatsapp.w4b"),
        "apk/WaEnhancer-$moduleVersion.apk", whatsappApk
    ),
    ZygiskModuleVariant(
        zygiskWhatsAppZip, zygoteLoaderZip,
        setOf("com.whatsapp"),
        "apk/WaEnhancer-$moduleVersion.apk", whatsappApk
    ),
    ZygiskModuleVariant(
        zygiskBusinessZip, zygoteLoaderBusinessZip,
        setOf("com.whatsapp.w4b"),
        "apk/WaEnhancer-Business-$moduleVersion.apk", businessApk
    )
)

tasks.register("packageZygiskModule") {
    group = "build"
    description = "Packages the flashable Zygisk module ZIPs with matching APKs"
    dependsOn(
        "zipMagiskWhatsappRelease", "zipMagiskBusinessRelease",
        "assembleWhatsappRelease", "assembleBusinessRelease"
    )
    inputs.file(zygoteLoaderZip)
    inputs.file(zygoteLoaderBusinessZip)
    inputs.file(whatsappApk)
    inputs.file(businessApk)
    outputs.files(zygiskVariants.map { it.output })
    doLast {
        for (variant in zygiskVariants) {
            val pluginZip = variant.source.get().asFile
            if (!pluginZip.isFile) {
                throw GradleException("ZygoteLoader output ZIP not found: $pluginZip")
            }
            val apkFile = variant.apk.get().asFile
            if (!apkFile.isFile) {
                throw GradleException("APK for module ZIP is missing: ${apkFile} (${variant.apkEntry})")
            }
            val out = variant.output.get().asFile
            out.parentFile.mkdirs()
            out.delete()

            val allowedPackages = variant.targetPackages + "android"
            val verifyScriptEntry = "customize.d/00-verify-resources.sh"
            val excludedPackageVerifyLines = (setOf("com.whatsapp", "com.whatsapp.w4b") - allowedPackages)
                .map { "do_verify packages/$it " }
            ZipFile(pluginZip).use { zin ->
                ZipOutputStream(FileOutputStream(out)).use { zout ->
                    for (entry in zin.entries()) {
                        if (entry.isDirectory) continue
                        val name = entry.name
                        if (name.startsWith("apk/")) continue
                        if (name.startsWith("packages/") && name.removePrefix("packages/") !in allowedPackages) continue
                        zout.putNextEntry(ZipEntry(name))
                        if (name == verifyScriptEntry) {
                            val text = zin.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
                            val filtered = text.lineSequence()
                                .filterNot { line -> excludedPackageVerifyLines.any { line.startsWith(it) } }
                                .joinToString("\n")
                            zout.write(filtered.toByteArray(Charsets.UTF_8))
                        } else {
                            zin.getInputStream(entry).use { it.copyTo(zout) }
                        }
                        zout.closeEntry()
                    }
                    zout.putNextEntry(ZipEntry(variant.apkEntry))
                    apkFile.inputStream().use { it.copyTo(zout) }
                    zout.closeEntry()
                }
            }
            logger.lifecycle("Zygisk module: ${out.name} (${out.length()} bytes)")
        }
    }
}

// Allow `./gradlew zygisk` and make assembleRelease produce the module ZIP too.
tasks.register("zygisk") {
    group = "build"
    description = "Builds the WaEnhancer Zygisk module ZIP"
    dependsOn("packageZygiskModule")
}

afterEvaluate {
    tasks.matching { it.name == "assembleRelease" }.configureEach { dependsOn("packageZygiskModule") }
}

gradle.taskGraph.whenReady {
    val releaseTask = allTasks.firstOrNull { task ->
        task.project == project && (
            task.name.endsWith("Release") ||
                task.name == "packageZygiskModule" ||
                task.name == "zygisk"
            )
    } ?: return@whenReady
    val storeFile = android.signingConfigs.findByName("config")?.storeFile
    if (storeFile == null || !storeFile.isFile) {
        throw GradleException(
            "Release signing is not configured (required for ${releaseTask.path}). " +
                "Set androidStoreFile, androidStorePassword, androidKeyAlias and " +
                "androidKeyPassword in gradle.properties or as ORG_GRADLE_PROJECT_* " +
                "environment variables."
        )
    }
}

androidComponents {
    onVariants { variant ->
        val appName = when (variant.flavorName) {
            "business" -> "WaEnhancer-Business"
            else -> "WaEnhancer"
        }
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.map { v -> "$appName-${v.substringBefore(' ')}.apk" })
        }
    }
}

zygisk {
    packages("com.whatsapp", "com.whatsapp.w4b", "android")
    id = "com.wmods.wppenhacer"
    name = "WaEnhancer"
    author = "wmods"
    description = "WaEnhancer is a Zygisk module that enhances your WhatsApp experience. Supports Magisk Zygisk, ZygiskNext, ReZygisk, KernelSU Zygisk, FinaSU FolkZygisk, and all Zygisk-compatible managers."
    entrypoint = "com.wmods.wppenhacer.zygisk.ZygiskEntry"
    archiveName = "WaEnhancer-$moduleVersion-zygisk"
    dir = "adb/modules/com.wmods.wppenhacer"
    attachNativeLibs = true
    includeModuleApk = false
    moduleFiles("customize.d", "src/magisk/customize.d")
    moduleFiles(
        "",
        "src/magisk/post-fs-data.sh",
        "src/magisk/service.sh",
        "src/magisk/action.sh",
        "src/magisk/report.sh"
    )
    setGenerateChecksums(true)
    hotInstall = false
    property("version", moduleVersion)
    property("versionCode", "172")
    property("url", "https://github.com/BhargavPalan/WaEnhancerZygisk")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(libs.colorpicker)
    implementation(libs.dexkit)
    implementation(libs.flatbuffers)
    // Zygisk ART hooking (pure Java, no Xposed/LSPosed).
    // AndroidVMTools + PanamaPort are built from the dev snapshot with matching DexFile 1.7.1
    // APIs (A17 QPR2 / updated ART field layout + reflection fixes).
    implementation(files("libs/panama/AndroidVMTools-dev.aar"))
    implementation(files("libs/panama/Core-dev.aar"))
    implementation(files("libs/panama/Unsafe-dev.aar"))
    implementation(files("libs/panama/LLVM-dev.aar"))
    implementation(files("libs/panama/VarHandles-dev.aar"))
    implementation("io.github.vova7878:DexFile:v1.7.1")
    implementation("io.github.vova7878:R8Annotations:v1.0.1")
    implementation("io.github.vova7878:SunCleanerStub:v1.0.1")
    implementation("io.github.vova7878:SunUnsafeWrapper:v1.0.2")
    implementation(libs.kavaref.core)
    implementation(libs.kavaref.android)
    implementation(libs.hiddenapibypass)
    ksp(libs.androidx.room.compiler)

    implementation(libs.core)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.room.runtime)
    implementation(libs.rikkax.appcompat)
    implementation(libs.rikkax.core)
    implementation(libs.material)
    implementation(libs.rikkax.material)
    implementation(libs.rikkax.material.preference)
    implementation(libs.rikkax.widget.borderview)
    implementation(libs.jstyleparser)
    implementation(libs.okhttp)
    implementation(libs.filepicker)
    implementation(libs.betterypermissionhelper)
    implementation(libs.bcpkix.jdk18on)
    implementation(libs.arscblamer)
    implementation(libs.markwon.core)
}


configurations.all {
    exclude("androidx.appcompat", "appcompat")
    exclude("org.jetbrains.kotlin", "kotlin-stdlib-jdk7")
    exclude("org.jetbrains.kotlin", "kotlin-stdlib-jdk8")
}

tasks.configureEach {
    if (name.endsWith("ReleaseArtProfile")) {
        enabled = false
    }
}

interface InjectedExecOps {
    @get:Inject val execOps: ExecOperations
}


afterEvaluate {
    listOf("installWhatsappDebug", "installBusinessDebug").forEach { taskName ->
        tasks.findByName(taskName)?.doLast {
            runCatching {
                val injected = project.objects.newInstance<InjectedExecOps>()
                runBlocking {
                    delay(1000.milliseconds)
                    injected.execOps.exec {
                        commandLine(
                            "adb",
                            "shell",
                            "am",
                            "force-stop",
                            project.properties["debug_package_name"]?.toString()
                        )
                    }
                    delay(3000.milliseconds)
                    injected.execOps.exec {
                        commandLine(
                            "adb",
                            "shell",
                            "am",
                            "start",
                            "-n",
                            "$(cmd package resolve-activity --brief ${project.properties["debug_package_name"]} | tail -n 1)"
                        )
                    }
                }
            }
        }
    }
}
