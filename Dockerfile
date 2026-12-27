# 1. Build the React page.
FROM node:24-alpine AS frontend
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
ENV VITE_ONLINE_DEMO=true
RUN npm run build

# 2. Build the Spring Boot jar, with the React page inside it.
FROM eclipse-temurin:25-jdk AS backend
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
COPY --from=frontend /app/dist src/main/resources/static
RUN ./mvnw -B -q package -DskipTests \
 && cp target/policy-assistant-*.jar app.jar \
 && java -Djarmode=tools -jar app.jar extract --destination extracted

# 3. Run it, with only a Java runtime.
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --no-create-home app
COPY --from=backend /app/extracted ./

# Sized for 512 MB in total. The heap is only one part: classes, compiled code and threads
# also need room. SerialGC and C1-only compiling use less memory and suit a tiny CPU share.
ENV JAVA_TOOL_OPTIONS="-Xmx192m -Xss512k -XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=48m -XX:MaxDirectMemorySize=16m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
ENV SPRING_PROFILES_ACTIVE=cloud

# Practice start: Java saves its loaded classes to a cache, so real starts are faster.
# It stops before any network call, so the key here is only a placeholder.
RUN GEMINI_API_KEY=placeholder java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar

USER app
EXPOSE 10000
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]
