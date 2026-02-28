# ─── Stage 1: Build ───────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copia os arquivos de build primeiro para aproveitar o cache de camadas
COPY mvnw pom.xml ./
COPY .mvn .mvn

# Baixa as dependências sem compilar o código-fonte
RUN ./mvnw dependency:go-offline -q

# Copia o código-fonte e empacota a aplicação
COPY src ./src
RUN ./mvnw package -DskipTests -q

# ─── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Cria usuário não-root para segurança
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copia apenas o JAR gerado no estágio de build
COPY --from=builder /app/target/device-flow-gateway-*.jar app.jar

RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
