import java.util.Properties

plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.kotlin.serialization)
}

// Release signing: signing.properties for local builds, environment variables on CI.
val signing = Properties().apply {
	rootProject.file("signing.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? =
	signing.getProperty(key) ?: providers.environmentVariable(env).orNull?.takeIf { it.isNotBlank() }

android {
	namespace = "ir.mmd.androiddev.stqa"
	compileSdk {
		version = release(37) { minorApiLevel = 2 }
	}

	defaultConfig {
		applicationId = "ir.mmd.androiddev.stqa"
		minSdk = 26
		targetSdk = 37
		versionCode = 4
		versionName = "3.0.0"
	}

	signingConfigs {
		val store = signingValue("storeFile", "SIGNING_STORE_FILE")
		if (store != null) {
			create("release") {
				storeFile = rootProject.file(store)
				storePassword = signingValue("storePassword", "SIGNING_STORE_PASSWORD")
				keyAlias = signingValue("keyAlias", "SIGNING_KEY_ALIAS")
				keyPassword = signingValue("keyPassword", "SIGNING_KEY_PASSWORD")
					?: signingValue("storePassword", "SIGNING_STORE_PASSWORD")
			}
		}
	}

	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
			signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
		}
	}

	lint {
		warningsAsErrors = false
		abortOnError = true
		disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}

	buildFeatures {
		compose = true
	}

	testOptions {
		unitTests.isIncludeAndroidResources = true
	}

	packaging {
		resources {
			excludes += "/META-INF/{AL2.0,LGPL2.1}"
		}
	}
}

dependencies {
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.lifecycle.runtime.compose)
	implementation(libs.androidx.graphics.shapes)
	implementation(libs.androidx.navigation3.runtime)
	implementation(libs.androidx.navigation3.ui)
	implementation(libs.kotlinx.serialization.core)
	implementation(platform(libs.compose.bom))
	implementation(libs.compose.ui)
	implementation(libs.compose.material3)
	implementation(libs.compose.ui.tooling.preview)
	debugImplementation(libs.compose.ui.tooling)
	debugImplementation(libs.compose.ui.test.manifest)

	testImplementation(libs.junit)
	testImplementation(libs.robolectric)
	testImplementation(libs.androidx.test.junit)
	testImplementation(platform(libs.compose.bom))
	testImplementation(libs.compose.ui.test.junit4)
}
