# Imagen de la API para Render (reglas técnicas, «Hosting»). Se construye desde backend/:
#   docker build -t los-chicharros-api backend
# Primera etapa: compila el jar con Maven (sin tests: ya han pasado en la CI)
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw \
    && ./mvnw -B -ntp -q -DskipTests -Djacoco.skip=true package \
    && cp target/api-*.jar app.jar

# Segunda etapa: solo el JRE y el jar, con un usuario sin privilegios
FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build /build/app.jar app.jar
USER app
# 512 MB en el plan gratuito de Render: heap de unos 300 MB y el resto para metaspace, código y
# pilas. Si el consumo pasa del 80 % (unos 410 MB), se ajustan (reglas técnicas, «Hosting»)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:ReservedCodeCacheSize=64m -Xss512k"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
