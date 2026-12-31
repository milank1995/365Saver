import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.android.build.api.dsl.ApplicationVariantDimension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Crashlytics needs the mapping file to show readable names. It is sent to Firebase only when asked for: gradlew ... -PuploadMapping
val uploadMapping = providers.gradleProperty("uploadMapping").isPresent

// AdMob: the three IDs of the owner go here, and nowhere else. While one of them is empty, every build uses Google's official test IDs.
// The debug and check builds always do.
val adMobApp = ""      // ca-app-pub-...~...
val adMobBanner = ""   // ca-app-pub-.../...
val adMobRewarded = "" // ca-app-pub-.../...
val testAds = listOf("ca-app-pub-3940256099942544~3347511713", "ca-app-pub-3940256099942544/9214589741", "ca-app-pub-3940256099942544/5224354917")
val realAds = listOf(adMobApp, adMobBanner, adMobRewarded).takeIf { ids -> ids.none { it.isBlank() } } ?: testAds

fun ApplicationVariantDimension.adIds(ids: List<String>) {
    manifestPlaceholders["adMobApp"] = ids[0]
    buildConfigField("String", "AD_BANNER", "\"${ids[1]}\"")
    buildConfigField("String", "AD_REWARDED", "\"${ids[2]}\"")
}

android {
    namespace = "com.saver365.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.saver365.app" // Permanent after the first Play Store release.
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "1.0.0"
        buildConfigField("boolean", "SENDS_USAGE", "true")
        buildConfigField("boolean", "TEST_CRASH", "false")
        adIds(testAds)
    }
    buildTypes {
        // Never sends anything to Firebase.
        debug { buildConfigField("boolean", "SENDS_USAGE", "false") }
        release {
            adIds(realAds)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = uploadMapping }
        }
        // The release build with the debug key, only to try Firebase on an emulator. It can crash on purpose.
        create("check") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "TEST_CRASH", "true")
            adIds(testAds)
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = uploadMapping }
        }
    }
    // The debug menu is only in the debug build. The others get an empty one.
    sourceSets {
        getByName("release").java.srcDir("src/noMenu/java")
        getByName("check").java.srcDir("src/noMenu/java")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    // The user picks a language inside the app, so every language must be in each download.
    bundle { language { enableSplit = false } }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)
    implementation(libs.ads)
    implementation(libs.ump)
    implementation(libs.play.review)
    implementation(libs.play.update)
    testImplementation(libs.junit)
    testImplementation(libs.json) // Android has org.json built in; the tests on the PC need their own copy.
}
