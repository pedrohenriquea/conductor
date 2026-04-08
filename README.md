# Conductor

Biblioteca Java para modelar fluxos de negocio como workflows declarativos compostos por steps encadeados, voltada para projetos Spring Boot.

![Java 11+](https://img.shields.io/badge/Java-11%2B-blue)
![License](https://img.shields.io/badge/License-Apache%202.0-green)
<!-- ![Maven Central](https://img.shields.io/maven-central/v/io.github.conductor/conductor-core) -->
<!-- ![Build Status](https://img.shields.io/github/actions/workflow/status/conductor/conductor/ci.yml) -->

---

## Sumario

- [O que e o Conductor](#o-que-e-o-conductor)
- [Quick Start](#quick-start)
- [Modulos](#modulos)
- [Tipos de Step](#tipos-de-step)
- [Geracao de Fluxogramas](#geracao-de-fluxogramas)
- [Exemplo Completo](#exemplo-completo-conductor-sample)
- [Build](#build)
- [Licenca](#licenca)

---

## O que e o Conductor

Conductor permite definir fluxos de negocio como workflows compostos por steps encadeados. Cada step recebe um **Context** compartilhado, executa sua logica e passa o controle ao proximo step.

Principais caracteristicas:

- **Zero dependencias** no modulo core (apenas Java 11)
- **Integracao nativa** com Spring Boot via autoconfiguracao
- **Steps composiveis** — steps compostos (condicional, loop, paralelo, retry, timeout, saga) implementam a mesma interface e podem ser combinados livremente

---

## Quick Start

### Dependencia Maven

```xml
<dependency>
    <groupId>io.github.conductor</groupId>
    <artifactId>conductor-core</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Para projetos Spring Boot, adicione tambem:

```xml
<dependency>
    <groupId>io.github.conductor</groupId>
    <artifactId>conductor-spring</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### Exemplo minimo

```java
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.Workflow;

// 1. Defina o Context — estado compartilhado entre steps
public class MeuContext {
    private String mensagem;

    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
}

// 2. Implemente o workflow
public class MeuWorkflow implements IWorkflow<String, MeuContext, String> {

    @Override
    public MeuContext createContext(String input) {
        MeuContext ctx = new MeuContext();
        ctx.setMensagem(input);
        return ctx;
    }

    @Override
    public Workflow<String, MeuContext, String> configure() {
        return Workflow.builder(this)
                .addStep(ctx -> ctx.setMensagem(ctx.getMensagem().toUpperCase()))
                .addStep(ctx -> ctx.setMensagem(ctx.getMensagem() + "!"))
                .build();
    }

    @Override
    public String buildOutput(MeuContext context) {
        return context.getMensagem();
    }
}

// 3. Execute
MeuWorkflow workflow = new MeuWorkflow();
String resultado = workflow.configure().run("hello");
// resultado: "HELLO!"
```

O modelo de tres genericos `<INPUT, CONTEXT, OUTPUT>` define:
- **INPUT** — dado de entrada do workflow
- **CONTEXT** — estado mutavel compartilhado entre todos os steps
- **OUTPUT** — resultado final produzido pelo workflow

---

## Modulos

| Modulo | Descricao | Dependencias |
|--------|-----------|--------------|
| **conductor-core** | Engine do workflow: interfaces, annotations e orquestrador | Nenhuma (zero deps) |
| **conductor-spring** | Autoconfiguracao para Spring Boot | core + Spring Boot (provided) |
| **conductor-diagram** | Geracao de fluxogramas Mermaid/PlantUML a partir de workflows | core |
| **conductor-sample** | Projeto exemplo com cenario de e-commerce | core + spring |

---

## Tipos de Step

Todo step composto implementa `IStepWorkflow<CONTEXT, OUTPUT>` — e um step como qualquer outro, composivel infinitamente.

### Sequential (padrao)

Steps adicionados via `addStep()` executam em sequencia. O Context e o canal de comunicacao entre eles.

```java
Workflow.builder(this)
        .addStep(stepA)
        .addStep(stepB)
        .addStep(stepC)
        .build();
```

### ConditionalStep

Executa um branch ou outro baseado em um `Predicate<CONTEXT>`.

```java
new ConditionalStep<>(
    ctx -> ctx.getValor() > 100,  // condicao
    stepSeValorAlto,               // branch true
    stepSeValorBaixo               // branch false (opcional)
);
```

### LoopStep

Executa um step repetidamente enquanto a condicao for verdadeira. Protecao contra loop infinito via `maxIterations`.

```java
new LoopStep<>(
    ctx -> !ctx.getFila().isEmpty(),  // condicao
    processarItemStep,                 // body
    100                                // maxIterations
);
```

### ParallelStep

Executa steps em paralelo via `CompletableFuture`. Estrategia de juncao: `ALL` (aguarda todos) ou `ANY` (primeiro que terminar).

```java
new ParallelStep<>(List.of(stepA, stepB, stepC));                  // ALL
new ParallelStep<>(List.of(stepA, stepB), JoinStrategy.ANY);       // ANY
```

### RetryStep

Envolve um step com politica de retry fixa ou exponencial.

```java
new RetryStep<>(
    stepInstavel,
    RetryPolicy.exponential(3, Duration.ofMillis(200))
);
```

Para retry seletivo por tipo de excecao:

```java
new RetryStep<>(
    stepInstavel,
    RetryPolicy.fixed(3, Duration.ofSeconds(1))
                .retryOn(IOException.class)
);
```

### TimeoutStep

Envolve um step com limite de tempo. Lanca `TimeoutStepException` se exceder.

```java
new TimeoutStep<>(stepLento, Duration.ofSeconds(5));
```

### SagaStep

Associa um step a um compensador. Em caso de falha posterior no workflow, compensadores sao executados na ordem inversa (LIFO).

```java
new SagaStep<>(
    criarPedidoStep,     // action
    cancelarPedidoStep   // compensador
);
```

---

## Geracao de Fluxogramas

<!-- TODO: atualizar quando conductor-diagram for implementado -->

O modulo `conductor-diagram` permite gerar diagramas visuais a partir da definicao de um workflow.

### Dependencia Maven

```xml
<dependency>
    <groupId>io.github.conductor</groupId>
    <artifactId>conductor-diagram</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### Uso

> **Nota:** Este modulo esta em desenvolvimento. A API sera documentada aqui quando a implementacao estiver disponivel.

<!-- TODO: adicionar exemplo programatico e output Mermaid quando conductor-diagram for implementado -->

---

## Exemplo Completo (conductor-sample)

O modulo `conductor-sample` demonstra todos os tipos de step em um cenario de e-commerce: processamento de pedido.

O fluxo passa por validacao, verificacao de estoque (condicional), processamento de pagamento, emissao de nota fiscal (com retry), integracao com logistica (com timeout), debito de estoque (com saga/compensacao), polling de rastreio (loop) e finalizacao.

### Como rodar

```bash
mvn spring-boot:run -pl conductor-sample
```

### Endpoint de teste

```bash
curl -X POST http://localhost:8080/pedidos/processar \
  -H "Content-Type: application/json" \
  -d '{"clienteId":"123","itens":[{"sku":"PROD-A","quantidade":2,"precoUnitario":49.90}]}'
```

Resposta esperada:

```json
{
  "pedidoId": "uuid",
  "status": "FINALIZADO",
  "stepsExecutados": ["ValidarPedido", "VerificarEstoque", "..."],
  "duracaoMs": 1234
}
```

---

## Build

```bash
# Build completo com testes
mvn clean verify

# Apenas o modulo core
mvn clean test -pl conductor-core

# Rodar uma classe de teste especifica
mvn clean test -pl conductor-core -Dtest=WorkflowTest

# Rodar um metodo de teste especifico
mvn clean test -pl conductor-core -Dtest=WorkflowTest#shouldExecuteStepsSequentially
```

---

## Licenca

Este projeto esta licenciado sob a [Apache License, Version 2.0](https://www.apache.org/licenses/LICENSE-2.0).
