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
    implementation("com.graphhopper:graphhopper-map-matching:8.0")
    implementation("com.opencsv:opencsv:5.8")
    implementation("org.locationtech.jts:jts-core:1.19.0")
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("org.slf4j:slf4j-simple:2.0.9")

    testImplementation(platform("org.junit:junit-bom:5.9.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

gradle.taskGraph.whenReady {
    val task = this.allTasks.find { it.name.endsWith(".main()") } as? JavaExec
    task?.let {
        it.setExecutable(it.javaLauncher.get().executablePath.asFile.absolutePath)
    }
}

tasks.withType<Jar> {
        duplicatesStrategy = DuplicatesStrategy.WARN
        from({
            configurations.runtimeClasspath.get().filter { it.name.endsWith("jar") }.map { zipTree(it) }
        }).exclude("META-INF/*.RSA", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/LICENSE.txt")
}

tasks.test {
    useJUnitPlatform()
    minHeapSize = "1g"
    maxHeapSize = "8g"
}