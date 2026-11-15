FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY notification-service/.mvn/ notification-service/.mvn/
COPY notification-service/mvnw notification-service/pom.xml notification-service/
WORKDIR /workspace/notification-service
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-notification-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline
COPY notification-service/src/ src/
RUN --mount=type=cache,id=m2-notification-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/notification-service/target/notification-service-*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]