FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY admission-service/.mvn/ admission-service/.mvn/
COPY admission-service/mvnw admission-service/pom.xml admission-service/

WORKDIR /workspace/admission-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-admission-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY admission-service/src/ src/
RUN --mount=type=cache,id=m2-admission-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/admission-service/target/admission-service-*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]