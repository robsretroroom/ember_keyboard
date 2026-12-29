plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The Firelight kit, shared with Hearth, Cauldron, Wildfire and Skewer: the submodule firelight_kit, at a fixed version
extra["firelightPackage"] = "app.hearth.ember.firelight"
apply(from = rootProject.file("firelight_kit/firelight.gradle"))

// The name of this update, shared with Hearth and Cauldron. The settings show it, and the build puts it in the release title.
val updateName = "Firelight"

// The Firelight alpha: built with -Pfirelight=true (the workflow does that on the firelight-kit branch only). It is its own
// app, "Ember Firelight alpha" 0.2.9.9 with the package app.hearth.ember.firelight, so it installs beside the normal one, talks to the
// other Firelight alphas, and never updates itself from the normal releases.
val firelight = providers.gradleProperty("firelight").orNull == "true"

android {
    namespace = "app.hearth.ember"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.hearth.ember"
        // a keyboard is useful on older handhelds too, so Ember goes further back than Hearth
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("VERSION_CODE") ?: "21").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.3.0-rc13"
        if (firelight) {
            applicationIdSuffix = ".firelight"
            versionName = "0.2.9.9"
        }
        buildConfigField("boolean", "FIRELIGHT", "$firelight")
        manifestPlaceholders["appLabel"] = if (firelight) "Ember Firelight alpha" else "@string/app_name"
        buildConfigField("String", "UPDATE_NAME", "\"$updateName\"")
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            buildConfigField("String", "HEARTH_PACKAGE", if (firelight) "\"app.hearth.home.firelight\"" else "\"app.hearth.home\"")
            isMinifyEnabled = false
            // Without the release key (a fork or a pull request) the APK is signed with the debug key, so it still installs.
            signingConfig = if (System.getenv("KEYSTORE_FILE") != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            // Hearth's debug build has its own address; src/debug/AndroidManifest.xml makes it visible
            buildConfigField("String", "HEARTH_PACKAGE", "\"app.hearth.home.debug\"")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("roborazzi.test.record", "true")
            it.maxHeapSize = "2g"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

/** Copies LICENSE and NOTICE.md into the app, so the Licences pop-up always shows the same texts as the repo. */
abstract class LicenceTexts : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val licence: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val notices: RegularFileProperty

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @TaskAction
    fun copy() {
        val dir = out.get().asFile
        licence.get().asFile.copyTo(dir.resolve("LICENSE"), overwrite = true)
        notices.get().asFile.copyTo(dir.resolve("NOTICE.md"), overwrite = true)
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<LicenceTexts>("${variant.name}LicenceTexts") {
            licence.set(rootProject.file("LICENSE"))
            notices.set(rootProject.file("NOTICE.md"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, LicenceTexts::out)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.savedstate:savedstate-ktx:1.2.1")
    implementation("androidx.core:core-ktx:1.15.0")

    // pictures of the Firelight look, drawn by a test (FirelightShotsTest) so it can be compared with the canvas
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.11.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.11.0")
    testImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
}

// a failed test says what it expected in the build's log
tasks.withType<Test>().configureEach { testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
