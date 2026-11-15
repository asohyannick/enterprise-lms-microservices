FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY course-service/.mvn/ course-service/.mvn/
COPY course-service/mvnw course-service/pom.xml course-service/

WORKDIR /workspace/course-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-course-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY course-service/src/ src/
RUN --mount=type=cache,id=m2-course-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

# ---------- Runtime stage ----------
FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/course-service/target/course-service-*.jar app.jar

EXPOSE 8083

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]