plugins {
    id("java")
}

group = "org.jhighway"
version = "1.0-SNAPSHOT"

repositories {
    maven {
        url=uri("https://repo.osgeo.org/repository/release")
    }
    mavenCentral()
}

dependencies {
    implementation("com.graphhopper:graphhopper-core:8.0")
    implementation("com.opencsv:opencsv:5.8")
    implementation("org.locationtech.jts:jts-core:1.19.0")
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("org.slf4j:slf4j-simple:2.0.9")

    implementation("org.geotools:gt-render:30.0")
    implementation("org.geotools:gt-swing:30.0")
    implementation("org.geotools:gt-shapefile:30.0")

    testImplementation(platform("org.junit:junit-bom:5.9.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "Main"
    }
}
gradle.taskGraph.whenReady {
    val task = this.allTasks.find { it.name.endsWith(".main()") } as? JavaExec // or whatever other method your Main class runs
    task?.let {
        it.setExecutable(it.javaLauncher.get().executablePath.asFile.absolutePath)
    }
}
tasks.test {
    useJUnitPlatform()
}