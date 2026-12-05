plugins {
    id("com.android.application")
}

android {
    namespace = "com.caspian.betac"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.caspian.betac"
        minSdk = 26
        targetSdk = 34
        versionCode = 268
        versionName = "1.3.56-BetaC"
        providers.gradleProperty("caspianVersionCode").orNull?.let { versionCode = it.toInt() }
        providers.gradleProperty("caspianVersionName").orNull?.let { versionName = it }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        create("prod") {
            dimension = "env"
        }
    }

    val keystoreFilePath = providers.gradleProperty("caspianKeystoreFile").orNull
        ?: System.getenv("CASPIAN_KEYSTORE_FILE")
    val keystorePassword = providers.gradleProperty("caspianKeystorePassword").orNull
        ?: System.getenv("CASPIAN_KEYSTORE_PASSWORD")
    val keyAliasValue = providers.gradleProperty("caspianKeyAlias").orNull
        ?: System.getenv("CASPIAN_KEY_ALIAS")
    val keyPasswordValue = providers.gradleProperty("caspianKeyPassword").orNull
        ?: System.getenv("CASPIAN_KEY_PASSWORD")

    signingConfigs {
        create("release") {
            if (!keystoreFilePath.isNullOrBlank() &&
                !keystorePassword.isNullOrBlank() &&
                !keyAliasValue.isNullOrBlank() &&
                !keyPasswordValue.isNullOrBlank()
            ) {
                storeFile = file(keystoreFilePath)
                storePassword = keystorePassword
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
            }
        }
    }

    val requestedAbis = providers.gradleProperty("caspianAbis").orNull?.trim().orEmpty()
    if (requestedAbis.isNotEmpty()) {
        splits {
            abi {
                isEnable = true
                reset()
                if (requestedAbis.equals("all", ignoreCase = true)) {
                    include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
                } else {
                    val abiList = requestedAbis.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    include(*abiList.toTypedArray())
                }
                isUniversalApk = false
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets {
        getByName("main") {
            assets.srcDirs("src/main/assets")
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.webkit:webkit:1.13.0")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.media:media:1.7.0")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.0")
    implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
    implementation("org.mozilla.geckoview:geckoview:160.0.20261116130455")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    testImplementation("org.mockito:mockito-core:5.11.0")

    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test:rules:1.5.0")
}

