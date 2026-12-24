# ---------- 1. build: Maven + JDK ----------
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# "sh ./mvnw" e não "./mvnw": no Git o arquivo não tem a permissão de execução, e no Linux (CI) daria erro
RUN sh ./mvnw -B -q dependency:go-offline    # camada das dependências, reaproveitada entre builds
COPY src src
RUN sh ./mvnw -B -q -DskipTests package      # os testes já rodaram no CI

# ---------- 2. produção: só o JRE e o .jar ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Não roda como root. A pasta "arquivos" é do usuário app, para o STORAGE_PROVIDER=local conseguir gravar
RUN addgroup -S app && adduser -S app -G app && mkdir arquivos && chown app:app arquivos
USER app

COPY --from=build /app/target/*.jar app.jar

# A JVM usa até 75% da memória do container (sem isso, ela usa só 25%)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0" \
    SPRING_PROFILES_ACTIVE=prod
EXPOSE 8082
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s \
  CMD wget -qO- "http://localhost:${SERVER_PORT:-8082}/actuator/health" || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
