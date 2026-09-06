plugins { id("com.android.library"); kotlin("android"); id("com.google.devtools.ksp") }
android { namespace = "app.pocketloom.storage"; compileSdk = 36; defaultConfig { minSdk = 26 }; compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
kotlin { jvmToolchain(17) }
dependencies {
 implementation(project(":core:domain"))
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
 api("androidx.room:room-runtime:2.8.3")
 implementation("androidx.room:room-ktx:2.8.3")
 implementation("androidx.datastore:datastore-preferences:1.1.7")
 ksp("androidx.room:room-compiler:2.8.3")
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
