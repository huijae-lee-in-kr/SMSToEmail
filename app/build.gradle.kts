import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.ksp)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

android {
    namespace = "lhj.smsforward"
    compileSdk = 36

    defaultConfig {
        applicationId = "lhj.smsforward"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "0.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        val googleClientWebId = localProperties.getProperty("google_client_web_id") ?: ""
        buildConfigField("String", "GOOGLE_CLIENT_WEB_ID", "\"$googleClientWebId\"")

        val slackWebhook = localProperties.getProperty("slack_webhook") ?: ""
        buildConfigField("String", "SLACK_WEBHOOK", "\"$slackWebhook\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore.jks")
            storePassword = "123456"
            keyAlias = "key0" // 실제 Keystore의 별칭(Alias)으로 변경하세요.
            keyPassword = "123456"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // debug 빌드에서는 기본 디버그 서명을 사용하도록 수정 (keystore 파일 부재 대비)
            // signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            val output = this as com.android.build.gradle.internal.api.ApkVariantOutputImpl
            // 파일명에 한글이 포함될 경우 빌드 환경에 따라 에러가 발생할 수 있어 영문으로 변경
            output.outputFileName = "SMSForward-${variant.name}.apk"
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/NOTICE.md"
            
            // JavaMail 및 Google API 라이브러리 충돌 방지를 위한 pickFirst 설정
            pickFirsts += "META-INF/LICENSE"
            pickFirsts += "META-INF/LICENSE.txt"
            pickFirsts += "META-INF/notice.txt"
            pickFirsts += "META-INF/NOTICE"
            pickFirsts += "META-INF/NOTICE.txt"
            pickFirsts += "META-INF/ASL2.0"
            pickFirsts += "META-INF/javamail.providers"
            pickFirsts += "META-INF/mailcap"
            pickFirsts += "META-INF/javamail.default.providers"
            pickFirsts += "META-INF/mailcap.default"
        }
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.material)
    
    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    
    // Google API Client & Gmail (Restored)
    implementation(libs.google.api.client)
    implementation(libs.google.api.services.gmail)
    implementation(libs.google.auth.library)
    implementation(libs.android.mail)
    implementation(libs.android.activation)
    implementation(libs.play.services.auth)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

kotlin {
    jvmToolchain(17)
}

tasks.register<Copy>("copyApksToRootOutput") {
    group = "build"
    description = "Copies generated APKs to the root output folder."
    
    from(layout.buildDirectory.dir("outputs/apk"))
    include("**/*.apk")
    into(rootProject.projectDir.resolve("outputs"))
    includeEmptyDirs = false
    
    // Flatten the directory structure
    eachFile {
        path = name 
    }
}

tasks.matching { it.name.startsWith("assemble") }.all {
    finalizedBy("copyApksToRootOutput")
}
