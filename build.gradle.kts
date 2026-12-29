plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

val pycharmPath = providers.gradleProperty("pycharmPath")
    .orElse("${System.getProperty("user.home")}/Applications/PyCharm.app")

dependencies {
    intellijPlatform {
        local(pycharmPath)
        pluginVerifier()
    }
    implementation("net.sf.extjwnl:extjwnl:2.0.5") {
        exclude(group = "org.slf4j") // the IDE provides it
    }
    implementation("net.sf.extjwnl:extjwnl-data-wn31:1.2")
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<JavaCompile> { options.release = 25 }

intellijPlatform {
    buildSearchableOptions = false
    pluginVerification {
        ides { local(pycharmPath.map(::file)) }
    }
    pluginConfiguration {
        ideaVersion { sinceBuild = "263" }
    }
}

tasks.jar {
    from(files("LICENSE", "THIRD_PARTY_NOTICES.txt")) { into("META-INF") }
}
