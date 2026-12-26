# MetaFlow

API REST pessoal para registro de treinos, cálculo de volume de carga e acompanhamento de medidas corporais e evolução física, construída com Java 21, Spring Boot e Gradle.

## Funcionalidades

### Autenticação e autorização
- Cadastro de usuário (`POST /api/v1/auth/register`) com senha armazenada usando **BCrypt**.
- Login (`POST /api/v1/auth/login`) com emissão de token **JWT** (`Bearer`, expiração padrão de `86400000` ms / 24h).
- API **stateless** configurada com **Spring Security**.
- Controle de acesso por roles (`ADMIN`, `WORKOUT` e `BODY_MEASUREMENT`):
  - Usuário recém-cadastrado nasce com as roles `WORKOUT` e `BODY_MEASUREMENT`.
  - Endpoints de treinos exigem `WORKOUT` ou `ADMIN`.
  - Endpoints de medidas corporais exigem `BODY_MEASUREMENT` ou `ADMIN`.
  - Alteração de roles (`PATCH /api/v1/auth/users/{id}/roles`) exige `ADMIN`.

### Treinos (`workouts`)
- Criação de sessões de treino.
- Registro de exercícios com grupo muscular, séries, repetições, carga e observações.
- Ciclo de vida da sessão: `PLANNED` → `IN_PROGRESS` → `COMPLETED`.
- Cálculo do volume total ao concluir o treino, com estratégia específica para hipertrofia (`HYPERTROPHY`), força (`STRENGTH`) ou cardio (`CARDIO`).
- Listagem com filtros opcionais por `workoutType` e `muscleGroup`.

### Medidas corporais (`bodymeasurements`)
- Registro de peso e medidas antropométricas.
- Cálculo automático de IMC (`peso / altura²`).
- Histórico de medidas ordenado por data crescente.
- Comparação de evolução entre as duas medidas mais recentes ou entre a primeira e a última medida de um período inclusivo (`from` e `to`).
- Rejeição de medida exatamente duplicada (`409 Conflict`).

## Tecnologias

- Java 21
- Spring Boot 4.2.1
- Spring Web MVC
- Spring Data JPA
- Spring Security + JJWT 0.12.6
- Bean Validation
- PostgreSQL 16 (execução local via Docker Compose)
- H2 Database (testes automatizados)
- Gradle (Wrapper incluído)
- JUnit 5, Mockito e MockMvc
- Springdoc OpenAPI / Swagger UI 3.3.0

## Arquitetura

O projeto é organizado como um **monólito modular** com DDD tático leve, separando claramente os módulos `auth`, `workouts`, `bodymeasurements` e `shared` (sem dependência cruzada entre `workouts` e `bodymeasurements`):

```text
com.perego.metaflow
├── auth
│   ├── api             # AuthController e DTOs de registro, login e atualização de roles
│   ├── domain          # UserEntity e Role
│   └── infrastructure  # UserRepository
├── workouts
│   ├── api             # WorkoutController e DTOs de treino
│   ├── application     # WorkoutFacade (orquestração de casos de uso de treino)
│   ├── domain
│   │   ├── model       # WorkoutSession, ExerciseEntry, enums e invariantes
│   │   ├── repository  # Porta WorkoutSessionRepository
│   │   └── strategy    # Estratégias de cálculo de volume
│   └── infrastructure  # Config, entidades JPA, mapper e adapter de repositório
├── bodymeasurements
│   ├── api             # BodyMeasurementController e DTOs de medidas e evolução
│   ├── application     # BodyMeasurementFacade, RecordMeasurementCommand e EvolutionSummary
│   ├── domain
│   │   ├── model       # BodyMeasurement e MeasurementDelta
│   │   └── repository  # Porta BodyMeasurementRepository
│   └── infrastructure  # Entidade JPA, mapper e adapter de repositório
└── shared
    ├── config          # OpenApiConfig e segurança (SecurityConfig, JwtService, JwtAuthenticationFilter)
    ├── domain          # DomainException e DomainPreconditions
    └── exception       # Exceções de aplicação e GlobalExceptionHandler (ProblemDetail)
```

As camadas externas conhecem o domínio, mas o domínio de `workouts` e `bodymeasurements` não depende de Spring, JPA ou HTTP.

## Design Patterns e organização

| Padrão | Onde aparece | Problema resolvido |
| --- | --- | --- |
| **Strategy** | `VolumeCalculationStrategy` e implementações para hipertrofia, força e cardio | Evita cadeias de `if/else` por tipo de treino e permite adicionar novas formas de cálculo sem alterar `WorkoutSession`. |
| **Facade** | `WorkoutFacade` e `BodyMeasurementFacade` | Oferece uma fachada por módulo para os controllers, coordenando repositórios, transações e despacho de estratégia. |
| **Repository / Ports & Adapters** | Interfaces em `domain.repository` e adapters em `infrastructure.persistence` | Separa as regras de negócio do mecanismo de persistência Spring Data JPA / PostgreSQL. |
| **Singleton** | Beans gerenciados pelo Spring (facades, estratégias, adapters e serviços) | Reutilização de componentes sem estado compartilhado pelo contêiner do Spring. |

## Regras de negócio

### Sessão de treino
- Toda sessão nasce com status `PLANNED`.
- Ao adicionar o primeiro exercício, a sessão passa para `IN_PROGRESS`.
- Uma sessão só pode ser concluída se tiver pelo menos um exercício.
- Ao concluir, o volume total é calculado pela estratégia correspondente ao tipo de treino.
- Depois de `COMPLETED`, a sessão não pode mais ser modificada.
- Séries e repetições devem ser maiores que zero; carga pode ser zero (peso corporal), mas nunca negativa.

### Medidas corporais
- Peso, altura e circunferências devem ser maiores que zero.
- Percentual de gordura é opcional; quando informado, deve ser maior que zero e no máximo 100.
- Uma medida exatamente igual a outra já registrada (mesma data e mesmos valores, ignorando `id` e escala decimal) retorna `409 Conflict`.
- A evolução exige pelo menos duas medidas (no histórico geral ou dentro do período `from`/`to` informado em conjunto com `from <= to`).

## Endpoints principais

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Público | Cadastra usuário com roles `WORKOUT` e `BODY_MEASUREMENT` |
| `POST` | `/api/v1/auth/login` | Público | Autentica e retorna token JWT (`Bearer`) |
| `PATCH` | `/api/v1/auth/users/{id}/roles` | `ADMIN` | Substitui o conjunto de roles de um usuário |
| `POST` | `/api/v1/workouts` | `WORKOUT`, `ADMIN` | Cria uma sessão de treino |
| `POST` | `/api/v1/workouts/{id}/entries` | `WORKOUT`, `ADMIN` | Adiciona um exercício à sessão |
| `PATCH` | `/api/v1/workouts/{id}/complete` | `WORKOUT`, `ADMIN` | Conclui a sessão e calcula o volume |
| `GET` | `/api/v1/workouts` | `WORKOUT`, `ADMIN` | Lista sessões (filtros opcionais `workoutType` e `muscleGroup`) |
| `POST` | `/api/v1/measurements` | `BODY_MEASUREMENT`, `ADMIN` | Registra uma medida corporal |
| `GET` | `/api/v1/measurements` | `BODY_MEASUREMENT`, `ADMIN` | Lista o histórico de medidas por data crescente |
| `GET` | `/api/v1/measurements/evolution` | `BODY_MEASUREMENT`, `ADMIN` | Compara as duas medidas mais recentes ou o período `from`/`to` |

## Como executar localmente

### Pré-requisitos
- Java 21
- Docker e Docker Compose (para subir o PostgreSQL local)

O Gradle Wrapper já está incluído no projeto.

### Variáveis de ambiente obrigatórias

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `JWT_SECRET` | Sim | Segredo usado para assinar e validar tokens JWT. Deve ter **pelo menos 32 bytes** (UTF-8). A aplicação não possui segredo padrão nem fallback. |

### 1. Subir o PostgreSQL com Docker Compose

O arquivo `compose.yaml` sobe o PostgreSQL 16 (`metaflow-postgres`) na porta `5432`, com banco `metaflow`, usuário `metaflow` e senha `metaflow_password`:

```bash
docker compose up -d
```

### 2. Definir `JWT_SECRET` e iniciar a aplicação

Windows PowerShell:

```powershell
$env:JWT_SECRET = "<sua-chave-secreta-com-pelo-menos-32-bytes>"
.\gradlew.bat bootRun
```

Linux/macOS:

```bash
export JWT_SECRET="<sua-chave-secreta-com-pelo-menos-32-bytes>"
./gradlew bootRun
```

Com o perfil `dev` (`--args='--spring.profiles.active=dev'`), o projeto habilita apenas o log formatado de SQL (`spring.jpa.show-sql=true` e `spring.jpa.properties.hibernate.format_sql=true`). O perfil `dev` não define segredo JWT.

Com a aplicação em execução:
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

## Testes

A suíte usa **H2 em memória** (em modo de compatibilidade PostgreSQL) e um segredo JWT exclusivo de teste definido em `src/test/resources/application.properties`.

Windows PowerShell:

```powershell
.\gradlew.bat test
```

Linux/macOS:

```bash
./gradlew test
```

Resultado da última execução desta branch (`./gradlew.bat test`): **32 testes executados, 0 falhas, 0 erros, 0 ignorados**.

Cobertura atual:
- Domínio puro de treinos e medidas (`WorkoutSessionTest`, `BodyMeasurementTest`, `VolumeCalculationStrategyTest`).
- Orquestração de casos de uso com Mockito (`WorkoutFacadeTest` e `BodyMeasurementFacadeTest`).
- Integração de API e segurança com MockMvc e H2 (`AuthSecurityIntegrationTest`, `WorkoutApiIntegrationTest` e `MetaflowApplicationTests`), incluindo validação de roles, registro/login, rejeição de tokens inválidos e respostas `ProblemDetail` (`400`, `401`, `403`, `404`, `409` e `422`).

## Limitações atuais

- **Sem isolamento de dados por usuário:** embora exista autenticação JWT e controle de acesso por roles, os registros de treinos e medidas ainda não são vinculados a um `user_id` específico.
- **Swagger UI e OpenAPI públicos:** `/swagger-ui/**`, `/swagger-ui.html` e `/v3/api-docs/**` estão configurados com `permitAll()` no `SecurityConfig` atual para facilitar o uso local.
- **Sem criação automática de usuário `ADMIN`:** a promoção para `ADMIN` depende de atribuição inicial no banco de dados antes de usar `PATCH /api/v1/auth/users/{id}/roles`.
- **Sem migrações versionadas (ex.: Flyway/Liquibase):** o schema é gerenciado atualmente por `spring.jpa.hibernate.ddl-auto=update`.
- **Sem interface web ou mobile:** o projeto oferece apenas a API REST.

## Evoluções futuras (roadmap)

- Isolamento de treinos e medidas por usuário autenticado.
- Versionamento de banco de dados com migrações (ex.: Flyway).
- Restrição do Swagger/OpenAPI fora de ambiente de desenvolvimento.
- Novos módulos pessoais mantendo fronteiras claras entre contextos.
- Interface web ou mobile para registro rápido e visualização da evolução.
