import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// Keep per-project ASR settings outside version control, including for offline builds.
val localAsr = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

android {
    namespace = "com.example.eyeandroidproject"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        for (key in listOf("BAIDU_ASR_APP_ID", "BAIDU_ASR_API_KEY", "BAIDU_ASR_SECRET_KEY")) {
            val value = providers.gradleProperty(key).orElse(providers.environmentVariable(key))
                .orNull?.trim()?.takeIf { it.isNotEmpty() } ?: localAsr.getProperty(key, "").trim()
            if (value.isBlank()) logger.warn("H4000 voice recognition disabled: missing $key")
            manifestPlaceholders[key] = value
            val quoted = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
            buildConfigField("String", key, quoted)
        }
        applicationId = "com.example.eyeandroidproject"
        // Rokid Glass3 SDK 要求最低 API 24（设备为 Android 8+）
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters.add("armeabi-v7a")
            abiFilters.add("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.setSrcDirs(listOf("src/main/jniLibs"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    packaging {
        // 百度的 DNN 端点检测从 nativeLibraryDir 读取模型文件。
        jniLibs.useLegacyPackaging = true
        // 百度 ASR 的模型 so 包含内嵌模型数据，禁止 strip 否则 VAD 引擎加载失败
        jniLibs.keepDebugSymbols.add("lib/**/libvad.dnn.so")
        jniLibs.keepDebugSymbols.add("lib/**/libbd_easr_s1_merge_normal_20151216.dat.so")
        // Rokid SDK 与其他库的原生库冲突兜底
        jniLibs.pickFirsts.add("lib/arm64-v8a/libr2aud.so")
        jniLibs.pickFirsts.add("lib/armeabi-v7a/libr2aud.so")
    }


    kotlinOptions {
        jvmTarget = "11"
    }
}



dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    //功能包（material 由 libs.material 统一管理，避免重复引入旧版本导致 Material3 主题下组件退化）
    implementation("androidx.vectordrawable:vectordrawable-animated:1.1.0")
    //gson的工具
    implementation(libs.gson)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")
    //数据请求处理
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-scalars:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.1")

    //添加关于token的依赖
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // 如果你使用Tink
    implementation("com.google.crypto.tink:tink-android:1.7.0")
    //语言识别的sdk
    implementation(files("libs\\bdasr_V3_20250507_b610f20.jar"))

    // CameraX 核心依赖（稳定版本）
    val camerax_version = "1.4.2"
    implementation("androidx.camera:camera-core:${camerax_version}")
    implementation("androidx.camera:camera-camera2:${camerax_version}")
    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
    implementation("androidx.camera:camera-video:${camerax_version}")
    implementation("androidx.camera:camera-view:${camerax_version}")
    implementation("androidx.camera:camera-extensions:${camerax_version}")

    // 添加
    implementation("androidx.gridlayout:gridlayout:1.0.0")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Maven Central 发布的 WebRTC，包含支持 16 KB 页大小的 64 位原生库
    implementation("io.github.webrtc-sdk:android:137.7151.03")

    // Rokid Glass3 眼镜端 SDK（离线语音指令/在线ASR/离线TTS）
    implementation("com.rokid.security:glass3.open.sdk:2.2.0-E") {
        exclude(group = "org.slf4j")
    }
    // VoiceAction/IVoiceCallback 数据类（显式声明以保证编译期可见）
    implementation("com.rokid.security:glass3.sdk.base.data:2.2.0-E") {
        exclude(group = "org.slf4j")
    }


}
