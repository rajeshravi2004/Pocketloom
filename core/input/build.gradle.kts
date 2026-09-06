plugins { id("com.android.library"); kotlin("android") }
android { namespace = "app.pocketloom.input"; compileSdk = 36; defaultConfig { minSdk = 26 }; compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
kotlin { jvmToolchain(17) }
dependencies {
 implementation(project(":core:domain"))
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
 implementation("androidx.exifinterface:exifinterface:1.4.1")
}
