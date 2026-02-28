# Device Flow Gateway

Gateway reativo construído com **Spring Boot 3** e **Spring Cloud Gateway** que implementa o fluxo de autenticação **OAuth 2.0 Device Authorization Grant** (RFC 8628) integrado ao **Keycloak**.

---

## Visão Geral

Este projeto atua como um **API Gateway** para dispositivos com capacidade limitada de entrada (smart TVs, IoT, CLIs, etc.), onde o usuário não consegue digitar credenciais diretamente no dispositivo. O gateway:

1. Solicita um **Device Code** ao Keycloak em nome do dispositivo.
2. Retorna ao dispositivo um **User Code** e uma **URL de verificação** para que o usuário autentique em outro aparelho (celular, computador).
3. Faz o **polling** do token assim que o usuário conclui a autenticação.
4. Roteia requisições autenticadas para o **Resource Server** downstream, injetando o token OAuth2.

---

## Arquitetura

```
Dispositivo (IoT/TV/CLI)
        |
        v
+-------------------------+
|   Device Flow Gateway   |  :8081
|  (Spring Cloud Gateway) |
|                         |
|  GET /device/code       |------> Keycloak :8080
|  GET /device/token      |------> Keycloak :8080
|                         |
|  GET /resource/**       |------> Resource Server :8082
+-------------------------+
```

### Fluxo de Autenticação (Device Authorization Grant)

```
Dispositivo          Gateway              Keycloak             Usuario (browser)
    |                   |                    |                       |
    |-- GET /device/code -->|                |                       |
    |                   |-- POST /auth/device -->|                   |
    |                   |<-- device_code, user_code, verification_uri --|
    |<-- device_code, user_code, verification_uri --|                |
    |                   |                    |                       |
    |  (exibe user_code ao usuario)          |                       |
    |                   |                    |<-- acessa verification_uri + user_code
    |                   |                    |<-- faz login e aprova |
    |                   |                    |                       |
    |-- GET /device/token?deviceCode=... -->|                        |
    |                   |-- POST /token (device_code grant) -->|     |
    |                   |<-- access_token, refresh_token ------|     |
    |<-- access_token, refresh_token --|                             |
    |                   |                    |                       |
    |-- GET /resource/... (com token) -->|   |                       |
    |                   |-- roteia para Resource Server :8082        |
```

---

## Tecnologias

| Tecnologia | Versão | Descrição |
|---|---|---|
| Java | 21 | Linguagem principal |
| Spring Boot | 3.5.4 | Framework base |
| Spring Cloud Gateway (WebFlux) | 2025.0.0 | API Gateway reativo |
| Spring Security OAuth2 Client | — | Integração OAuth2/OIDC |
| Project Reactor | — | Programação reativa (Mono/Flux) |
| Lombok | — | Redução de boilerplate |
| Keycloak | — | Identity Provider (externo) |

---

## Estrutura do Projeto

```
.
+-- .env                                        # Variaveis de ambiente (Docker)
+-- .env.local                                  # Variaveis de ambiente (execucao local)
+-- docker-compose.yml                          # Keycloak + Gateway via Docker
+-- keycloak/
|   +-- realm-export.json                       # Realm bootlabs pre-configurado
+-- src/
    +-- main/
        +-- java/com/bootlabs/demo/
        |   +-- DeviceFlowGatewayApplication.java   # Classe principal
        |   +-- config/
        |   |   +-- SecurityConfig.java             # Configuracao de seguranca WebFlux
        |   |   +-- CustomErrorAttributes.java      # Handler de erros customizado
        |   +-- web/
        |       +-- DeviceCodeController.java        # Endpoints do Device Flow
        +-- resources/
            +-- application.yaml                    # Configuracoes da aplicacao
```

---

## Endpoints

### `GET /device/code`

Solicita um Device Code ao Keycloak. Endpoint **público** (não requer autenticação).

**Resposta:**
```json
{
  "device_code": "Ag_EE...uAk",
  "user_code": "ABCD-1234",
  "verification_uri": "http://localhost:8080/realms/gmontinny/device",
  "verification_uri_complete": "http://localhost:8080/realms/gmontinny/device?user_code=ABCD-1234",
  "expires_in": 600,
  "interval": 5
}
```

| Campo | Descrição |
|---|---|
| `device_code` | Código usado pelo dispositivo para fazer polling do token |
| `user_code` | Código curto exibido ao usuário para digitar no browser |
| `verification_uri` | URL onde o usuário deve acessar para autenticar |
| `verification_uri_complete` | URL completa com o `user_code` já embutido |
| `expires_in` | Tempo de expiração em segundos |
| `interval` | Intervalo mínimo de polling em segundos |

---

### `GET /device/token?deviceCode={device_code}`

Troca o `device_code` por um token de acesso. Deve ser chamado após o usuário concluir a autenticação no browser. Endpoint **público**.

**Parâmetro:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `deviceCode` | `string` | O `device_code` recebido em `/device/code` |

**Resposta (sucesso):**
```json
{
  "access_token": "eyJhbGci...",
  "refresh_token": "eyJhbGci...",
  "expires_in": 300,
  "token_type": "Bearer"
}
```

**Erros possíveis:**
- `400 Bad Request` — usuário ainda não autenticou ou polling muito rápido
  ```json
  {
    "error": "authorization_pending",
    "error_description": "The authorization request is still pending"
  }
  ```
  ```json
  {
    "error": "slow_down",
    "error_description": "Polling too frequently"
  }
  ```
- `502 Bad Gateway` — erro interno no servidor de autorização

---

### `GET /resource/**`

Rota protegida que faz proxy para o Resource Server (`http://localhost:8082`). Requer autenticação. O prefixo `/resource` é removido antes do repasse.

**Exemplo:**
```
GET /resource/api/products  →  http://localhost:8082/api/products
```

---

## Configuração

### `application.yaml`

```yaml
server:
  port: 8081

keycloak-client:
  server-url: http://localhost:8080       # URL base do Keycloak
  realm: gmontinny                         # Nome do realm no Keycloak
  client-id: smart-device-client         # Client ID registrado no realm
  client-secret: <seu-client-secret>     # Secret do client (confidential)
  device-oauth-endpoint: ${keycloak-client.server-url}/realms/${keycloak-client.realm}/protocol/openid-connect/auth/device

spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: resource-server
              uri: ${RESOURCE_SERVER_URI:http://localhost:8082}
              predicates:
                - Path=/resource/**
              filters:
                - StripPrefix=1
```

### Variáveis de Ambiente

O projeto possui dois arquivos de configuração:

- **`.env`** — Para execução via Docker Compose (usa `http://keycloak:8080`)
- **`.env.local`** — Para execução local via Maven/IDE (usa `http://localhost:8080`)

| Variável | Docker (`.env`) | Local (`.env.local`) | Descrição |
|---|---|---|---|
| `SERVER_PORT` | `8081` | `8081` | Porta da aplicação |
| `KEYCLOAK_SERVER_URL` | `http://keycloak:8080` | `http://localhost:8080` | URL interna do Keycloak (comunicação entre containers) |
| `KEYCLOAK_PUBLIC_URL` | `http://localhost:8080` | `http://localhost:8080` | URL pública do Keycloak (acessível por dispositivos externos) |
| `KEYCLOAK_REALM` | `gmontinny` | `gmontinny` | Nome do realm |
| `KEYCLOAK_CLIENT_ID` | `smart-device-client` | `smart-device-client` | Client ID registrado no realm |
| `KEYCLOAK_CLIENT_SECRET` | `F1emNBw8wnXnSpYnEltdqJUspugUdl2t` | `F1emNBw8wnXnSpYnEltdqJUspugUdl2t` | Secret do client |
| `KEYCLOAK_ADMIN` | `admin` | `admin` | Usuário admin do Keycloak (Docker) |
| `KEYCLOAK_ADMIN_PASSWORD` | `admin` | `admin` | Senha admin do Keycloak (Docker) |
| `RESOURCE_SERVER_URI` | `http://localhost:8082` | `http://localhost:8082` | URL do Resource Server downstream |

> **Importante:** 
> - `KEYCLOAK_SERVER_URL` usa `http://keycloak:8080` no Docker para comunicação interna entre containers
> - `KEYCLOAK_PUBLIC_URL` usa `http://localhost:8080` para que dispositivos externos (celular, TV) possam acessar o Keycloak
> - Se estiver acessando de outro dispositivo na rede, altere `KEYCLOAK_PUBLIC_URL` para o IP da máquina (ex: `http://192.168.1.100:8080`)

> **Atenção:** Nunca comite o `.env` com credenciais reais em repositórios públicos. Adicione `.env` ao `.gitignore`.

---

## Configuração do Keycloak

O projeto inclui o arquivo `keycloak/realm-export.json` com o realm `gmontinny` pré-configurado, contendo:

- **Client** `smart-device-client` (confidential) com **OAuth 2.0 Device Authorization Grant** habilitado
- **Client Secret** já definido (`F1emNBw8wnXnSpYnEltdqJUspugUdl2t`)
- **Usuário de teste**: `device-user` / senha `device-user`
- **Access Token Lifespan**: 300s | **Device Code Lifespan**: 600s | **Polling Interval**: 5s

O realm é importado automaticamente ao subir o Keycloak via Docker Compose.

---

## Como Executar

### Pré-requisitos

- Java 21+
- Maven 3.8+
- Docker e Docker Compose

### Opção 1: Executar Tudo via Docker Compose (Recomendado)

```bash
docker compose up -d
```

Aguarde o Keycloak inicializar (cerca de 40s) e o gateway subir automaticamente.

**Serviços disponíveis:**
- Gateway: `http://localhost:8081`
- Keycloak Admin Console: `http://localhost:8080` (usuário: `admin` / senha: `admin`)

### Opção 2: Keycloak no Docker + Gateway Local

**1. Subir apenas o Keycloak:**
```bash
docker compose up -d keycloak
```

**2. Executar o Gateway localmente:**
```bash
# Carregar variáveis do .env.local
export $(cat .env.local | grep -v '#' | xargs)

# Executar com Maven
./mvnw spring-boot:run

# Ou via JAR
./mvnw clean package
java -jar target/device-flow-gateway-0.0.1-SNAPSHOT.jar
```

A aplicação estará disponível em: `http://localhost:8081`

---

## Exemplo de Uso Completo

### Passo 1: Solicitar o Device Code

```bash
curl http://localhost:8081/device/code
```

**Resposta:**
```json
{
  "device_code": "nZ4atmO25n38JxlTHAR-go_72VevTAJn0mTX9mo-ML4",
  "user_code": "IDPW-LFJN",
  "verification_uri": "http://192.168.15.4:8080/realms/gmontinny/device",
  "verification_uri_complete": "http://192.168.15.4:8080/realms/gmontinny/device?user_code=IDPW-LFJN",
  "expires_in": 600,
  "interval": 5
}
```

**Importante:** Guarde o `device_code` para usar no Passo 3.

---

### Passo 2: Autenticar no Browser/Celular

1. **Acesse a URL** `verification_uri_complete` no seu celular ou outro dispositivo:
   ```
   http://192.168.15.4:8080/realms/gmontinny/device?user_code=IDPW-LFJN
   ```

2. **Digite o User Code** quando solicitado:
   - O Keycloak pedirá para você digitar o código: `IDPW-LFJN`
   - Clique em **Submit**

3. **Faça Login** com as credenciais do usuário de teste:
   - **Usuário:** `device-user`
   - **Senha:** `device-user`

4. **Aprove a autorização** quando solicitado

---

### Passo 3: Obter o Token (Polling)

Após o usuário completar a autenticação no browser, faça o polling do token usando o `device_code` do Passo 1:

```bash
curl "http://localhost:8081/device/token?deviceCode=nZ4atmO25n38JxlTHAR-go_72VevTAJn0mTX9mo-ML4"
```

**Resposta (sucesso):**
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "token_type": "Bearer"
}
```

**Resposta (usuário ainda não autenticou):**
```json
{
  "error": "authorization_pending",
  "error_description": "The authorization request is still pending"
}
```

> **Dica:** Continue fazendo polling a cada 5 segundos (conforme o `interval`) até receber o token ou expirar.

---

### Passo 4: Acessar Recurso Protegido

Use o `access_token` obtido para acessar recursos protegidos:

```bash
curl -H "Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..." \
     http://localhost:8081/resource/api/exemplo
```

---

## Segurança

- **CSRF** desabilitado (adequado para APIs REST/reativas sem sessão de browser).
- **CORS** configurado para aceitar qualquer origem (ajuste `allowedOriginPatterns` para produção).
- Endpoints `/device/**` e `/actuator/health` são **públicos**.
- Todos os demais endpoints exigem **autenticação OAuth2**.
- Credenciais do client são transmitidas via **HTTP Basic Auth** nas chamadas ao Keycloak.

---

## Licença

Este projeto é um projeto de demonstração (*demo*) e não possui licença definida.
