plugins {
    id("java")
}

group = "org.jhighway"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.graphhopper:graphhopper-core:8.0")
    implementation("com.opencsv:opencsv:5.8")
    implementation("org.locationtech.jts:jts-core:1.19.0")
    implementation("org.slf4j:slf4j-api:2.0.9")

    testImplementation(platform("org.junit:junit-bom:5.9.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}