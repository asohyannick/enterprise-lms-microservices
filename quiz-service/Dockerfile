FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY quiz-service/.mvn/ quiz-service/.mvn/
COPY quiz-service/mvnw quiz-service/pom.xml quiz-service/

WORKDIR /workspace/quiz-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-quiz-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY quiz-service/src/ src/
RUN --mount=type=cache,id=m2-quiz-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/quiz-service/target/quiz-service-*.jar app.jar

EXPOSE 8086

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]