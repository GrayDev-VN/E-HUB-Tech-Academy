FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradle gradle
COPY gradlew settings.gradle build.gradle ./
COPY src/main ./src/main
RUN sed -i 's/\r$//' gradlew && sh gradlew --no-daemon bootJar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/build/libs/*.jar /app/ehub.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/ehub.jar"]
