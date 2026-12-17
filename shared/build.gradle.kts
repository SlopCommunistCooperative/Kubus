import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

kotlin {
    android {
        namespace = "io.github.slopcommunistcooperative.meowmos.shared"
        compileSdk = 37
        minSdk = 35

        withHostTestBuilder {}
    }

    val xcf = XCFramework("KubusShared")
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "KubusShared"
            isStatic = true
            xcf.add(this)
        }
    }

    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=kotlin.time.ExperimentalTime",
            "-opt-in=kotlin.uuid.ExperimentalUuidApi",
            "-Xexpect-actual-classes",
        )
    }

    sourceSets {
        commonMain.dependencies {
            api("androidx.datastore:datastore-core-okio:1.2.1")
            api("androidx.room:room-runtime:2.8.5")
            api("androidx.sqlite:sqlite:2.6.2")
            api("io.ktor:ktor-client-core:3.6.2")
            implementation("io.ktor:ktor-client-content-negotiation:3.6.2")
            implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
            implementation("androidx.collection:collection:1.6.0")
            implementation("org.jetbrains:markdown:0.7.13")
        }

        androidMain.dependencies {
            implementation("androidx.room:room-ktx:2.8.5")
            implementation("io.ktor:ktor-client-okhttp:3.6.2")
            implementation("com.squareup.okhttp3:okhttp:5.5.0")
        }

        iosMain.dependencies {
            implementation("androidx.sqlite:sqlite-bundled:2.6.2")
            implementation("io.ktor:ktor-client-darwin:3.6.2")
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
            implementation("io.ktor:ktor-client-mock:3.6.2")
        }
    }
}

dependencies {
    add("kspAndroid", "androidx.room:room-compiler:2.8.5")
    add("kspIosArm64", "androidx.room:room-compiler:2.8.5")
    add("kspIosSimulatorArm64", "androidx.room:room-compiler:2.8.5")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
