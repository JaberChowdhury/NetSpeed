plugins{id("com.android.application");id("org.jetbrains.kotlin.android");id("org.jetbrains.kotlin.plugin.compose")}
android{namespace="com.jaber.netspeed";compileSdk=35
 defaultConfig{applicationId="com.jaber.netspeed";minSdk=26;targetSdk=35;versionCode=8;versionName="0.1.7"
  ndk{abiFilters+=((findProperty("emuAbi") as? String)?:"arm64-v8a")}}
 signingConfigs{create("release"){
   storeFile=file(System.getenv("KEYSTORE_PATH")?:"release.keystore")
   storePassword=System.getenv("KEYSTORE_PASSWORD");keyAlias="netspeed"
   keyPassword=System.getenv("KEYSTORE_PASSWORD")}}
 buildTypes{release{signingConfig=signingConfigs.getByName("release");isMinifyEnabled=true;isShrinkResources=true;proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro")}}
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}
 kotlinOptions{jvmTarget="17"}
 buildFeatures{compose=true}
 sourceSets{getByName("main"){jniLibs.srcDirs("src/main/jniLibs")}}
}
dependencies{
 val bom=platform("androidx.compose:compose-bom:2025.06.01")
 implementation(bom);implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.ui:ui");implementation("androidx.compose.foundation:foundation")
 implementation("androidx.activity:activity-compose:1.10.1")
 implementation("androidx.core:core-ktx:1.16.0")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}
