import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.android.build.api.dsl.ApplicationVariantDimension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Crashlytics needs the mapping file to show readable names. Every release build sends it to Firebase, also the one that Android Studio signs, so it
// needs internet. To build one only to look at it: gradlew assembleRelease -PnoUpload. The check build sends it only with -PuploadMapping.
val uploadMapping = providers.gradleProperty("uploadMapping").isPresent
val noUpload = providers.gradleProperty("noUpload").isPresent

// AdMob: only the release build uses the app ID of the owner and real ads; the debug and check builds always use Google's official test IDs.
// The IDs of the ads themselves are in RemoteValues.kt, because Remote Config can change them.
val adMobApp = "ca-app-pub-8262479902787896~6322629366"
val adMobTestApp = "ca-app-pub-3940256099942544~3347511713"

fun ApplicationVariantDimension.ads(real: Boolean) {
    manifestPlaceholders["adMobApp"] = if (real) adMobApp else adMobTestApp
    buildConfigField("boolean", "REAL_ADS", real.toString())
}

android {
    namespace = "com.saver365.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.saver365.app" // Permanent after the first Play Store release.
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "1.0.1"
        buildConfigField("boolean", "SENDS_USAGE", "true")
        buildConfigField("boolean", "TEST_CRASH", "false")
        ads(real = false)
    }
    buildTypes {
        // Never sends anything to Firebase.
        debug { buildConfigField("boolean", "SENDS_USAGE", "false") }
        release {
            ads(real = true)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = !noUpload }
        }
        // The release build with the debug key, only to try Firebase on an emulator. It can crash on purpose.
        create("check") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "TEST_CRASH", "true")
            // To measure on a phone without sending anything: gradlew assembleCheck -PnoUsage
            if (providers.gradleProperty("noUsage").isPresent) buildConfigField("boolean", "SENDS_USAGE", "false")
            ads(real = false)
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

room { schemaDirectory("$projectDir/schemas") }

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
    implementation(libs.work)
    implementation(libs.play.review)
    implementation(libs.play.update)
    testImplementation(libs.junit)
    testImplementation(libs.json) // Android has org.json built in; the tests on the PC need their own copy.
    testImplementation(libs.sqlite.jdbc) // Only to run the change of the database on the PC.
}
