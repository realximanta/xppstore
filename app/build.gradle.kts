plugins { id("com.android.application") }
android {
    namespace = "xyz.ximanta.xppstore"
    compileSdk = 35
    defaultConfig {
        applicationId = "xyz.ximanta.xppstore"
        minSdk = 30
        targetSdk = 35
        versionCode = providers.environmentVariable("VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("VERSION_NAME").orNull ?: "0.1.0-dev"
    }
    val key = System.getenv("SIGNING_KEYSTORE")
    if (!key.isNullOrBlank()) {
        signingConfigs.create("production") {
            storeFile = file(key)
            storePassword = System.getenv("SIGNING_STORE_PASSWORD")
            keyAlias = System.getenv("SIGNING_KEY_ALIAS")
            keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("production")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.work:work-runtime:2.10.1")
    testImplementation("junit:junit:4.13.2")
}
