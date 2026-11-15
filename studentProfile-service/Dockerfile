FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY studentProfile-service/.mvn/ studentProfile-service/.mvn/
COPY studentProfile-service/mvnw studentProfile-service/pom.xml studentProfile-service/

WORKDIR /workspace/studentProfile-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-studentProfile-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY studentProfile-service/src/ src/
RUN --mount=type=cache,id=m2-studentProfile-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/studentProfile-service/target/*.jar app.jar

EXPOSE 8091

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]