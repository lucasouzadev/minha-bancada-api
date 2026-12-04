# syntax=docker/dockerfile:1

# 1) build: compila e empacota o jar (os testes rodam no CI, não aqui)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && cp target/*.jar /src/app.jar

# 2) execução: só o JRE e a aplicação, rodando sem root
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app

# Partida rápida no plano grátis do Render (CPU bem pequena): sem isto a API levava ~2 min para subir.
# - o jar é extraído (bibliotecas em lib/) e uma rodada de treino grava o mapa de classes (CDS) em app.jsa;
#   na partida de verdade a JVM carrega as classes prontas desse arquivo em vez de ler e verificar uma a uma.
# - TieredStopAtLevel=1 deixa só o compilador rápido do JIT, que disputa muito menos CPU na partida.
# - o Hibernate não consulta o banco na partida nem confere o esquema (JPA_DDL_AUTO, JPA_DB_METADATA):
#   o Flyway continua validando as migrações, e os testes continuam com ddl-auto=validate.
# O treino só sobe o contexto do Spring e sai (spring.context.exit=onRefresh), sem banco:
# Flyway desligado e o Hibernate sem consultar o Postgres. Medido num núcleo: 13 s -> 4 s.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError" \
    PORT=8080 \
    JPA_DDL_AUTO=none \
    JPA_DB_METADATA=false
COPY --from=build /src/app.jar /tmp/app.jar
RUN java -Djarmode=tools -jar /tmp/app.jar extract --destination /app && rm /tmp/app.jar \
 && java $JAVA_OPTS -XX:ArchiveClassesAtExit=/app/app.jsa -Xlog:cds=error -Xlog:cds+dynamic=error \
      -Dspring.context.exit=onRefresh -Dapp.prices.cron=- \
      -Dspring.datasource.url=jdbc:postgresql://127.0.0.1:9/treino \
      -Dspring.flyway.enabled=false \
      -jar /app/app.jar \
 && test -s /app/app.jsa
USER app

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -XX:SharedArchiveFile=/app/app.jsa -jar /app/app.jar"]
