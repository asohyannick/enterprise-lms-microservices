FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY human-resource-service/.mvn/ human-resource-service/.mvn/
COPY human-resource-service/mvnw human-resource-service/pom.xml human-resource-service/
WORKDIR /workspace/human-resource-service
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-human-resource-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY human-resource-service/src/ src/
RUN --mount=type=cache,id=m2-human-resource-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/human-resource-service/target/human-resource-service-*.jar app.jar

EXPOSE 8088

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]