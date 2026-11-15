FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY staffProfile-service/.mvn/ staffProfile-service/.mvn/
COPY staffProfile-service/mvnw staffProfile-service/pom.xml staffProfile-service/

WORKDIR /workspace/staffProfile-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-staffProfile-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY staffProfile-service/src/ src/
RUN --mount=type=cache,id=m2-staffProfile-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true
# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/staffProfile-service/target/*.jar app.jar

EXPOSE 8090

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]