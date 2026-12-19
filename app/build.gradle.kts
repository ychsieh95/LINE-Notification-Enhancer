import java.util.Properties

plugins { id("com.android.application") }
val appVersion = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
android {
    namespace = "cc.holey.linenotificationenhancer"
    // Keep Android 36.1 until the API 37 behavior changes have device coverage.
    //noinspection GradleDependency
    compileSdk = 36
    compileSdkMinor = 1
    sourceSets.getByName("main").assets.directories.add(rootProject.file("docs/update-history/app").path)
    bundle {
        language { enableSplit = false }
    }
    defaultConfig {
        applicationId = "cc.holey.linenotificationenhancer"
        minSdk = 26
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
}
dependencies {
    // Google Play checkout for the optional Support development contribution only.
    implementation("com.android.billingclient:billing:9.2.1")
    constraints {
        // Play Billing pulls in the outdated fragment 1.1.0; the app does not use it directly.
        // 1.8.9 updates it without the many extra libraries that 1.9 adds.
        //noinspection GradleDependency
        implementation("androidx.fragment:fragment:1.8.9")
    }
}
