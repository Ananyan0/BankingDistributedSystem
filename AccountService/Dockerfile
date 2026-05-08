FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /build

COPY pom.xml .
COPY AccountService/pom.xml AccountService/pom.xml
COPY AccountService/src AccountService/src
COPY AccountService/.mvn AccountService/.mvn
COPY AccountService/mvnw AccountService/mvnw

RUN chmod +x AccountService/mvnw && \
    cd AccountService && \
    ./mvnw package -DskipTests --no-transfer-progress


FROM eclipse-temurin:17-jre-jammy

RUN groupadd -r banking && useradd -r -g banking -u 1001 banking

WORKDIR /app

COPY --from=builder /build/AccountService/target/*.jar app.jar

RUN chown banking:banking app.jar

USER banking

EXPOSE 8082

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Dspring.profiles.active=prod","-jar","app.jar"]
