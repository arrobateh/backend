# Build stage
ARG JAVA_VERSION=17
FROM eclipse-temurin:${JAVA_VERSION}-jdk AS build
WORKDIR /app

# Copy Maven wrapper and pom.xml first for better caching
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN sed -i 's/\r$//' mvnw
# Download dependencies (cached layer)
RUN ./mvnw dependency:go-offline -B

# Copy source code
COPY src src

# Build the application
RUN ./mvnw package -DskipTests -B

# Runtime stage
ARG JAVA_VERSION=17
FROM eclipse-temurin:${JAVA_VERSION}-jre
WORKDIR /app

# Copy the built JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Expose port
EXPOSE 4000

# Run the application (supports SPRING_PROFILES_ACTIVE env var)
ENTRYPOINT ["sh", "-c", "java -jar app.jar ${SPRING_PROFILES_ACTIVE:+--spring.profiles.active=$SPRING_PROFILES_ACTIVE}"]