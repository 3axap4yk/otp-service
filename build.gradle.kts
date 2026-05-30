plugins {
    java
    application
}

group = "com.otp"
version = "1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

application {
    mainClass.set("com.otp.App")
}

repositories {
    mavenCentral()
}

dependencies {
    // PostgreSQL JDBC
    implementation("org.postgresql:postgresql:42.7.1")

    // HikariCP - пул соединений
    implementation("com.zaxxer:HikariCP:5.1.0")

    // JWT
    implementation("io.jsonwebtoken:jjwt-api:0.11.5")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.11.5")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.11.5")

    // BCrypt для паролей
    implementation("org.mindrot:jbcrypt:0.4")

    // Email (Jakarta Mail)
    implementation("org.eclipse.angus:angus-mail:2.0.5")

    // Чтение .env
    implementation("io.github.cdimascio:dotenv-java:3.0.0")

    // Логирование
    implementation("org.slf4j:slf4j-simple:2.0.9")

    // JSON (для ответов API)
    implementation("com.google.code.gson:gson:2.10.1")

    // Тесты (оставляем твои)
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}