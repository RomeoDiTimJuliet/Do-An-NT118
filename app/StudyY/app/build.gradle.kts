plugins {
    alias(libs.plugins.android.application)
}

// Backend base URL. Override at build time with:
//   -PstudyyApiBaseUrl=http://10.0.2.2:8081/api/v1/
val studyyApiBaseUrl: String = (providers.gradleProperty("studyyApiBaseUrl").orNull
        ?: "https://studxy-api.finnvnoi.top/api/v1/")
    .let { if (it.endsWith("/")) it else "$it/" }

// Google Web Client ID. Override at build time with:
//   -PstudyyGoogleClientId=xxxx.apps.googleusercontent.com
//
// Day la Client ID dang "Web application" (khong phai Android client). Server
// dung chinh gia tri nay lam audience khi kiem tra ID token, va Credential
// Manager dung no lam serverClientId de xin ID token co audience dung.
//
// Khong phai secret: no nam trong APK va duoc gui kem moi request dang nhap
// Google duoi dang audience cua JWT. De trong -> nut Google bao chua cau hinh.
val studyyGoogleClientId: String = providers.gradleProperty("studyyGoogleClientId").orNull ?: ""

android {
    namespace = "com.doan.studyy"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.doan.studyy"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"$studyyApiBaseUrl\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$studyyGoogleClientId\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests {
            // org.json comes from the JVM artifact on the unit test classpath;
            // everything else that is not stubbed out returns a default value
            // instead of throwing "not mocked".
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.fragment)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.recyclerview)
    implementation(libs.sdp)
    implementation(libs.ssp)
    implementation(libs.annotation)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.zxing)
    implementation("io.github.chaosleung:pinview:1.4.4")
    implementation("com.github.Philjay:MPAndroidChart:v3.1.0")
    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
