FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /build

COPY pom.xml .
COPY TransactionService/pom.xml TransactionService/pom.xml
COPY TransactionService/src TransactionService/src
COPY TransactionService/.mvn TransactionService/.mvn
COPY TransactionService/mvnw TransactionService/mvnw

RUN chmod +x TransactionService/mvnw && \
    cd TransactionService && \
    ./mvnw package -DskipTests --no-transfer-progress


FROM eclipse-temurin:17-jre-jammy

RUN groupadd -r banking && useradd -r -g banking -u 1001 banking

WORKDIR /app

COPY --from=builder /build/TransactionService/target/*.jar app.jar

RUN chown banking:banking app.jar

USER banking

EXPOSE 8083

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Dspring.profiles.active=prod","-jar","app.jar"]