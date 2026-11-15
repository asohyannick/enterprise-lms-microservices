FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY review-service/.mvn/ review-service/.mvn/
COPY review-service/mvnw review-service/pom.xml review-service/
WORKDIR /workspace/review-service
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN --mount=type=cache,id=m2-review-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY review-service/src/ src/
RUN --mount=type=cache,id=m2-review-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/review-service/target/review-service-*.jar app.jar

EXPOSE 8089

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]