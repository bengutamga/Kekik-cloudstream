import com.lagradost.cloudstream3.gradle.CloudstreamExtension
import com.android.build.gradle.BaseExtension

buildscript {
    repositories {
        google()
        // Maven Central aynasi (repo.maven.apache.org 429 verirse)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // Shitpack repo which contains our tools and dependencies
        maven("https://jitpack.io")
    }

    dependencies {
        classpath("com.android.tools.build:gradle:8.7.3")
        // Cloudstream gradle plugin which makes everything work and builds plugins
        classpath("com.github.recloudstream:gradle:master-SNAPSHOT")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}

allprojects {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        maven("https://jitpack.io")
    }
}

fun Project.cloudstream(configuration: CloudstreamExtension.() -> Unit) = extensions.getByName<CloudstreamExtension>("cloudstream").configuration()

fun Project.android(configuration: BaseExtension.() -> Unit) = extensions.getByName<BaseExtension>("android").configuration()

subprojects {
    apply(plugin = "com.android.library")
    apply(plugin = "kotlin-android")
    apply(plugin = "com.lagradost.cloudstream3.gradle")

    cloudstream {
        // when running through github workflow, GITHUB_REPOSITORY should contain current repository name
        setRepo(System.getenv("GITHUB_REPOSITORY") ?: "https://github.com/bengutamga/Kekik-cloudstream")

        authors = listOf("keyiflerolsun")
    }

    android {
        namespace = "com.keyiflerolsun"

        defaultConfig {
            minSdk = 21
            compileSdkVersion(35)
            targetSdk = 35
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
        }

        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile> {
            compilerOptions {
                jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
                freeCompilerArgs.addAll(
                    listOf(
                        "-Xno-call-assertions",
                        "-Xno-param-assertions",
                        "-Xno-receiver-assertions",
                        "-Xsuppress-version-warnings"
                    )
                )
            }
        }
    }


    dependencies {
        val cloudstream by configurations
        val implementation by configurations

        // Stubs for all Cloudstream classes
        cloudstream("com.lagradost:cloudstream3:pre-release")

        // these dependencies can include any of those which are added by the app,
        // but you dont need to include any of them if you dont need them
        // https://github.com/recloudstream/cloudstream/blob/master/app/build.gradle
        implementation(kotlin("stdlib"))                                              // Kotlin'in temel kÃƒÂ¼tÃƒÂ¼phanesi
        implementation("com.github.Blatzar:NiceHttp:0.4.11")                          // HTTP kÃƒÂ¼tÃƒÂ¼phanesi
        implementation("org.jsoup:jsoup:1.18.3")                                      // HTML ayrÃ„Â±Ã…Å¸tÃ„Â±rÃ„Â±cÃ„Â±
        implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.16.0")   // Kotlin iÃƒÂ§in Jackson JSON kÃƒÂ¼tÃƒÂ¼phanesi
        implementation("com.fasterxml.jackson.core:jackson-databind:2.16.0")          // JSON-nesne dÃƒÂ¶nÃƒÂ¼Ã…Å¸tÃƒÂ¼rme kÃƒÂ¼tÃƒÂ¼phanesi
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.1")      // Kotlin iÃƒÂ§in asenkron iÃ…Å¸lemler
    }
}

task<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
