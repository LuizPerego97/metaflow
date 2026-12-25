# MetaFlow

API para registro de treinos, volume de carga e evolução corporal.

A v1 nasceu de uma dor prática: acompanhar exercícios, cargas e medidas sem depender de anotações espalhadas. O projeto organiza essa rotina em uma API REST com regras de negócio explícitas, testes automatizados e aplicação de Design Patterns em problemas reais do domínio.

> Projeto desenvolvido para o desafio **Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework**, do Bootcamp Itaú/DIO.

## Funcionalidades da v1

- Criação de sessões de treino.
- Registro de exercícios com grupo muscular, séries, repetições, carga e observações.
- Ciclo de vida da sessão: `PLANNED` → `IN_PROGRESS` → `COMPLETED`.
- Cálculo do volume total ao concluir o treino, com estratégia específica para hipertrofia, força ou cardio.
- Registro de peso e medidas corporais.
- Cálculo de IMC.
- Histórico de medidas ordenado por data.
- Comparação de evolução entre as duas medidas mais recentes ou entre a primeira e a última medida de um período escolhido.
- Proteção contra registro de medida exatamente duplicada.

## Tecnologias

- Java 21
- Spring Boot
- Spring Web MVC
- Spring Data JPA
- Bean Validation
- H2 Database
- Gradle
- JUnit 5
- Mockito
- MockMvc
- Springdoc OpenAPI / Swagger UI

## Arquitetura

O projeto usa um **monólito modular** com DDD tático leve. Na v1 existe um único contexto principal, `workouts`, responsável por treinos e medidas corporais.

```text
com.perego.metaflow
├── shared
│   ├── config          # OpenAPI/Swagger
│   └── exception       # Tratamento global de erros
└── workouts
    ├── api             # Controllers REST e DTOs
    ├── application     # WorkoutFacade e orquestração dos casos de uso
    ├── domain
    │   ├── model       # Entidades, value objects, enums e regras
    │   ├── repository  # Portas de persistência
    │   └── strategy    # Estratégias de cálculo de volume
    └── infrastructure  # Entidades JPA, mappers e adapters
```

A regra de dependência é simples: as camadas externas conhecem o domínio, mas o domínio não depende de Spring, JPA ou HTTP. Isso permite testar as regras principais apenas com Java e JUnit, sem subir o contexto da aplicação.

## Design Patterns aplicados

| Padrão | Onde aparece | Problema resolvido |
| --- | --- | --- |
| **Strategy** | `VolumeCalculationStrategy` e suas implementações para hipertrofia, força e cardio | Evita cadeias de `if/else` por tipo de treino e permite adicionar novas formas de cálculo sem alterar a sessão de treino. |
| **Facade** | `WorkoutFacade` | Oferece uma interface única para os controllers, coordenando repositórios, transações, seleção da estratégia e cálculo de evolução. |
| **Singleton** | Beans gerenciados pelo Spring, como facade, estratégias e adapters | Componentes sem estado compartilhado são criados e reutilizados pelo contêiner do Spring. Não é uma implementação manual do Singleton clássico. |
| **Repository / Ports & Adapters** | Interfaces em `domain.repository` e implementações em `infrastructure` | Separa as regras de negócio do mecanismo de persistência. Na v1, a implementação usa Spring Data JPA com H2. |

## Regras de negócio

### Sessão de treino

- Toda sessão nasce com status `PLANNED`.
- Ao adicionar o primeiro exercício, a sessão passa para `IN_PROGRESS`.
- Uma sessão só pode ser concluída se tiver pelo menos um exercício.
- Ao concluir, o volume total é calculado pela estratégia correspondente ao tipo de treino.
- Depois de `COMPLETED`, a sessão não pode mais ser modificada.
- Séries e repetições devem ser maiores que zero.
- A carga pode ser zero, para exercícios com peso corporal, mas nunca negativa.

### Medidas corporais

- Peso, altura e circunferências devem ser maiores que zero.
- Percentual de gordura é opcional; quando informado, deve ser maior que zero e no máximo 100.
- O IMC é calculado como `peso / altura²`.
- Uma medida exatamente igual a outra já registrada, considerando data e todos os campos exceto o `id`, é rejeitada com `409 Conflict`.
- A evolução pode comparar as duas medidas mais recentes ou a primeira e a última dentro de um período inclusivo informado por `from` e `to`.

## Endpoints

| Método | Endpoint | Descrição |
| --- | --- | --- |
| `POST` | `/api/v1/workouts` | Cria uma sessão de treino |
| `POST` | `/api/v1/workouts/{id}/entries` | Adiciona um exercício à sessão |
| `PATCH` | `/api/v1/workouts/{id}/complete` | Conclui a sessão e calcula o volume |
| `GET` | `/api/v1/workouts` | Lista sessões, com filtros opcionais por tipo e grupo muscular |
| `POST` | `/api/v1/measurements` | Registra uma medida corporal |
| `GET` | `/api/v1/measurements` | Lista o histórico de medidas por data |
| `GET` | `/api/v1/measurements/evolution` | Compara medidas recentes ou dentro de um período |

Exemplo de evolução por período:

```http
GET /api/v1/measurements/evolution?from=2026-11-01&to=2026-12-24
```

## Como executar

### Pré-requisitos

- Java 21
- Git, apenas para clonar o repositório

O Gradle Wrapper já está incluído no projeto.

### Testes

Linux/macOS:

```bash
./gradlew test
```

Windows PowerShell:

```powershell
.\gradlew.bat test
```

### Aplicação

Linux/macOS:

```bash
./gradlew bootRun
```

Windows PowerShell:

```powershell
.\gradlew.bat bootRun
```

Com a aplicação em execução:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- H2 Console: <http://localhost:8080/h2-console>
  - JDBC URL: `jdbc:h2:mem:metaflowdb`
  - Usuário: `sa`
  - Senha: vazia

O H2 está configurado em memória para estudo e desenvolvimento local. Os dados são apagados quando a aplicação é encerrada. O console do H2 e o Swagger não devem ser expostos dessa forma em um ambiente público.

## Exemplo de fluxo

Criar uma sessão:

```bash
curl -X POST http://localhost:8080/api/v1/workouts \
  -H "Content-Type: application/json" \
  -d '{"title":"Treino A - Push","workoutType":"HYPERTROPHY","sessionDate":"2026-12-24"}'
```

A resposta retorna o `id` da sessão. Use esse valor no lugar de `{id}` nos próximos passos.

Adicionar um exercício:

```bash
curl -X POST http://localhost:8080/api/v1/workouts/{id}/entries \
  -H "Content-Type: application/json" \
  -d '{"exerciseName":"Supino reto máquina","muscleGroup":"CHEST","sets":4,"reps":10,"weightKg":25}'
```

Concluir a sessão:

```bash
curl -X PATCH http://localhost:8080/api/v1/workouts/{id}/complete
```

## Testes

A suíte cobre:

- regras do domínio sem Spring;
- estratégias de cálculo de volume;
- orquestração da `WorkoutFacade` com Mockito;
- endpoints com MockMvc e H2;
- respostas de erro no padrão ProblemDetail, incluindo `400`, `404`, `409` e `422`.

## Limitações atuais

- Uso local e monousuário.
- Sem autenticação.
- Banco H2 em memória, sem persistência entre reinicializações.
- Sem interface web ou mobile nesta versão.

## Evoluções futuras

- Persistência em PostgreSQL.
- Autenticação e isolamento por usuário.
- Novos módulos pessoais, como finanças e metas, mantendo fronteiras claras entre contextos.
- Interface para registro rápido de treinos e visualização da evolução.
