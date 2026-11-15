FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY auth-service/.mvn/ auth-service/.mvn/
COPY auth-service/mvnw auth-service/pom.xml auth-service/

WORKDIR /workspace/auth-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-auth-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY auth-service/src/ src/
RUN --mount=type=cache,id=m2-auth-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

COPY --from=build /workspace/auth-service/target/*.jar app.jar

RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8081

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]