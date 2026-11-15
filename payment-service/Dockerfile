FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY payment-service/.mvn/ payment-service/.mvn/
COPY payment-service/mvnw payment-service/pom.xml payment-service/

WORKDIR /workspace/payment-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-payment-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline


COPY payment-service/src/ src/
RUN --mount=type=cache,id=m2-payment-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/payment-service/target/payment-service-*.jar app.jar

EXPOSE 8085

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]