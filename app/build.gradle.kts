import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.google.services)
    jacoco
}

android {
    namespace = "com.example.callfilter"
    compileSdk = 37

    val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
    val admobTestBannerId = "ca-app-pub-3940256099942544/6300978111"
    val admobTestRewardedId = "ca-app-pub-3940256099942544/5224354917"

    defaultConfig {
        applicationId = "com.ramon.callfilter"
        minSdk = 29
        targetSdk = 37
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = providers.gradleProperty("VERSION_NAME").orNull ?: "1.0.0"

        manifestPlaceholders["admobAppId"] = admobTestAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobTestBannerId\"")
        buildConfigField("String", "ADMOB_REWARDED_ID", "\"$admobTestRewardedId\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val keystorePath = System.getenv("KEYSTORE_PATH")
    signingConfigs {
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            manifestPlaceholders["admobAppId"] =
                System.getenv("ADMOB_APP_ID") ?: admobTestAppId
            buildConfigField(
                "String",
                "ADMOB_BANNER_ID",
                "\"${System.getenv("ADMOB_BANNER_ID") ?: ""}\""
            )
            buildConfigField(
                "String",
                "ADMOB_REWARDED_ID",
                "\"${System.getenv("ADMOB_REWARDED_ID") ?: ""}\""
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

jacoco {
    toolVersion = "0.8.12"
}

val unitTestExecFile = layout.buildDirectory.file(
    "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
)
val kotlinDebugClasses = layout.buildDirectory.dir("tmp/kotlin-classes/debug")

fun registerCoverageGate(
    taskName: String,
    packagePath: String,
    lineMinimum: String,
    branchMinimum: String
) = tasks.register<JacocoCoverageVerification>(taskName) {
    dependsOn("testDebugUnitTest")
    executionData.setFrom(unitTestExecFile)
    classDirectories.setFrom(
        fileTree(kotlinDebugClasses) {
            include("com/example/callfilter/$packagePath/**")
        }
    )
    sourceDirectories.setFrom(files("src/main/java/com/example/callfilter/$packagePath"))
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = lineMinimum.toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                minimum = branchMinimum.toBigDecimal()
            }
        }
    }
}

val verifyDomainCoverage = registerCoverageGate(
    taskName = "verifyDomainCoverage",
    packagePath = "domain",
    lineMinimum = "0.90",
    branchMinimum = "0.80"
)

val verifyViewModelCoverage = registerCoverageGate(
    taskName = "verifyViewModelCoverage",
    packagePath = "adapter/input/ui/viewmodel",
    lineMinimum = "0.80",
    branchMinimum = "0.00"
)

tasks.named("check") {
    dependsOn(verifyDomainCoverage, verifyViewModelCoverage)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Dependency Injection - Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // ==========================================
    // Monetização e Operações (Épico 3)
    // ==========================================
    implementation("com.google.android.gms:play-services-ads:23.0.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")
    implementation(libs.play.billing)
    
    // Firebase BoM & Remote Config
    implementation(platform(libs.firebase.bom))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-config-ktx")

    // Testes Unitarios
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.5.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
}