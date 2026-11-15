FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY config-server/.mvn/ config-server/.mvn/
COPY config-server/mvnw config-server/pom.xml config-server/

WORKDIR /workspace/config-server

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw


RUN --mount=type=cache,id=m2-config-server,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline


COPY config-server/src/ src/
RUN --mount=type=cache,id=m2-config-server,target=/root/.m2 \
    ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms
USER sms

WORKDIR /app

COPY --from=build /workspace/config-server/target/config-server-*.jar app.jar

EXPOSE 8888

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]