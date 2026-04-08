# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Conductor is a Java library for modeling business flows as declarative workflows composed of chained steps, targeting Spring Boot projects. Published as a Maven Central artifact (Java 11+).

## Build Commands

```bash
mvn clean verify                          # Build all modules and run tests
mvn clean test -pl conductor-core         # Build and test only conductor-core
mvn clean test -pl conductor-core -Dtest=WorkflowTest              # Run a single test class
mvn clean test -pl conductor-core -Dtest=WorkflowTest#shouldExecuteStepsSequentially  # Run a single test method
```

## Architecture

**Multi-module Maven project** with four modules:

- **conductor-core** — Zero external dependencies. Contains the workflow engine: interfaces, annotations, and orchestrator.
- **conductor-spring** — Spring Boot autoconfiguration. Depends on core; Spring Boot is `provided` scope.
- **conductor-diagram** — Flowchart generation (Mermaid/PlantUML) from workflow definitions. Depends on core.
- **conductor-sample** — Example project, not published (`maven.deploy.skip=true`).

### Core Workflow Model (conductor-core)

The library uses a three-type generic pattern: `<INPUT, CONTEXT, OUTPUT>`.

- **IWorkflow\<INPUT, CONTEXT, OUTPUT\>** — Developer implements this to define a workflow. Has three methods: `createContext(INPUT)` to initialize shared state, `configure()` to declare the step chain, and `buildOutput(CONTEXT)` to produce the result.
- **IStepWorkflow\<CONTEXT, OUTPUT\>** — Functional interface for a single step. Each step receives and mutates the shared CONTEXT.
- **Workflow\<INPUT, CONTEXT, OUTPUT\>** — Immutable orchestrator built via `Workflow.builder(definition).addStep(...).build()`. Calling `run(input)` creates context → executes steps sequentially → returns output.

The CONTEXT is the shared mutable state that flows between steps. The Workflow class itself is immutable and thread-safe (unmodifiable step list, final fields).

## Coding Conventions

- Interfaces use `I` prefix: `IWorkflow`, `IStepWorkflow`
- Implementations use descriptive names (not `*Impl` suffix)
- Javadoc is required on all public interfaces and methods
- Null checks via `Objects.requireNonNull()` on public API boundaries
- Getters return unmodifiable collections
- conductor-core must have zero runtime dependencies (only test-scope deps allowed)
- Minimum 80% test coverage target

## Task Tracking

See `TASKS.md` for the phased implementation plan (Fase 1–5).

## Tipos de Step Suportados

### 1. Sequential (já existe no MVP)
Execução em sequência. `.addStep(a).addStep(b)` — saída de A não alimenta B automaticamente,
o Context é o canal de comunicação entre steps.

### 2. ConditionalStep
Executa um step ou outro baseado em um predicado avaliado no momento da execução.
```java
new ConditionalStep<>(
    ctx -> ctx.get("valor") > 100,   // Predicate<CONTEXT>
    stepSeValorAlto,                  // IStepWorkflow — branch true
    stepSeValorBaixo                  // IStepWorkflow — branch false (opcional)
)
```

### 3. LoopStep
Executa um step repetidamente enquanto a condição for verdadeira.
Deve ter proteção contra loop infinito via maxIterations.
```java
new LoopStep<>(
    ctx -> !ctx.get("fila").isEmpty(),  // Predicate<CONTEXT>
    processarItemDaFilaStep,            // IStepWorkflow — body
    100                                 // maxIterations (segurança)
)
```

### 4. ParallelStep
Executa uma lista de steps em paralelo (CompletableFuture).
Estratégia de junção configurável: ALL (aguarda todos) ou ANY (primeiro que terminar).
```java
new ParallelStep<>(List.of(stepA, stepB, stepC))          // estratégia ALL
new ParallelStep<>(List.of(stepA, stepB), JoinStrategy.ANY)
```

### 5. RetryStep
Envolve um step com lógica de retry exponencial ou fixo.
```java
new RetryStep<>(
    stepInstavel,
    RetryPolicy.exponential(3, Duration.ofMillis(200))
)
```

### 6. TimeoutStep
Envolve um step com um limite de tempo. Lança TimeoutStepException se exceder.
```java
new TimeoutStep<>(stepLento, Duration.ofSeconds(5))
```

### 7. PipelineStep
Encadeia dois steps onde a saída do primeiro alimenta a entrada do segundo.
Requer que OUTPUT do primeiro seja compatível com INPUT do segundo.
```java
new PipelineStep<>(transformacaoStep, persistenciaStep)
```

### 8. SagaStep
Executa um step com um compensador registrado. Se o workflow falhar após
este step, o compensador é chamado na ordem inversa (rollback).
```java
new SagaStep<>(
    criarPedidoStep,
    cancelarPedidoStep  // compensador
)
```

## Modelo de Execução

Todo step composto (Conditional, Loop, Parallel, etc.) implementa
a mesma interface IStepWorkflow — são steps como qualquer outro,
composíveis infinitamente.

O Context é thread-safe e é passado por referência a todos os steps.
Em ParallelStep, cada branch recebe um Context derivado (fork) e os
resultados são merged no Context principal após o join.

## Módulo: conductor-sample

### Objetivo
Projeto Spring Boot executável que demonstra todos os tipos de step do Conductor
em um cenário realista de e-commerce: processamento de um pedido.

### Cenário: Processamento de Pedido (OrderProcessingWorkflow)

Um pedido passa pelas seguintes etapas ao ser confirmado:

1. [Sequential]   ValidarPedidoStep         — valida itens, endereço, dados do cliente
2. [Conditional]  VerificarEstoqueStep       — se em estoque: reservar; senão: notificar falta
3. [Parallel]     ProcessarPagamentoStep     — processa pagamento
                  NotificarClienteStep       — envia e-mail de confirmação (em paralelo)
4. [Retry]        EmitirNotaFiscalStep       — chama API externa (pode falhar, retry 3x)
5. [Timeout]      IntegrarLogisticaStep      — chama transportadora (timeout 5s)
6. [Saga]         DebitarEstoqueStep         — debita estoque; compensador: estornar estoque
7. [Loop]         AtualizarRastreioStep      — polling de status até "POSTADO" (max 10x)
8. [Sequential]   FinalizarPedidoStep        — atualiza status final no banco

### Estrutura de Pacotes
conductor-sample/
└── src/main/java/io/conductor/sample/
    ├── SampleApplication.java
    ├── domain/
    │   ├── Pedido.java
    │   ├── ItemPedido.java
    │   └── StatusPedido.java (enum)
    ├── context/
    │   └── PedidoContext.java       ← Context tipado, estende BaseContext
    ├── workflow/
    │   └── OrderProcessingWorkflow.java
    └── step/
        ├── ValidarPedidoStep.java
        ├── VerificarEstoqueStep.java
        ├── ReservarEstoqueStep.java
        ├── NotificarFaltaEstoqueStep.java
        ├── ProcessarPagamentoStep.java
        ├── NotificarClienteStep.java
        ├── EmitirNotaFiscalStep.java
        ├── IntegrarLogisticaStep.java
        ├── DebitarEstoqueStep.java
        ├── EstornarEstoqueStep.java    ← compensador do Saga
        ├── AtualizarRastreioStep.java
        └── FinalizarPedidoStep.java

### Comportamentos simulados (sem infra real)
- Banco de dados: Map em memória (InMemoryPedidoRepository)
- API de pagamento: stub com falha aleatória 20% (para validar Retry)
- API de nota fiscal: stub com falha aleatória 30% (para validar Retry)
- API de logística: stub com delay aleatório (para validar Timeout)
- Estoque: Map em memória com quantidade por SKU
- Rastreio: contador de iterações até simular "POSTADO" na 3ª tentativa

### Endpoint de teste
POST /pedidos/processar
Body: { "clienteId": "123", "itens": [{"sku": "PROD-A", "qtd": 2}] }

O controller deve logar cada step executado com nome e duração.