FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY attendance-service/.mvn/ attendance-service/.mvn/
COPY attendance-service/mvnw attendance-service/pom.xml attendance-service/

WORKDIR /workspace/attendance-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-attendance-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY attendance-service/src/ src/
RUN --mount=type=cache,id=m2-attendance-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

# ✅ path matches the build stage WORKDIR
COPY --from=build /workspace/attendance-service/target/attendance-service-*.jar app.jar

EXPOSE 8092

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]