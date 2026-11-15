FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY ai-service/.mvn/ ai-service/.mvn/
COPY ai-service/mvnw ai-service/pom.xml ai-service/

WORKDIR /workspace/ai-service

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw


RUN --mount=type=cache,id=m2-admission-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline


COPY ai-service/src/ src/
RUN --mount=type=cache,id=m2-ai-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/ai-service/target/ai-service-*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]