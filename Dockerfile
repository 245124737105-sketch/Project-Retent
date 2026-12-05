# Stage 1: Build Angular frontend
FROM node:22-alpine AS client-build
WORKDIR /app/client
COPY client/package*.json ./
RUN npm ci
COPY client/ ./
RUN npm run build -- --configuration=production

# Stage 2: Build Spring Boot backend with bundled frontend
FROM eclipse-temurin:17-jdk AS server-build
WORKDIR /app/server
COPY server/ ./
COPY --from=client-build /app/client/dist/client/browser/ ./src/main/resources/static/
RUN chmod +x mvnw && ./mvnw clean package -DskipTests

# Stage 3: Minimal production runtime
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=server-build /app/server/target/*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
