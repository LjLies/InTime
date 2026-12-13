plugins {
    kotlin("jvm")
    application
}

dependencies { implementation(project(":intime")) }

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }
}
java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

application { mainClass.set("intime.cli.MainKt") }
