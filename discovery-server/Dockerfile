FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /workspace

COPY pom.xml ./pom.xml

COPY discovery-server/.mvn/ discovery-server/.mvn/
COPY discovery-server/mvnw discovery-server/pom.xml discovery-server/

WORKDIR /workspace/discovery-server

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN --mount=type=cache,id=m2-discovery-server,target=/root/.m2 \
    ./mvnw -B -q dependency:go-offline

COPY discovery-server/src/ src/
RUN --mount=type=cache,id=m2-discovery-server,target=/root/.m2 \
     ./mvnw -B -q clean package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre-alpine AS runtime

RUN addgroup -S sms && adduser -S sms -G sms

WORKDIR /app

COPY --from=build /workspace/discovery-server/target/discovery-server-*.jar app.jar

USER sms

EXPOSE 8761

# Container support is on by default in modern JDKs; only the heap ratio is needed
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]