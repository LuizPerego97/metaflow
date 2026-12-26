# MetaFlow

API REST em **monólito modular** para registro de treinos, cálculo de volume de carga, acompanhamento de medidas corporais e **assistente inteligente com Spring AI** (comando de voz integrado, chat, transcrição de áudio, síntese de voz e Tool Calling real).

> Projeto desenvolvido para o desafio de **Spring AI** da DIO, evoluindo o repositório **MetaFlow** com autenticação stateless via JWT, persistência em PostgreSQL e integração com a API da OpenAI.

---

## 1. O que o projeto faz

O desafio original propõe uma API de orçamento que usa IA para processar comandos de voz relacionados a transações financeiras. Nesta entrega, a mesma base técnica foi adaptada para o domínio do **MetaFlow** — **treinos e medidas corporais** — mantendo **DDD tático leve** e **Ports & Adapters (Arquitetura Hexagonal)**:

- **Assistente de treinos (`assistant`)**:
  - **Comando de voz integrado (`POST /api/v1/assistant/voice`)**: recebe áudio, transcreve com Whisper, envia o texto ao `ChatClient` com Tool Calling ativo para consultar ou criar sessões reais via `WorkoutFacade` e retorna a resposta em JSON (`transcript` + `reply`) ou em áudio MP3 (`audio/mpeg`) quando `audioResponse=true`.
  - **Chat (`POST /api/v1/assistant/chat`)**: interpreta comandos em português e executa ferramentas reais registradas no `ChatClient`.
  - **Transcrição de áudio (`POST /api/v1/assistant/transcribe`)**: recebe arquivos de áudio (`multipart/form-data`) e transcreve para texto com Whisper (idioma padrão `pt`).
  - **Síntese de voz (`POST /api/v1/assistant/speech`)**: converte texto em áudio MP3 (`audio/mpeg`) via TTS.
- **Treinos e medidas corporais (`workouts`)**:
  - Ciclo de vida da sessão de treino (`PLANNED` → `IN_PROGRESS` → `COMPLETED`) com estratégias de cálculo de volume por tipo (`HYPERTROPHY`, `STRENGTH`, `CARDIO`).
  - Registro de peso e circunferências corporais, cálculo automático de IMC, proteção contra duplicatas (`409 Conflict`) e comparação de evolução por período.
- **Autenticação e autorização (`auth`)**:
  - Cadastro (`POST /api/v1/auth/register`) criando usuários com role `WORKOUT` para acesso imediato a treinos e assistente após login.
  - Login (`POST /api/v1/auth/login`) com emissão de token JWT e gestão de roles (`ADMIN` reservado para alterações de role e endpoints administrativos).

### Arquitetura modular

```text
com.perego.metaflow
├── assistant
│   ├── api                         # AssistantController e DTOs (chat, voice)
│   ├── application                 # AssistantChatService, AudioTranscriptionService, SpeechSynthesisService, AssistantVoiceService
│   ├── domain
│   │   └── port                    # AssistantChatPort, AudioTranscriptionPort, SpeechSynthesisPort
│   └── infrastructure
│       ├── config                  # AssistantAiConfig (ChatClient, system prompt e defaultTools)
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

As regras de aplicação do módulo `assistant` dependem apenas das portas de domínio (`AssistantChatPort`, `AudioTranscriptionPort`, `SpeechSynthesisPort`). Os adaptadores em `infrastructure.openai` implementam essas portas usando os clientes do Spring AI.

---

## 2. Melhoria implementada (Spring AI)

Principais recursos entregues sobre a base do MetaFlow:

- **`ChatClient` com Tool Calling real**: o bean `workoutAssistantChatClient` em `AssistantAiConfig` registra `WorkoutAssistantTools` via `.defaultTools(workoutAssistantTools)` e define um system prompt em português do Brasil instruindo a IA a consultar/registrar dados pelas ferramentas disponíveis, pedir esclarecimento quando faltarem parâmetros obrigatórios e nunca inventar valores.
- **Ferramentas reais conectadas à `WorkoutFacade` (`WorkoutAssistantTools`)**:
  - `listSessions()`: lista todas as sessões de treino cadastradas, retornando resumos estáveis (`WorkoutSessionSummary`).
  - `createWorkoutSession(title, workoutType, sessionDate)`: valida título não vazio, tipo (`HYPERTROPHY`, `STRENGTH` ou `CARDIO`) e data ISO (`YYYY-MM-DD`) antes de criar a sessão via `WorkoutFacade`, retornando `WorkoutSessionSummary`.
- **Fluxo integrado de comando de voz (`POST /api/v1/assistant/voice`)**: orquestrado por `AssistantVoiceService`, reutilizando `AudioTranscriptionService`, `AssistantChatService` e `SpeechSynthesisService`. Rejeita áudio ausente/vazio e transcrição vazia com `400 Bad Request` (`ProblemDetail`), evitando chamadas desnecessárias ao chat ou TTS.
- **Adaptadores OpenAI ativos por padrão**:
  - `OpenAiChatAdapter` (`AssistantChatPort`) utilizando `ChatClient`.
  - `OpenAiTranscriptionAdapter` (`AudioTranscriptionPort`) utilizando `OpenAiAudioTranscriptionModel` com `OpenAiAudioTranscriptionOptions`.
  - `OpenAiSpeechAdapter` (`SpeechSynthesisPort`) utilizando `OpenAiAudioSpeechModel`.
- **Rotas protegidas em `/api/v1/assistant/**`**: `SecurityConfig` exige autenticação JWT com role `WORKOUT` ou `ADMIN` para todos os endpoints do assistente.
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
- **IA**: `spring-ai-starter-model-openai` (`ChatClient`, Tool Calling com `@Tool`/`@ToolParam`, transcrição Whisper e síntese de voz TTS)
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

Novos usuários cadastrados em `POST /api/v1/auth/register` recebem automaticamente a role **`WORKOUT`**, permitindo acessar imediatamente `/api/v1/workouts/**` e `/api/v1/assistant/**` após o login (sem promoção manual no banco). A role `ADMIN` continua reservada para alteração de roles e endpoints administrativos (`/api/v1/auth/users/{id}/role` e `/api/v1/measurements/**`).

1. **Cadastrar usuário**:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"atleta","password":"<sua-senha>"}'
```

Resposta esperada (`201 Created`):

```json
{
  "id": "<uuid>",
  "username": "atleta",
  "role": "WORKOUT"
}
```

2. **Realizar login e copiar o campo `token`**:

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

| Método | Endpoint | Entrada / Retorno | Role exigida |
| --- | --- | --- | --- |
| `POST` | `/api/v1/assistant/voice` | `multipart/form-data` (`audio` obrigatório, `language` opcional padrão `pt`, `audioResponse` opcional padrão `false`) → JSON (`transcript`, `reply`) ou `audio/mpeg` | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/assistant/chat` | `application/json` → `{"reply": "..."}` | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/assistant/transcribe` | `multipart/form-data` (`audio`, `language` opcional padrão `pt`) → `{"reply": "..."}` | `WORKOUT` ou `ADMIN` |
| `POST` | `/api/v1/assistant/speech` | `application/json` → `audio/mpeg` (`inline; filename="reply.mp3"`) | `WORKOUT` ou `ADMIN` |

**Comando de voz integrado (retorno em JSON):**

```bash
curl -X POST "http://localhost:8080/api/v1/assistant/voice?language=pt&audioResponse=false" \
  -H "Authorization: Bearer <jwt>" \
  -F "audio=@comando.webm"
```

Resposta esperada (`200 OK`):

```json
{
  "transcript": "Crie um treino de força chamado Treino A para 2026-12-26",
  "reply": "Sessão de treino criada com sucesso."
}
```

**Comando de voz integrado (retorno em áudio MP3):**

```bash
curl -X POST "http://localhost:8080/api/v1/assistant/voice?language=pt&audioResponse=true" \
  -H "Authorization: Bearer <jwt>" \
  -F "audio=@comando.webm" \
  --output reply.mp3
```

**Chat direto:**

```bash
curl -X POST http://localhost:8080/api/v1/assistant/chat \
  -H "Authorization: Bearer <jwt>" \
  -H "Content-Type: application/json" \
  -d '{"message":"Liste minhas sessões de treino cadastradas."}'
```

**Transcrição isolada (Whisper):**

```bash
curl -X POST "http://localhost:8080/api/v1/assistant/transcribe?language=pt" \
  -H "Authorization: Bearer <jwt>" \
  -F "audio=@comando.webm"
```

**Síntese de voz isolada (TTS):**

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

Os testes automatizados utilizam H2 em memória e **mocks** (`Mockito` e `@MockitoBean`) nas portas do assistente (`AssistantChatPort`, `AudioTranscriptionPort`, `SpeechSynthesisPort`). Portanto, **não dependem de chave real da OpenAI e não fazem chamadas externas** (há apenas um placeholder exclusivo de teste em `src/test/resources/application.properties`). A execução real com a API da OpenAI deve ser validada manualmente com uma `OPENAI_API_KEY` válida.

**Windows (PowerShell):**

```powershell
.\gradlew.bat test
```

**Linux / macOS:**

```bash
./gradlew test
```

Resultado da última execução completa da suíte (`.\gradlew.bat test`): **79 testes executados, 0 falhas, 0 erros, 0 ignorados**, cobrindo:

- **`assistant`**:
  - `AssistantAiConfigTest` (1) — registro do system prompt e de `WorkoutAssistantTools` no `ChatClient.Builder`.
  - `WorkoutAssistantToolsTest` (16) — listagem, criação válida e rejeição de título/tipo/data inválidos sem persistir.
  - `AssistantChatServiceTest` (5), `AudioTranscriptionServiceTest` (3), `SpeechSynthesisServiceTest` (5).
  - `AssistantVoiceServiceTest` (7) — fluxo `/voice` com e sem resposta em áudio, rejeição de transcrição vazia e áudio nulo.
  - `AssistantControllerIntegrationTest` (10) — `/chat`, `/transcribe`, `/speech`, `/voice` (JSON, `audio/mpeg`, áudio ausente/vazio, transcrição vazia) e controle de acesso por role.
- **`auth`**: `AuthSecurityIntegrationTest` (3) — cadastro nascendo com role `WORKOUT`, acesso imediato a `/api/v1/workouts`, bloqueio em rotas `ADMIN`, login, credenciais inválidas, JWT ausente/inválido e RBAC.
- **`workouts`**: `WorkoutSessionTest` (8), `BodyMeasurementTest` (5), `VolumeCalculationStrategyTest` (4), `WorkoutFacadeTest` (9) e `WorkoutApiIntegrationTest` (2).
- **Contexto Spring**: `MetaflowApplicationTests` (1).

---

## 6. Aprendizados e escopo

### Principais aprendizados

- **Tool Calling real com Spring AI**: vincular `WorkoutAssistantTools` via `.defaultTools(...)` no `ChatClient`, usando DTOs de resumo simples (`WorkoutSessionSummary`), descrições claras em `@Tool`/`@ToolParam` e validação explícita antes de chamar a `WorkoutFacade`.
- **Orquestração de fluxo de voz**: conectar transcrição (Whisper), chat com ferramentas e síntese de voz (TTS) em um único serviço (`AssistantVoiceService`) sem acoplar o controller à SDK da OpenAI nem duplicar chamadas.
- **Isolamento com Ports & Adapters**: manter `AssistantChatPort`, `AudioTranscriptionPort` e `SpeechSynthesisPort` na camada de domínio desacoplou a lógica de aplicação da infraestrutura externa e viabilizou testes rápidos com mocks.
- **Segurança e boas práticas de configuração**: proteção de rotas com Spring Security stateless + JWT, primeiro acesso funcional com role `WORKOUT`, `ADMIN` restrito a operações administrativas e credenciais gerenciadas apenas por variáveis de ambiente (`JWT_SECRET`, `OPENAI_API_KEY`).

### Limitações conhecidas e escopo

- As validações automatizadas de IA nesta branch usam **mocks**; testes fim a fim contra a API real da OpenAI dependem da configuração local de `OPENAI_API_KEY`.
- As ferramentas do assistente cobrem listagem e criação de sessões de treino (`listSessions` e `createWorkoutSession`); adição de exercícios e registro de medidas por voz não fazem parte desta entrega.
- Os dados de treino ainda não são isolados por usuário autenticado (escopo de estudo).
- A separação do módulo `workouts` em dois contextos independentes (`workouts` e `bodymeasurements`) **não faz parte desta entrega**.
