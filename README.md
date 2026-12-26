# MetaFlow

API REST em **monólito modular** para registro de treinos, cálculo de volume de carga, acompanhamento de medidas corporais e **assistente inteligente com Spring AI** (chat, transcrição de áudio e síntese de voz).

> Projeto desenvolvido para o desafio de **Spring AI** da DIO, evoluindo o repositório **MetaFlow** com autenticação stateless via JWT, persistência em PostgreSQL e integração com a API da OpenAI.

---

## 1. O que o projeto faz

O desafio original propõe um assistente baseado em IA voltado para **orçamento e transações financeiras**. Nesta entrega, a proposta foi adaptada integralmente para o domínio do **MetaFlow** — acompanhamento de **treinos e métricas corporais** — mantendo os princípios de **DDD tático leve** e **Ports & Adapters (Arquitetura Hexagonal)**:

- **Assistente de treinos (`assistant`)**:
  - **Chat (`/api/v1/assistant/chat`)**: responde perguntas e interpreta comandos em português usando `ChatClient` com system prompt focado em treinos e métricas corporais.
  - **Transcrição de áudio (`/api/v1/assistant/transcribe`)**: recebe arquivos de áudio (`multipart/form-data`) e transcreve para texto com Whisper (idioma padrão `pt`).
  - **Síntese de voz (`/api/v1/assistant/speech`)**: converte texto em áudio MP3 (`audio/mpeg`) via TTS.
- **Treinos e medidas corporais (`workouts`)**:
  - Ciclo de vida da sessão de treino (`PLANNED` → `IN_PROGRESS` → `COMPLETED`) com estratégias de cálculo de volume por tipo (`HYPERTROPHY`, `STRENGTH`, `CARDIO`).
  - Registro de peso e circunferências corporais, cálculo automático de IMC, proteção contra duplicatas (`409 Conflict`) e comparação de evolução por período.
- **Autenticação e autorização (`auth`)**:
  - Cadastro (`/api/v1/auth/register`), login (`/api/v1/auth/login`) com emissão de token JWT e gestão de roles (`USER`, `WORKOUT`, `ADMIN`).

### Arquitetura modular

```text
com.perego.metaflow
├── assistant
│   ├── api                         # AssistantController e DTOs (request/response)
│   ├── application                 # AssistantChatService, AudioTranscriptionService, SpeechSynthesisService
│   ├── domain
│   │   └── port                    # AssistantChatPort, AudioTranscriptionPort, SpeechSynthesisPort
│   └── infrastructure
│       ├── config                  # AssistantAiConfig (ChatClient e system prompt)
│       ├── openai                  # OpenAiChatAdapter, OpenAiTranscriptionAdapter, OpenAiSpeechAdapter
│       └── tools                   # WorkoutAssistantTools (@Tool conectado à WorkoutFacade)
├── auth
│   ├── api                         # AuthController e DTOs
│   ├── domain                      # UserEntity e Role
│   └── infrastructure              # UserRepository
├── shared
│   ├── config                      # OpenApiConfig (Swagger + Bearer JWT) e SecurityConfig / JWT
│   └── exception                   # GlobalExceptionHandler (RFC 9457 ProblemDetail)
└── workouts
    ├── api                         # Controllers REST e DTOs
    ├── application                 # WorkoutFacade e casos de uso
    ├── domain                      # Modelos, enums, repositórios e estratégias de volume
    └── infrastructure              # Entidades JPA, mappers e adapters PostgreSQL/H2
```

As regras de aplicação do módulo `assistant` dependem apenas das portas de domínio (`AssistantChatPort`, `AudioTranscriptionPort`, `SpeechSynthesisPort`). Os adaptadores reais em `infrastructure.openai` implementam essas portas usando os clientes do Spring AI.

---

## 2. Melhoria implementada (Spring AI)

Principais pontos adicionados nesta entrega sobre a base do MetaFlow:

- **Integração com `ChatClient`**: bean `workoutAssistantChatClient` definido em `AssistantAiConfig`, configurado com system prompt em português do Brasil instruindo o assistente a não inventar dados de treino ou medidas e a usar as ferramentas disponíveis.
- **Adaptadores OpenAI ativos por padrão**:
  - `OpenAiChatAdapter` (`AssistantChatPort`) utilizando `ChatClient`.
  - `OpenAiTranscriptionAdapter` (`AudioTranscriptionPort`) utilizando `OpenAiAudioTranscriptionModel` com `OpenAiAudioTranscriptionOptions` (suporte a `language`).
  - `OpenAiSpeechAdapter` (`SpeechSynthesisPort`) utilizando `OpenAiAudioSpeechModel`.
- **Tool Calling (`WorkoutAssistantTools`)**: componente `@Component` conectado diretamente à `WorkoutFacade`, expondo a ferramenta anotada com `@Tool` (`listSessions()` → `workoutFacade.listWorkoutSessions(null, null)`).
  - *Nota técnica*: a ferramenta está declarada e integrada à `WorkoutFacade`, pronta para ser vinculada explicitamente ao `ChatClient` (ex.: `.defaultTools(...)`) e expandida com novas operações de consulta e registro.
- **Rotas protegidas em `/api/v1/assistant/**`**: `SecurityConfig` exige autenticação JWT com role `WORKOUT` ou `ADMIN` para acessar qualquer endpoint do assistente.
- **Configuração centralizada via `application.properties`** (sem chaves hardcoded):

```properties
# Spring AI (OpenAI) — chave sempre por variável de ambiente
spring.ai.openai.api-key=${OPENAI_API_KEY:}
spring.ai.openai.chat.options.model=gpt-4o-mini
spring.ai.openai.audio.transcription.options.model=whisper-1
spring.ai.openai.audio.speech.options.model=tts-1
spring.ai.openai.audio.speech.options.voice=alloy
```

---

## 3. Tecnologias utilizadas

Stack real definida no `build.gradle` e configuração de segurança do projeto:

- **Linguagem e runtime**: Java 21
- **Frameworks**: Spring Boot `4.2.1` e Spring AI `2.1.1` (BOM oficial)
- **Web e validação**: Spring Web MVC (`spring-boot-starter-webmvc`) e Bean Validation (`spring-boot-starter-validation`)
- **IA**: `spring-ai-starter-model-openai` (`ChatClient`, transcrição Whisper e síntese de voz TTS)
- **Persistência**: Spring Data JPA (`spring-boot-starter-data-jpa`), PostgreSQL (runtime via Docker Compose) e H2 em memória (apenas nos testes automatizados)
- **Segurança**: Spring Security (`spring-boot-starter-security`) + autenticação stateless com **JWT** (`io.jsonwebtoken:jjwt-api`, `jjwt-impl`, `jjwt-jackson` `0.12.6`) e `BCryptPasswordEncoder`
- **Documentação da API**: Springdoc OpenAPI / Swagger UI (`3.3.0`) com esquema `bearerAuth`
- **Build e infraestrutura local**: Gradle Wrapper e Docker Compose (`compose.yaml` com `postgres:16-alpine`)
- **Testes**: JUnit 5, Mockito / `@MockitoBean`, MockMvc (`spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-starter-validation-test`) e `spring-security-test`

---

## 4. Como executar

### Pré-requisitos

- **Java 21**
- **Docker / Docker Compose** (para subir o PostgreSQL)
- Uma chave válida da **OpenAI** (para chamadas reais aos endpoints `/api/v1/assistant/**`)
- O Gradle Wrapper (`gradlew` / `gradlew.bat`) já está incluído no repositório

### Passo 1 — Subir o PostgreSQL

O arquivo `compose.yaml` provisiona o banco `metaflow` na porta `5432` (usuário `metaflow`, senha `metaflow_password`):

```bash
docker compose up -d
```

### Passo 2 — Definir as variáveis de ambiente

A aplicação não armazena segredos ou chaves de API no repositório. Defina antes de iniciar:

**Windows (PowerShell):**

```powershell
$env:JWT_SECRET = "<sua-chave-secreta-com-pelo-menos-32-caracteres>"
$env:OPENAI_API_KEY = "<sua-chave-openai>"
```

**Linux / macOS (bash/zsh):**

```bash
export JWT_SECRET="<sua-chave-secreta-com-pelo-menos-32-caracteres>"
export OPENAI_API_KEY="<sua-chave-openai>"
```

> Nunca faça commit de valores reais de `JWT_SECRET` ou `OPENAI_API_KEY`.

### Passo 3 — Executar a aplicação

**Windows (PowerShell):**

```powershell
.\gradlew.bat bootRun
```

**Linux / macOS:**

```bash
./gradlew bootRun
```

Com a aplicação em execução:

- **Swagger UI**: <http://localhost:8080/swagger-ui.html>
- **OpenAPI JSON**: <http://localhost:8080/v3/api-docs>

---

## 5. Como testar o fluxo principal

### 5.1 Autenticação (`/api/v1/auth` → JWT)

Os endpoints `/api/v1/workouts/**` e `/api/v1/assistant/**` exigem um token JWT válido com role `WORKOUT` ou `ADMIN` (novos usuários cadastrados em `/register` recebem a role `USER` por padrão).

1. **Cadastrar usuário**:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"atleta","password":"<sua-senha>"}'
```

2. **Promover o usuário para `WORKOUT` ou `ADMIN`** (usando um token de usuário `ADMIN` existente ou ajuste pontual no banco local de estudo):

```bash
curl -X PATCH http://localhost:8080/api/v1/auth/users/{id}/role \
  -H "Authorization: Bearer <token-admin>" \
  -H "Content-Type: application/json" \
  -d '{"role":"WORKOUT"}'
```

3. **Realizar login e copiar o campo `token`**:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"atleta","password":"<sua-senha>"}'
```

Resposta esperada (`200 OK`):

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInMs": 86400000
}
```

### 5.2 Autorização no Swagger UI

1. Acesse <http://localhost:8080/swagger-ui.html>.
2. Clique em **Authorize**.
3. Cole apenas o token JWT no campo de valor do esquema `bearerAuth` (o Swagger adiciona o prefixo `Bearer ` automaticamente).
4. Clique em **Authorize** e feche o modal.

### 5.3 Endpoints do assistente

| Método | Endpoint | Content-Type / Retorno | Role exigida |
| --- | --- | --- | --- |
| `POST` | `/api/v1/assistant/chat` | `application/json` → `{"reply": "..."}` | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/assistant/transcribe` | `multipart/form-data` (campo `audio`, query opcional `language`, padrão `pt`) → `{"reply": "..."}` | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/assistant/speech` | `application/json` → `audio/mpeg` (`inline; filename="reply.mp3"`) | `WORKOUT` ou `ADMIN` |

**Chat:**

```bash
curl -X POST http://localhost:8080/api/v1/assistant/chat \
  -H "Authorization: Bearer <jwt>" \
  -H "Content-Type: application/json" \
  -d '{"message":"Monte um resumo objetivo de como registrar meu treino de peito."}'
```

**Transcrição de áudio (Whisper):**

```bash
curl -X POST "http://localhost:8080/api/v1/assistant/transcribe?language=pt" \
  -H "Authorization: Bearer <jwt>" \
  -F "audio=@comando.webm"
```

**Síntese de voz (TTS):**

```bash
curl -X POST http://localhost:8080/api/v1/assistant/speech \
  -H "Authorization: Bearer <jwt>" \
  -H "Content-Type: application/json" \
  -d '{"message":"Treino concluído com sucesso!"}' \
  --output reply.mp3
```

### 5.4 Endpoints principais de treinos e medidas

| Método | Endpoint | Descrição | Role exigida |
| --- | --- | --- | --- |
| `POST` | `/api/v1/workouts` | Cria uma sessão de treino | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/workouts/{id}/entries` | Adiciona um exercício à sessão | `WORKOUT` ou `ADMIN` |
| `PATCH` | `/api/v1/workouts/{id}/complete` | Conclui a sessão e calcula o volume | `WORKOUT` ou `ADMIN` |
| `GET` | `/api/v1/workouts` | Lista sessões (filtros `workoutType` e `muscleGroup`) | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/measurements` | Registra uma medida corporal | `ADMIN` |
| `GET` | `/api/v1/measurements` | Lista o histórico de medidas por data | `ADMIN` |
| `GET` | `/api/v1/measurements/evolution` | Compara evolução recente ou por período (`from`/`to`) | `ADMIN` |

### 5.5 Testes automatizados

Os testes utilizam H2 em memória e substituem as portas do assistente com **Mockito / `@MockitoBean`**, portanto **não precisam de chave real nem fazem chamadas à API da OpenAI** (um placeholder exclusivo de teste está em `src/test/resources/application.properties`):

**Windows (PowerShell):**

```powershell
.\gradlew.bat test
```

**Linux / macOS:**

```bash
./gradlew test
```

A suíte atual executa **51 testes** (0 falhas), cobrindo:

- **`assistant`**: `AssistantChatServiceTest`, `AudioTranscriptionServiceTest`, `SpeechSynthesisServiceTest` e `AssistantControllerIntegrationTest` (contratos HTTP, validação e controle de acesso por role).
- **`auth`**: `AuthSecurityIntegrationTest` (registro, login, credenciais inválidas, JWT ausente/inválido e RBAC).
- **`workouts`**: testes unitários de domínio (`WorkoutSessionTest`, `BodyMeasurementTest`, `VolumeCalculationStrategyTest`), `WorkoutFacadeTest` e `WorkoutApiIntegrationTest`.
- **Contexto Spring**: `MetaflowApplicationTests`.

---

## 6. Aprendizados e evidências

### Principais aprendizados

- **Isolamento com Ports & Adapters na integração com IA**: manter `AssistantChatPort`, `AudioTranscriptionPort` e `SpeechSynthesisPort` na camada de domínio desacoplou os serviços da SDK da OpenAI e permitiu testar toda a camada web e de aplicação sem custo ou dependência de rede.
- **Spring AI 2.1.1 + Spring Boot 4.2.1**: configuração unificada de `ChatClient`, transcrição (Whisper) e síntese de voz (TTS) via `application.properties`, além da definição de ferramentas com `@Tool` sobre casos de uso existentes (`WorkoutFacade`).
- **Segurança e boas práticas de configuração**: proteção de rotas com Spring Security stateless + JWT, documentação Bearer no Swagger UI e gestão de credenciais exclusivamente por variáveis de ambiente (`JWT_SECRET`, `OPENAI_API_KEY`).

### Evidências (prints de execução)

Espaço reservado para anexar as capturas das requisições e respostas reais após a validação no Swagger UI / cliente HTTP:

- **Login JWT (`POST /api/v1/auth/login`)**: `docs/evidence/auth-login.png` *(adicionar captura)*
- **Chat (`POST /api/v1/assistant/chat`)**: `docs/evidence/assistant-chat.png` *(adicionar captura)*
- **Transcrição (`POST /api/v1/assistant/transcribe`)**: `docs/evidence/assistant-transcribe.png` *(adicionar captura)*
- **Síntese de voz (`POST /api/v1/assistant/speech`)**: `docs/evidence/assistant-speech.png` *(adicionar captura)*

### Escopo desta entrega

A separação do módulo `workouts` em dois contextos independentes (`workouts` e `bodymeasurements`) **não faz parte desta entrega** e poderá ser realizada em uma evolução futura.
