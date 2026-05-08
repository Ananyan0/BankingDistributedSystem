FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /build

COPY pom.xml .
COPY UserService/pom.xml UserService/pom.xml
COPY UserService/src UserService/src
COPY UserService/.mvn UserService/.mvn
COPY UserService/mvnw UserService/mvnw

RUN chmod +x UserService/mvnw && \
    cd UserService && \
    ./mvnw package -DskipTests --no-transfer-progress


FROM eclipse-temurin:17-jre-jammy

RUN groupadd -r banking && useradd -r -g banking -u 1001 banking

WORKDIR /app

COPY --from=builder /build/UserService/target/*.jar app.jar

RUN chown banking:banking app.jar

USER banking

EXPOSE 8081

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Dspring.profiles.active=prod","-jar","app.jar"]