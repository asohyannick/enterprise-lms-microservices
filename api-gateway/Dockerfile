FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY api-gateway/.mvn/ api-gateway/.mvn/
COPY api-gateway/mvnw api-gateway/pom.xml api-gateway/

WORKDIR /workspace/api-gateway

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-api-gateway,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY api-gateway/src/ src/
RUN --mount=type=cache,id=m2-api-gateway,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/api-gateway/target/api-gateway-*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]