# Многостадийная сборка
# Стадия 1: Сборка
FROM gradle:jdk24 AS build
WORKDIR /app
COPY . .
RUN ./gradlew build -x test

# Стадия 2: Запуск
FROM openjdk:24-jre-slim
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]