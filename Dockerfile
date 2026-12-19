# ---------- Mərhələ 1: build ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
# Windows-da yazılmış gradlew-nin sətir sonlarını düzəlt
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

# Asılılıqlar ayrı layer-də keşlənir: kod dəyişəndə yenidən yüklənmir
RUN ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true

COPY src src
RUN ./gradlew --no-daemon bootJar -x test

# ---------- Mərhələ 2: işləmə ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --create-home spring
COPY --from=build /workspace/build/libs/app.jar app.jar
USER spring

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]