import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    id("com.android.application")
    id("io.github.takahirom.roborazzi")
    id("jacoco")
}

android {
    namespace = "com.example.cinemamap"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.cinemamap"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.jvmArgs("--enable-native-access=ALL-UNNAMED")
                // Robolectric loads app classes through its sandbox classloader; without this
                // JaCoCo cannot attribute lines executed by the Robolectric UI tests.
                it.extensions.configure(JacocoTaskExtension::class) {
                    isIncludeNoLocationClasses = true
                    excludes = listOf("jdk.internal.*")
                }
            }
        }
    }

    lint {
        // The wrapper is pinned to the version required by the selected AGP.
        // Gradle availability is not an application correctness warning.
        disable += "AndroidGradlePluginVersion"
    }
}

jacoco {
    toolVersion = "0.8.14"
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.customview:customview:1.2.0")
    implementation("androidx.dynamicanimation:dynamicanimation:1.1.0")

    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("androidx.test.espresso:espresso-core:3.7.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.79.0")
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    val excludedClasses = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        // Pure Canvas rendering is exercised by the five Roborazzi goldens. Robolectric
        // loads Views through a sandbox classloader, so JaCoCo cannot attribute those lines.
        "**/SeatLegendView*.*",
    )
    classDirectories.setFrom(
        files(
            fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
                exclude(excludedClasses)
            },
            fileTree(
                layout.buildDirectory.dir(
                    "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
                )
            ) {
                exclude(excludedClasses)
            },
            fileTree(layout.buildDirectory.dir("intermediates/javac/debug/classes")) {
                exclude(excludedClasses)
            },
        )
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec",
            )
        }
    )

    doLast {
        val xmlReport = reports.xml.outputLocation.get().asFile
        val xml = xmlReport.readText()
        check(xml.contains("<counter ")) {
            "JaCoCo report is empty; verify classDirectories and executionData paths."
        }

        fun coverageRatio(type: String): Double {
            val match = Regex(
                """<counter type="$type" missed="(\d+)" covered="(\d+)"/>"""
            ).findAll(xml).lastOrNull()
                ?: error("JaCoCo report has no $type counter.")
            val missed = match.groupValues[1].toDouble()
            val covered = match.groupValues[2].toDouble()
            return covered / (missed + covered)
        }

        check(coverageRatio("LINE") >= 0.20) {
            "Line coverage fell below the 20% project baseline."
        }
        check(coverageRatio("BRANCH") >= 0.15) {
            "Branch coverage fell below the 15% project baseline."
        }
    }
}

