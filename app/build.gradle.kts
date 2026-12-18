import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Firebase Analytics: chỉ bật plugin Google Services khi có app/google-services.json.
// Bản public không kèm file này nên vẫn build được, chỉ không gửi số liệu Analytics
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Khoá ký bản release: đường dẫn và mật khẩu đọc từ keystore.properties ở thư mục gốc dự án.
// File đó và file khoá (.jks) KHÔNG đưa lên git; mất khoá là không cập nhật được app trên Google Play
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "com.nguyenvanhuy.sorobanmath"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.nguyenvanhuy.sorobanmath"
        minSdk = 24
        targetSdk = 36
        versionCode = 19
        versionName = "1.18"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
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
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    // Java 17: bộ sinh đề (package sinhde) dùng record, switch "->" và instanceof có biến.
    // D8 tự chuyển các cú pháp này (và List.of, Set.copyOf...) để chạy được từ minSdk 24
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.viewpager2)
    // Firebase Analytics (đo lượt chơi). Bảng xếp hạng trực tuyến (Auth + Firestore) đã bỏ: dữ liệu chỉ lưu trên máy
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}

