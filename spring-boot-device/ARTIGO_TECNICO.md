# Implementação Completa do OAuth 2.0 Device Authorization Grant para Smart TVs

## Arquitetura Full-Stack com Flutter e Spring Boot

---

## 📋 Sumário

1. [Visão Geral](#visão-geral)
2. [Arquitetura da Solução](#arquitetura-da-solução)
3. [Backend: Spring Boot Device Flow Gateway](#backend-spring-boot-device-flow-gateway)
4. [Frontend: Flutter TV Device Flow](#frontend-flutter-tv-device-flow)
5. [Fluxo de Autenticação Completo](#fluxo-de-autenticação-completo)
6. [Tecnologias e Padrões](#tecnologias-e-padrões)
7. [Segurança e Boas Práticas](#segurança-e-boas-práticas)
8. [Conclusão](#conclusão)

---

## Visão Geral

Este artigo apresenta uma implementação completa e moderna do **OAuth 2.0 Device Authorization Grant (RFC 8628)** para dispositivos com entrada limitada, como Smart TVs, utilizando uma arquitetura full-stack com:

- **Backend**: Spring Boot 3 + Spring Cloud Gateway + Keycloak
- **Frontend**: Flutter (multiplataforma: Android TV, Web, iOS)
- **Identity Provider**: Keycloak 26.1.4

### Problema Resolvido

Dispositivos como Smart TVs, IoT e consoles de jogos possuem interfaces limitadas para entrada de texto, tornando impraticável a digitação de credenciais complexas. O Device Authorization Grant resolve isso permitindo que o usuário autentique em um dispositivo secundário (celular/computador) enquanto o dispositivo primário aguarda a autorização.

---

## Arquitetura da Solução

### Diagrama de Arquitetura Geral

```
┌─────────────────────────────────────────────────────────────────┐
│                        SMART TV (Flutter)                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │ Setup Screen │  │ Device Code  │  │ Auth Polling │          │
│  │   (UI/View)  │──│    Cubit     │──│    Cubit     │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
│         │                  │                  │                  │
│         └──────────────────┴──────────────────┘                  │
│                            │                                     │
│                     ┌──────▼──────┐                              │
│                     │ API Service │                              │
│                     │   (Dio)     │                              │
│                     └──────┬──────┘                              │
└────────────────────────────┼────────────────────────────────────┘
                             │ HTTP/REST
                             │
┌────────────────────────────▼────────────────────────────────────┐
│              DEVICE FLOW GATEWAY (Spring Boot)                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  DeviceCodeController                                     │  │
│  │  ┌─────────────────┐  ┌─────────────────┐                │  │
│  │  │ GET /device/code│  │GET /device/token│                │  │
│  │  └────────┬────────┘  └────────┬────────┘                │  │
│  └───────────┼──────────────────────┼───────────────────────┘  │
│              │                      │                           │
│  ┌───────────▼──────────────────────▼───────────────────────┐  │
│  │         Spring Security OAuth2 Client                     │  │
│  │  ┌──────────────────────────────────────────────────┐    │  │
│  │  │ ReactiveClientRegistrationRepository             │    │  │
│  │  └──────────────────────────────────────────────────┘    │  │
│  └───────────────────────────┬───────────────────────────────┘  │
└──────────────────────────────┼──────────────────────────────────┘
                               │ OAuth 2.0 Device Flow
                               │
┌──────────────────────────────▼──────────────────────────────────┐
│                    KEYCLOAK (Identity Provider)                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  Realm: bootlabs                                          │  │
│  │  ┌────────────────────────────────────────────────────┐  │  │
│  │  │ Client: smart-device-client (Confidential)         │  │  │
│  │  │ - Device Authorization Grant Enabled               │  │  │
│  │  │ - Client Secret: F1emNBw8...                       │  │  │
│  │  └────────────────────────────────────────────────────┘  │  │
│  │  ┌────────────────────────────────────────────────────┐  │  │
│  │  │ User: device-user / device-user                    │  │  │
│  │  └────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                               ▲
                               │ HTTPS (Browser)
                               │
┌──────────────────────────────┴──────────────────────────────────┐
│                    DISPOSITIVO SECUNDÁRIO                        │
│                    (Celular/Computador)                          │
│  1. Escaneia QR Code ou acessa URL                              │
│  2. Digita User Code                                             │
│  3. Faz Login (device-user/device-user)                         │
│  4. Aprova autorização                                           │
└─────────────────────────────────────────────────────────────────┘
```

---

## Backend: Spring Boot Device Flow Gateway

### Tecnologias Utilizadas

| Tecnologia | Versão | Propósito |
|------------|--------|-----------|
| Java | 21 | Linguagem base com recursos modernos (Records, Pattern Matching) |
| Spring Boot | 3.5.4 | Framework principal |
| Spring Cloud Gateway | 2025.0.0 | API Gateway reativo com WebFlux |
| Spring Security OAuth2 Client | 6.5.2 | Integração OAuth2/OIDC |
| Project Reactor | 3.7.8 | Programação reativa (Mono/Flux) |
| Keycloak | 26.1.4 | Identity Provider |

### Arquitetura do Backend

#### 1. DeviceCodeController

Controlador REST responsável pelos endpoints do Device Flow:

```java
@RestController
@RequestMapping("/device")
public class DeviceCodeController {
    
    private final WebClient webClient;
    private final ReactiveClientRegistrationRepository clientRegistrationRepository;
    private final String keycloakPublicUrl;
    
    @GetMapping("/code")
    public Mono<DeviceCodeResponse> getDeviceCode() {
        // 1. Busca configuração do client OAuth2
        // 2. Faz requisição ao Keycloak para obter device_code
        // 3. Substitui URLs internas por URLs públicas
        // 4. Retorna resposta ao dispositivo
    }
    
    @GetMapping("/token")
    public Mono<TokenResponse> getToken(@RequestParam String deviceCode) {
        // 1. Faz polling ao Keycloak com device_code
        // 2. Trata erros (authorization_pending, slow_down)
        // 3. Retorna access_token quando disponível
    }
}
```

**Principais Características:**

- **Programação Reativa**: Uso de `Mono` e `Flux` para operações não-bloqueantes
- **Tratamento de Erros Customizado**: `CustomErrorAttributes` para retornar erros do Keycloak no formato adequado
- **Separação de URLs**: `KEYCLOAK_SERVER_URL` (interna) vs `KEYCLOAK_PUBLIC_URL` (externa)

#### 2. SecurityConfig

Configuração de segurança WebFlux:

```java
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {
    
    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers("/device/**", "/actuator/health").permitAll()
                .anyExchange().authenticated()
            )
            .oauth2Client(Customizer.withDefaults())
            .build();
    }
}
```

**Características de Segurança:**

- Endpoints `/device/**` públicos (necessário para o fluxo)
- CORS configurado para aceitar requisições de diferentes origens
- OAuth2 Client configurado para comunicação com Keycloak
- CSRF desabilitado (adequado para APIs REST)

#### 3. Configuração de Variáveis de Ambiente

**`.env` (Docker):**
```env
KEYCLOAK_SERVER_URL=http://keycloak:8080      # Comunicação interna
KEYCLOAK_PUBLIC_URL=http://192.168.15.4:8080  # Acesso externo
```

**`.env.local` (Desenvolvimento local):**
```env
KEYCLOAK_SERVER_URL=http://localhost:8080
KEYCLOAK_PUBLIC_URL=http://localhost:8080
```

Esta separação permite que:
- O Gateway se comunique com Keycloak via rede Docker interna
- Dispositivos externos acessem Keycloak via IP da rede local

#### 4. Tratamento de Erros

`CustomErrorAttributes` intercepta exceções e formata respostas de erro:

```java
@Component
public class CustomErrorAttributes extends DefaultErrorAttributes {
    
    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, 
                                                   ErrorAttributeOptions options) {
        // Extrai mensagens de erro do Keycloak
        // Retorna JSON formatado com error e error_description
    }
}
```

**Exemplo de Resposta de Erro:**
```json
{
  "timestamp": "2026-02-28T15:37:02.712+00:00",
  "path": "/device/token",
  "status": 400,
  "error": "authorization_pending",
  "error_description": "The authorization request is still pending"
}
```

---

## Frontend: Flutter TV Device Flow

### Tecnologias Utilizadas

| Tecnologia | Versão | Propósito |
|------------|--------|-----------|
| Flutter | 3.24.0+ | Framework UI multiplataforma |
| Dart | 3.5.0+ | Linguagem de programação |
| flutter_bloc | 9.1.1 | Gerenciamento de estado reativo |
| dio | 5.9.0 | Cliente HTTP |
| get_it | 8.2.0 | Injeção de dependências |
| qr_flutter | 4.1.0 | Geração de QR Codes |
| flutter_screenutil | 5.9.3 | Responsividade para TV |

### Arquitetura do Frontend

#### Arquitetura em Camadas

```
┌─────────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │SetupScreen   │  │ HomeScreen   │  │SplashScreen  │      │
│  │(QR + Code)   │  │  (Welcome)   │  │  (Loading)   │      │
│  └──────┬───────┘  └──────────────┘  └──────────────┘      │
└─────────┼──────────────────────────────────────────────────┘
          │ BlocBuilder/BlocListener
┌─────────▼──────────────────────────────────────────────────┐
│                  BUSINESS LOGIC LAYER                       │
│  ┌──────────────────┐         ┌──────────────────┐         │
│  │DeviceCodeCubit   │         │   AuthCubit      │         │
│  │- requestCode()   │         │- startPolling()  │         │
│  │- emit states     │         │- emit states     │         │
│  └────────┬─────────┘         └────────┬─────────┘         │
└───────────┼──────────────────────────────┼─────────────────┘
            │                              │
┌───────────▼──────────────────────────────▼─────────────────┐
│                      DATA LAYER                             │
│  ┌──────────────────────────────────────────────────────┐  │
│  │              ApiService (Dio)                        │  │
│  │  - get(endpoint)                                     │  │
│  │  - post(endpoint, data)                              │  │
│  └────────────────────┬─────────────────────────────────┘  │
└───────────────────────┼─────────────────────────────────────┘
                        │ HTTP/REST
┌───────────────────────▼─────────────────────────────────────┐
│              Device Flow Gateway (Backend)                  │
└─────────────────────────────────────────────────────────────┘
```

#### 1. Camada de Apresentação (Views)

**SetupScreen**: Tela principal do fluxo de autenticação

```dart
class SetupScreen extends StatefulWidget {
  @override
  Widget build(BuildContext context) {
    return MultiBlocProvider(
      providers: [
        BlocProvider(create: (_) => locator.get<DeviceCodeCubit>()),
        BlocProvider(create: (_) => locator.get<AuthCubit>()),
      ],
      child: MultiBlocListener(
        listeners: [
          // Listener 1: Quando device code é carregado, inicia polling
          BlocListener<DeviceCodeCubit, DeviceCodeState>(
            listener: (context, state) {
              if (state is DeviceCodeLoaded) {
                context.read<AuthCubit>()
                  .startTokenPolling(state.response.deviceCode);
              }
            },
          ),
          // Listener 2: Quando token é recebido, navega para home
          BlocListener<AuthCubit, AuthState>(
            listener: (context, state) {
              if (state is AuthLoaded) {
                Navigator.pushReplacementNamed(context, RouteConstants.home);
              }
            },
          ),
        ],
        child: _buildUI(),
      ),
    );
  }
}
```

**Interface do Usuário:**

- **QR Code**: Gerado com `qr_flutter` contendo a URL completa
- **User Code**: Exibido em destaque (ex: `IDPW-LFJN`)
- **Instruções**: Passo a passo para autenticação
- **Loading Indicator**: Mostra que está aguardando autenticação

#### 2. Camada de Lógica de Negócio (Cubits)

**DeviceCodeCubit**: Gerencia solicitação do device code

```dart
class DeviceCodeCubit extends Cubit<DeviceCodeState> {
  final ApiService apiService;
  
  DeviceCodeCubit({required this.apiService}) 
    : super(DeviceCodeInitial());
  
  Future<void> requestDeviceCode() async {
    try {
      emit(DeviceCodeLoading());
      final response = await apiService.get(endPoint: '/device/code');
      final deviceCodeResponse = DeviceCodeResponse.fromJson(response.data);
      emit(DeviceCodeLoaded(response: deviceCodeResponse));
    } catch (error) {
      emit(DeviceCodeError(errorResponse: error.toString()));
    }
  }
}
```

**AuthCubit**: Gerencia polling do token

```dart
class AuthCubit extends Cubit<AuthState> {
  final ApiService apiService;
  Timer? _pollingTimer;
  
  Future<void> startTokenPolling(String deviceCode) async {
    _pollingTimer = Timer.periodic(Duration(seconds: 5), (_) async {
      try {
        final response = await apiService.get(
          endPoint: '/device/token',
          params: {'deviceCode': deviceCode},
        );
        
        // Token recebido com sucesso
        final tokenResponse = TokenResponse.fromJson(response.data);
        _pollingTimer?.cancel();
        emit(AuthLoaded(token: tokenResponse));
        
      } catch (error) {
        // Continua polling se authorization_pending
        if (error.toString().contains('authorization_pending')) {
          return; // Continua aguardando
        }
        // Outros erros cancelam o polling
        _pollingTimer?.cancel();
        emit(AuthError(errorResponse: error.toString()));
      }
    });
  }
}
```

**Estados Gerenciados:**

```dart
// DeviceCodeState
abstract class DeviceCodeState extends Equatable {}
class DeviceCodeInitial extends DeviceCodeState {}
class DeviceCodeLoading extends DeviceCodeState {}
class DeviceCodeLoaded extends DeviceCodeState {
  final DeviceCodeResponse response;
}
class DeviceCodeError extends DeviceCodeState {
  final String errorResponse;
}

// AuthState
abstract class AuthState extends Equatable {}
class AuthInitial extends AuthState {}
class AuthLoading extends AuthState {}
class AuthLoaded extends AuthState {
  final TokenResponse token;
}
class AuthError extends AuthState {
  final String errorResponse;
}
```

#### 3. Camada de Dados

**ApiService**: Abstração para chamadas HTTP

```dart
class ApiService {
  final Dio _dio;
  
  ApiService(this._dio);
  
  Future<Response> get({
    required String endPoint,
    dynamic params,
  }) async {
    return await _dio.get(
      '${ApiConstants.baseUrl}$endPoint',
      queryParameters: params,
    );
  }
  
  Future<Response> post({
    required String endPoint,
    dynamic data,
  }) async {
    return await _dio.post(
      '${ApiConstants.baseUrl}$endPoint',
      data: data,
    );
  }
}
```

**Models**: Representação de dados

```dart
class DeviceCodeResponse {
  final String deviceCode;
  final String userCode;
  final String verificationUri;
  final String verificationUriComplete;
  final int expiresIn;
  final int interval;
  
  factory DeviceCodeResponse.fromJson(Map<String, dynamic> json) {
    return DeviceCodeResponse(
      deviceCode: json['device_code'],
      userCode: json['user_code'],
      verificationUri: json['verification_uri'],
      verificationUriComplete: json['verification_uri_complete'],
      expiresIn: json['expires_in'],
      interval: json['interval'] ?? 5,
    );
  }
}
```

#### 4. Injeção de Dependências

**Locator Service** (get_it):

```dart
final locator = GetIt.instance;

void setupLocator() {
  // Dio
  locator.registerLazySingleton<Dio>(() => DioFactory.create());
  
  // ApiService
  locator.registerLazySingleton<ApiService>(
    () => ApiService(locator.get<Dio>())
  );
  
  // Cubits
  locator.registerFactory<DeviceCodeCubit>(
    () => DeviceCodeCubit(apiService: locator.get<ApiService>())
  );
  
  locator.registerFactory<AuthCubit>(
    () => AuthCubit(apiService: locator.get<ApiService>())
  );
}
```

---

## Fluxo de Autenticação Completo

### Sequência Detalhada

```
┌─────────┐     ┌─────────┐     ┌─────────┐     ┌─────────┐     ┌─────────┐
│Smart TV │     │ Flutter │     │ Gateway │     │Keycloak │     │ Celular │
└────┬────┘     └────┬────┘     └────┬────┘     └────┬────┘     └────┬────┘
     │               │               │               │               │
     │ 1. Abre App   │               │               │               │
     ├──────────────>│               │               │               │
     │               │               │               │               │
     │               │ 2. GET /device/code           │               │
     │               ├──────────────>│               │               │
     │               │               │ 3. POST /auth/device          │
     │               │               ├──────────────>│               │
     │               │               │               │               │
     │               │               │ 4. device_code, user_code     │
     │               │               │<──────────────┤               │
     │               │ 5. DeviceCodeResponse         │               │
     │               │<──────────────┤               │               │
     │               │               │               │               │
     │ 6. Exibe QR + User Code       │               │               │
     │<──────────────┤               │               │               │
     │               │               │               │               │
     │               │ 7. Inicia Polling (5s)        │               │
     │               ├──────────────>│               │               │
     │               │               │ 8. POST /token (pending)      │
     │               │               ├──────────────>│               │
     │               │               │ 9. authorization_pending      │
     │               │               │<──────────────┤               │
     │               │ 10. Continua aguardando       │               │
     │               │<──────────────┤               │               │
     │               │               │               │               │
     │               │               │               │ 11. Escaneia QR
     │               │               │               │<──────────────┤
     │               │               │               │               │
     │               │               │               │ 12. Digita Code
     │               │               │               │<──────────────┤
     │               │               │               │               │
     │               │               │               │ 13. Login
     │               │               │               │<──────────────┤
     │               │               │               │               │
     │               │               │               │ 14. Aprova
     │               │               │               │<──────────────┤
     │               │               │               │               │
     │               │ 15. Polling (5s)              │               │
     │               ├──────────────>│               │               │
     │               │               │ 16. POST /token               │
     │               │               ├──────────────>│               │
     │               │               │ 17. access_token + refresh    │
     │               │               │<──────────────┤               │
     │               │ 18. TokenResponse             │               │
     │               │<──────────────┤               │               │
     │               │               │               │               │
     │ 19. Navega para Home          │               │               │
     │<──────────────┤               │               │               │
     │               │               │               │               │
```

### Detalhamento dos Passos

1. **Inicialização**: TV abre o app Flutter
2. **Solicitação de Código**: Flutter chama `GET /device/code`
3. **Gateway → Keycloak**: Gateway solicita device code ao Keycloak
4. **Resposta do Keycloak**: Retorna `device_code`, `user_code`, `verification_uri`
5. **Gateway → Flutter**: Gateway substitui URLs internas por públicas e retorna
6. **Exibição na TV**: Flutter exibe QR Code e User Code na tela
7. **Início do Polling**: Flutter inicia polling a cada 5 segundos
8-10. **Polling Pendente**: Gateway consulta Keycloak, recebe `authorization_pending`
11. **Usuário Escaneia**: Celular escaneia QR Code ou acessa URL
12. **Digitação do Código**: Usuário digita o User Code no Keycloak
13. **Login**: Usuário faz login com credenciais
14. **Aprovação**: Usuário aprova a autorização
15-17. **Polling Bem-sucedido**: Próximo polling retorna `access_token`
18. **Token Recebido**: Flutter recebe o token
19. **Navegação**: App navega para tela principal

---

## Tecnologias e Padrões

### Padrões de Arquitetura

#### Backend

1. **API Gateway Pattern**: Spring Cloud Gateway atua como ponto único de entrada
2. **Reactive Programming**: WebFlux + Project Reactor para operações não-bloqueantes
3. **OAuth 2.0 Device Flow**: RFC 8628 implementado corretamente
4. **Separation of Concerns**: Controllers, Services, Configuration separados
5. **Environment-based Configuration**: Variáveis de ambiente para diferentes ambientes

#### Frontend

1. **Layered Architecture**: Presentation → Business Logic → Data
2. **BLoC Pattern**: Gerenciamento de estado reativo e previsível
3. **Dependency Injection**: get_it para desacoplamento
4. **Repository Pattern**: Abstração da camada de dados
5. **Reactive UI**: BlocBuilder e BlocListener para UI reativa

### Comunicação

- **REST API**: Comunicação HTTP entre Flutter e Gateway
- **OAuth 2.0**: Protocolo padrão de autorização
- **JSON**: Formato de troca de dados
- **WebClient (Reactive)**: Cliente HTTP não-bloqueante no backend
- **Dio**: Cliente HTTP robusto no frontend

---

## Segurança e Boas Práticas

### Backend

1. **Separação de URLs**: URLs internas vs públicas para segurança de rede
2. **Client Credentials**: Autenticação via Basic Auth com Keycloak
3. **CORS Configurado**: Permite requisições de origens específicas
4. **Endpoints Públicos Limitados**: Apenas `/device/**` é público
5. **Tratamento de Erros**: Mensagens de erro claras sem expor detalhes internos
6. **Variáveis de Ambiente**: Credenciais nunca hardcoded
7. **Docker Compose**: Isolamento de serviços em rede interna

### Frontend

1. **Environment Variables**: URL da API configurável via `.env`
2. **Error Handling**: Tratamento adequado de erros de rede
3. **State Management**: Estados bem definidos (Loading, Success, Error)
4. **Token Storage**: (Implementar SecureStorage para produção)
5. **Timeout Configuration**: Dio configurado com timeouts adequados
6. **Logging**: pretty_dio_logger para debug (desabilitar em produção)

### Keycloak

1. **Realm Isolado**: Realm `bootlabs` dedicado
2. **Client Confidential**: Client secret protegido
3. **Token Lifespan**: Access token com 5 minutos de validade
4. **Device Code Lifespan**: 10 minutos para completar autenticação
5. **Polling Interval**: 5 segundos para evitar sobrecarga

---

## Conclusão

Esta implementação demonstra uma solução completa e moderna para autenticação em dispositivos com entrada limitada, utilizando:

- **Backend robusto** com Spring Boot 3 e programação reativa
- **Frontend multiplataforma** com Flutter e arquitetura em camadas
- **Segurança** através de OAuth 2.0 e Keycloak
- **Boas práticas** de desenvolvimento e arquitetura

### Benefícios da Solução

1. **Experiência do Usuário**: Autenticação simples via QR Code ou código curto
2. **Segurança**: Protocolo OAuth 2.0 padrão da indústria
3. **Escalabilidade**: Arquitetura reativa e desacoplada
4. **Manutenibilidade**: Código limpo e bem estruturado
5. **Multiplataforma**: Flutter permite deploy em Android TV, Web, iOS

### Casos de Uso

- Smart TVs
- Dispositivos IoT
- Consoles de jogos
- Aplicações de streaming
- Dispositivos embarcados
- Kiosks e totens

### Próximos Passos

1. Implementar refresh token automático
2. Adicionar persistência segura de tokens (SecureStorage)
3. Implementar logout e revogação de tokens
4. Adicionar testes unitários e de integração
5. Configurar CI/CD para deploy automatizado
6. Implementar monitoramento e observabilidade

---

**Repositórios:**
- Backend: `spring-boot-device`
- Frontend: `tv_device_flow`

**Autor:** Bootlabs Demo Project  
**Data:** Fevereiro 2026  
**Versão:** 1.0.0
