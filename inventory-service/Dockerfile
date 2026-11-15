FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY inventory-service/.mvn/ inventory-service/.mvn/
COPY inventory-service/mvnw inventory-service/pom.xml inventory-service/
WORKDIR /workspace/inventory-service
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-inventory-service,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline
COPY inventory-service/src/ src/
RUN --mount=type=cache,id=m2-inventory-service,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true


FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/inventory-service/target/inventory-service-*.jar app.jar

EXPOSE 8087

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]