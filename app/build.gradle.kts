plugins {
    kotlin("jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

group = "com.schoolsystem"
version = "1.0.0"

repositories {
    google()
    mavenCentral()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.xerial:sqlite-jdbc:3.47.1.0")
    implementation("org.mindrot:jbcrypt:0.4")
    implementation("org.apache.poi:poi-ooxml:5.3.0")
    implementation("com.github.librepdf:openpdf:2.0.3")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.zxing:javase:3.5.3")
    testImplementation(kotlin("test"))
}

tasks.withType<JavaExec>().configureEach {
    workingDir = rootProject.projectDir
    systemProperty("schoolsystem.projectRoot", rootProject.projectDir.absolutePath)
}

tasks.register<JavaExec>("runAdmin") {
    group = "application"
    description = "Runs the License Admin GUI"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.schoolsystem.app.core.license.LicenseAdminAppKt")
}

tasks.register<Jar>("adminJar") {
    group = "build"
    description = "Creates a standalone runnable JAR for LicenseAdminApp"
    archiveClassifier.set("admin")
    manifest {
        attributes["Main-Class"] = "com.schoolsystem.app.core.license.LicenseAdminAppKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) }
    })
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}

tasks.register<Jar>("appJar") {
    group = "build"
    description = "Creates a standalone runnable JAR for SchoolSystem"
    archiveClassifier.set("app")
    manifest {
        attributes["Main-Class"] = "com.schoolsystem.app.MainKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) }
    })
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}

compose.desktop {
    application {
        mainClass = "com.schoolsystem.app.MainKt"
        nativeDistributions {
            appResourcesRootDir.set(project.file("src/main/resources"))
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "SchoolSystem"
            packageVersion = "1.0.0"
            description = "نظام إدارة المدرسة المتكامل"
            vendor = "SchoolSystem"
            modules("java.sql", "java.naming", "java.desktop", "java.management", "java.scripting", "java.instrument", "jdk.unsupported", "java.rmi")
            windows {
                iconFile.set(project.file("src/main/resources/images/app-icon.ico"))
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
}
