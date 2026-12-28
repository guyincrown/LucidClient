plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val appId = property("LUCID_APP_ID") as String
android {
    namespace = "com.guyincrown.lucid"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.guyincrown.lucid"
        minSdk = 26; targetSdk = 34; versionCode = 2; versionName = "0.2"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        externalNativeBuild { cmake { arguments += "-DANDROID_STL=c++_shared" } }
        manifestPlaceholders["discordScheme"] = "discord-$appId"
        buildConfigField("long", "APP_ID", "${appId}L")
        buildConfigField("String", "IMAGES", "\"${property("LUCID_IMAGES")}\"")
    }
    buildFeatures { prefab = true; buildConfig = true }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation(files("libs/discord.aar")); implementation("androidx.browser:browser:1.8.0") }
