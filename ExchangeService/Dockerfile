FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /build

COPY pom.xml .
COPY ExchangeService/pom.xml ExchangeService/pom.xml
COPY ExchangeService/src ExchangeService/src
COPY ExchangeService/.mvn ExchangeService/.mvn
COPY ExchangeService/mvnw ExchangeService/mvnw

RUN chmod +x ExchangeService/mvnw && \
    cd ExchangeService && \
    ./mvnw package -DskipTests --no-transfer-progress


FROM eclipse-temurin:17-jre-jammy

RUN groupadd -r banking && useradd -r -g banking -u 1001 banking

WORKDIR /app

COPY --from=builder /build/ExchangeService/target/*.jar app.jar

RUN chown banking:banking app.jar

USER banking

EXPOSE 8084

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Dspring.profiles.active=prod","-jar","app.jar"]