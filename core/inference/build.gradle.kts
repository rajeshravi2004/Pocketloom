plugins { id("com.android.library"); kotlin("android") }
android { namespace = "app.pocketloom.inference"; compileSdk = 36; defaultConfig { minSdk = 26 }; compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
kotlin { jvmToolchain(17) }
dependencies {
 implementation(project(":core:domain"))
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
 implementation("com.google.mlkit:text-recognition:16.0.1")
 implementation("com.google.mlkit:image-labeling:17.0.9")
 implementation("com.google.mlkit:barcode-scanning:17.3.0")
 implementation("com.google.mlkit:genai-summarization:1.0.0-beta1")
 implementation("com.google.mlkit:genai-rewriting:1.0.0-beta1")
 implementation("com.google.mlkit:genai-image-description:1.0.0-beta1")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.10.2")
}
