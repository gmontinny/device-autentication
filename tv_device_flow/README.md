# TV Device Flow

Um aplicativo Flutter desenvolvido para fluxos de dispositivos de TV (Smart TV), utilizando padrões modernos de arquitetura e gerenciamento de estado para garantir escalabilidade e manutenibilidade.

## 🚀 Começando

Este projeto requer algumas configurações específicas para rodar corretamente no seu ambiente local.

### Pré-requisitos

*   **Flutter SDK:** v3.24.0 ou superior (Compatível com Dart SDK `^3.5.0`).
*   **Dart SDK:** `^3.5.0`.
*   **Android Studio** ou **VS Code** com as extensões de Flutter/Dart instaladas.
*   **Emulador de Android TV** ou um dispositivo físico conectado via ADB.

### 🔧 Instalação e Configuração

1.  **Clone o repositório:**
    ```bash
    git clone [url-do-repositorio]
    cd tv_device_flow
    ```

2.  **Crie o arquivo de ambiente:**
    Na raiz do projeto, crie um arquivo chamado `.env` e adicione a seguinte variável (substitua pelo IP da sua máquina local onde a API está rodando):
    ```env
    BASE_URL=http://192.168.15.4:8081
    ```

3.  **Instale as dependências:**
    No terminal, execute o comando:
    ```bash
    flutter pub get
    ```

4.  **Rode o aplicativo:**
    ```bash
    flutter run
    ```
    
---

## 🐳 Rodando com Docker (Desenvolvimento Web)

Para facilitar o desenvolvimento web e garantir um ambiente consistente, você pode usar o Docker.

### Pré-requisitos
*   **Docker** e **Docker Compose** instalados.

### Rodando o Container
1.  **Construa e inicie o container:**
    No terminal, na raiz do projeto, execute:
    ```bash
    docker-compose up --build
    ```
2.  **Acesse a aplicação:**
    Abra seu navegador e acesse `http://localhost:8000`.

O ambiente já está configurado com **hot-reload**, então qualquer alteração no código-fonte será refletida automaticamente no navegador.

---

## 🏗️ Arquitetura e Estrutura do Projeto

O projeto adota uma **arquitetura em camadas (Layered Architecture)**, separando as responsabilidades em Presentation, Business Logic e Data. Isso promove um código mais limpo, desacoplado e fácil de testar.

### Diagrama de Arquitetura

```
  [UI - Views] <--> [State Management - Cubit] <--> [Repository] <--> [Data Provider - API]
      |                      |                            |                   |
 (Presentation)     (Business Logic)                 (Data Logic)        (Data Source)
```

### Detalhamento das Camadas

A estrutura de pastas em `lib/` reflete essa arquitetura:

*   `lib/views/` **(Camada de Apresentação - UI)**
    *   **Responsabilidade:** Contém todos os widgets e telas da aplicação. É a camada responsável por exibir os dados e capturar as interações do usuário.
    *   **Funcionamento:** As telas (`screens`) são compostas por widgets menores e reutilizáveis. Elas escutam as mudanças de estado emitidas pelos Cubits e se reconstroem para refletir o estado atual da aplicação.

*   `lib/cubit/` **(Camada de Lógica de Negócio - State Management)**
    *   **Responsabilidade:** Gerenciar o estado da aplicação de forma reativa. Utiliza a biblioteca `flutter_bloc` (com `Cubit`) para lidar com a lógica de negócio, processar eventos da UI e fornecer os estados para as telas.
    *   **Funcionamento:** Um `Cubit` recebe uma solicitação da UI (ex: "carregar dados"), chama o `Repository` correspondente para obter os dados e emite novos estados (`loading`, `success`, `error`) que a UI pode usar para se atualizar.

*   `lib/data/` **(Camada de Dados)**
    *   **Responsabilidade:** Abstrair a origem dos dados (API, banco de dados local, etc.). É dividida em Repositórios, Provedores e Modelos.
    *   **`repositories`**: Atuam como uma ponte entre a camada de lógica de negócio (`Cubit`) и as fontes de dados (`providers`). Eles definem a interface para buscar ou enviar dados, sem que o Cubit precise saber *como* esses dados são obtidos.
    *   **`providers`**: Implementam a lógica de comunicação com fontes de dados externas. No nosso caso, o `dio_provider` é responsável por fazer as chamadas HTTP para a API.
    *   **`models`**: Representam as estruturas de dados da aplicação (ex: `User`, `Product`).

*   `lib/core/` **(Camada de Base/Core)**
    *   **Responsabilidade:** Armazenar código transversal e fundamental para o funcionamento do projeto.
    *   **`router`**: Gerencia a navegação entre as telas (`app_router.dart`).
    *   **`locator_service`**: Realiza a injeção de dependência usando a biblioteca `get_it`, facilitando o desacoplamento e o acesso a serviços como os Repositórios.
    *   **`colors.dart`, `constants.dart`**: Arquivos para centralizar valores e temas que são usados em toda a aplicação.

### Fluxo de Dados (Exemplo: Login)
1.  A `LoginPage` (`views`) solicita ao `LoginCubit` (`cubit`) que realize o login.
2.  O `LoginCubit` emite um estado de `loading` e chama o `AuthRepository` (`data/repositories`).
3.  O `AuthRepository` utiliza o `ApiProvider` (`data/providers`) para fazer uma requisição POST para a API.
4.  A API retorna uma resposta.
5.  O `LoginCubit` recebe a resposta do repositório e emite um estado de `success` (com os dados do usuário) ou `error`.
6.  A `LoginPage` escuta essa mudança de estado e redireciona o usuário para a tela principal ou exibe uma mensagem de erro.

## 🛠️ Tecnologias Utilizadas

*   **flutter_bloc**: Gerenciamento de estado reativo e previsível.
*   **get_it**: Injetor de dependências para desacoplar as camadas.
*   **dio**: Cliente HTTP robusto para comunicação com a API.
*   **flutter_dotenv**: Gerenciamento de variáveis de ambiente.
*   **flutter_screenutil**: Adaptabilidade de UI para diferentes tamanhos de tela (essencial para TV).
*   **qr_flutter**: Geração de códigos QR.
*   **Docker**: Ambiente de desenvolvimento web em container.
