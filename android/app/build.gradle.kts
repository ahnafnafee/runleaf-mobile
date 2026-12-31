plugins {
    id("opencode.android.application")
}

// The languages the app is translated into (docs/translating.md).
val appLanguages = listOf(
    "en", "am", "ar", "az", "b+pa+Arab", "bg", "bn", "bs", "ca", "cs", "da", "de", "dv", "dz", "el",
    "es", "et", "fa", "fi", "fo", "fr", "hi", "hr", "hu", "hy", "in", "is", "it", "iw", "ja", "ka",
    "km", "ko", "lo", "lt", "lv", "mk", "mn", "ms", "my", "nb", "ne", "nl", "pl", "pt-rBR", "ro",
    "ru", "si", "sk", "sl", "sq", "sr", "sv", "tg", "th", "tk", "tr", "uk", "ur", "uz", "vi",
    "zh-rCN", "zh-rTW",
)

android {
    namespace = "ai.opencode.app"
    defaultConfig {
        applicationId = "dev.runleaf.mobile"
        // CI stamps builds so testers can tell them apart: the version code (each build installs
        // over the last), the release's version (OC_VERSION_NAME) for releases, else the short
        // commit SHA in the name.
        versionCode = providers.environmentVariable("OC_VERSION_CODE").orNull?.toIntOrNull() ?: 26
        versionName = providers.environmentVariable("OC_VERSION_NAME").orNull
            ?: ("2.2.21" + (providers.environmentVariable("OC_VERSION_SUFFIX").orNull?.let { "-$it" } ?: ""))
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Google's settings for notifications (mobile/signing). Without them the app offers none.
        providers.environmentVariable("RUNLEAF_GOOGLE_SERVICES").orNull?.let { path ->
            val google = groovy.json.JsonSlurper().parse(file(path)) as Map<*, *>
            val project = google["project_info"] as Map<*, *>
            val client = (google["client"] as List<*>).first() as Map<*, *>
            val key = (client["api_key"] as List<*>).first() as Map<*, *>
            resValue("string", "google_app_id", (client["client_info"] as Map<*, *>)["mobilesdk_app_id"] as String)
            resValue("string", "gcm_defaultSenderId", project["project_number"] as String)
            resValue("string", "google_api_key", key["current_key"] as String)
            resValue("string", "project_id", project["project_id"] as String)
        }
    }
    // The key lives outside the repo (mobile/signing). Without it a release build is unsigned.
    val uploadKey = providers.environmentVariable("ANDROID_UPLOAD_KEYSTORE_PATH").orNull
    if (uploadKey != null) {
        signingConfigs.create("upload") {
            storeFile = file(uploadKey)
            storePassword = providers.environmentVariable("ANDROID_UPLOAD_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("ANDROID_UPLOAD_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("ANDROID_UPLOAD_KEY_PASSWORD").get()
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            // R8 is what makes Compose fast in release: it strips the debug-only paths, inlines
            // and devirtualises the runtime. Libraries ship their own keep rules;
            // proguard-rules.pro holds workarounds.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("upload")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("benchmark") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".benchmark"
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            isProfileable = true
        }
    }
    buildFeatures {
        buildConfig = true
        resValues = true
    }
    androidResources {
        // Library (Material, AndroidX) translations are kept only for the app's own languages, so
        // their labels, e.g. a sheet's "Drag handle", never read in a language the app isn't in.
        localeFilters += appLanguages
        // Android's per-app language setting lists the languages that have a values-xx folder.
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":server"))
    implementation(project(":feature:session"))
    implementation(project(":feature:transcript"))
    implementation(project(":feature:composer"))
    implementation(project(":feature:drawer"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:voice"))
    implementation(project(":feature:media"))
    implementation(project(":feature:system"))
    implementation(project(":devtools"))
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.adaptive)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.work.runtime)
    debugImplementation(libs.compose.ui.tooling)
    // TestIsolationGuard, WireFixture and the network block (see AGENTS.md "Tests").
    testImplementation(testFixtures(project(":server")))
    // AppWideWorkTests: real window stores, whose sends need Android's main looper.
    testImplementation(libs.robolectric)
    constraints {
        implementation(libs.androidx.fragment) {
            because("Firebase Messaging's Play services pull in fragment 1.1.0, which Google Play flags as outdated")
        }
        implementation(libs.androidx.navigationevent) {
            because("1.1.x throws when a popup closes during a predictive back gesture")
        }
    }
}
