import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) {
        versionPropsFile.inputStream().use { load(it) }
    }
}

val isApkBuildRequested = gradle.startParameter.taskNames.any { task ->
    val lower = task.lowercase()
    lower.contains("assemble") || lower.contains("package") || lower.contains("bundle")
}

val major = versionProps.getProperty("VERSION_MAJOR", "27").toInt()
val minor = versionProps.getProperty("VERSION_MINOR", "0").toInt()
var patch = versionProps.getProperty("VERSION_PATCH", "1").toInt()
var code = versionProps.getProperty("VERSION_CODE", "1").toInt()

if (isApkBuildRequested) {
    patch += 1
    code += 1
    versionProps.setProperty("VERSION_MAJOR", major.toString())
    versionProps.setProperty("VERSION_MINOR", minor.toString())
    versionProps.setProperty("VERSION_PATCH", patch.toString())
    versionProps.setProperty("VERSION_CODE", code.toString())
    versionPropsFile.outputStream().use {
        versionProps.store(it, "Auto-updated on APK build")
    }
}

val computedVersionName = "$major.$minor.$patch"
val computedVersionCode = code

android {
    namespace = "com.tvos27.launcher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tvos27.launcher"
        minSdk = 26
        targetSdk = 34
        versionCode = computedVersionCode
        versionName = computedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

tasks.configureEach {
    if (name == "assembleDebug" || name == "assembleRelease") {
        val variantName = if (name == "assembleDebug") "debug" else "release"
        val apkDir = layout.buildDirectory.dir("outputs/apk/$variantName")
        val rootDirFile = rootProject.projectDir
        val outFileName = "tvOS27Home-v$computedVersionName-$variantName.apk"
        val verName = computedVersionName
        val verCode = computedVersionCode
        doLast {
            val sourceApk = apkDir.get().asFile
                .listFiles()
                ?.firstOrNull { it.extension == "apk" }
                ?: error("No APK found in ${apkDir.get().asFile}")
            rootDirFile.listFiles()
                ?.filter { it.isFile && it.name.startsWith("tvOS27Home-") && it.name.endsWith("-$variantName.apk") }
                ?.forEach { it.delete() }
            val destApk = File(rootDirFile, outFileName)
            sourceApk.copyTo(destApk, overwrite = true)
            println("Exported APK to outermost folder: ${destApk.absolutePath} (v$verName, code=$verCode)")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui:1.7.6")
    implementation("androidx.compose.ui:ui-graphics:1.7.6")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.6")
    implementation("androidx.compose.foundation:foundation:1.7.6")
    implementation("androidx.compose.animation:animation:1.7.6")
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.6")

    implementation("androidx.tv:tv-material:1.0.0")
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    debugImplementation("androidx.compose.ui:ui-tooling:1.7.6")
}
