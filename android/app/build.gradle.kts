import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "com.echoesofchoice.app"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.echoesofchoice.app"
    minSdk = 26
    targetSdk = 36
    versionCode = 47
    versionName = "9.1.0"
  }

  val keystorePropsFile = System.getenv("ECHOES_KEYSTORE_PROPS")?.let(::file)
    ?: File(System.getProperty("user.home"), ".echoes-signing/keystore.properties")
  val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
      keystorePropsFile.inputStream().use(::load)
    }
  }
  val hasReleaseSigning = keystoreProps.getProperty("storeFile")?.isNotBlank() == true &&
    keystoreProps.getProperty("storePassword")?.isNotBlank() == true &&
    keystoreProps.getProperty("keyAlias")?.isNotBlank() == true &&
    keystoreProps.getProperty("keyPassword")?.isNotBlank() == true

  if (hasReleaseSigning) {
    signingConfigs {
      create("release") {
        storeFile = file(keystoreProps.getProperty("storeFile"))
        storePassword = keystoreProps.getProperty("storePassword")
        keyAlias = keystoreProps.getProperty("keyAlias")
        keyPassword = keystoreProps.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  debugImplementation(libs.androidx.compose.ui.tooling)

  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
