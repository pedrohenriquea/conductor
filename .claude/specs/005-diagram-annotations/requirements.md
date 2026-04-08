# Spec 005: Diagram Annotations — Human-Readable Labels for Steps

## Objetivo

Permitir que steps exibam labels descritivos nos diagramas gerados (PlantUML/Mermaid)
em vez de nomes de classe crus como `[Conditional] ConditionalStep` ou `[Loop] LoopStep`.

## Problema Atual

O `StepNameResolver` no modulo `conductor-diagram` resolve nomes de steps usando:
1. Prefixo baseado no tipo composto: `[Conditional]`, `[Loop]`, `[Retry 3x]`, etc.
2. `getClass().getSimpleName()` como nome base
3. Fallback `Step N` para lambdas/proxies

Isso produz labels pouco informativos nos diagramas:
- `if ([Conditional] ConditionalStep?) then (sim)` — deveria ser `if (Estoque disponivel?) then (sim)`
- `while ([Loop] LoopStep?) ` — deveria ser `while (Rastreio pendente?)`
- Steps wrapper (`RetryStep`, `TimeoutStep`, `SagaStep`) mostram o nome do wrapper em vez do delegate

Steps implementados como classes dedicadas (ex: `ValidarPedidoStep`) ja sao razoavelmente
descritivos, mas steps compostos criados inline no `configure()` perdem todo o contexto.

## Solucao Proposta

Duas abordagens complementares para cobrir todos os cenarios:

### 1. Annotation `@StepLabel` (para classes dedicadas)

```java
package io.github.conductor.core.annotation;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface StepLabel {
    String value();
}
```

Uso:
```java
@StepLabel("Validar Pedido")
public class ValidarPedidoStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> { ... }
```

A annotation vive em `conductor-core` (pacote `io.github.conductor.core.annotation`),
mantendo zero dependencias externas (annotations sao parte do Java SE).

### 2. Campo `description` nos composite steps (para steps criados inline)

Cada composite step (`ConditionalStep`, `LoopStep`, `ParallelStep`, `RetryStep`,
`TimeoutStep`, `SagaStep`) ganha um campo opcional `description` (String, nullable)
acessivel via `getDescription()`.

Como os composite steps sao `final` e imutaveis, o campo eh definido via:
- Construtor adicional com `description` como ultimo parametro
- Factory method estatico `withDescription(String)` que retorna nova instancia (copia com label)

Uso:
```java
var verificarEstoque = new ConditionalStep<>(
    ctx -> estoqueDisponivel(ctx),
    reservarEstoqueStep,
    notificarFaltaEstoqueStep,
    "Estoque disponivel"               // description
);

var rastreioLoop = new LoopStep<>(
    ctx -> !"POSTADO".equals(ctx.getRastreioStatus()),
    atualizarRastreioStep,
    10,
    "Rastreio pendente"                 // description
);
```

### 3. Interface `IDescribableStep` (contrato para description)

Para que o `StepNameResolver` possa checar descriptions de forma uniforme sem
fazer instanceof para cada composite step:

```java
package io.github.conductor.core;

public interface IDescribableStep {
    /**
     * Returns an optional human-readable description for this step,
     * used as a display label in diagrams.
     *
     * @return the description, or {@code null} if not set
     */
    String getDescription();
}
```

Todos os composite steps implementam `IDescribableStep`.

### 4. Atualizar `StepNameResolver` (conductor-diagram)

Nova prioridade de resolucao:
1. Se o step implementa `IDescribableStep` e `getDescription() != null` -> usa a description
2. Se a classe do step tem `@StepLabel` -> usa o valor da annotation
3. Fallback: comportamento atual (simpleName com prefixo de tipo)

Para composite steps que sao wrappers (RetryStep, TimeoutStep, SagaStep), quando
nao tem description, o resolver deve usar o nome do **delegate** em vez do wrapper.
Isso ja acontece parcialmente no `PlantUMLRenderer` que chama `renderStep(step.getDelegate())`
mas nao no `StepNameResolver.resolve()`.

### 5. Atualizar renderers

O `PlantUMLRenderer` e o `WorkflowAnalyzer` (que alimenta o `MermaidRenderer`) devem
consumir os labels resolvidos pelo `StepNameResolver` atualizado. Na pratica, o
`StepNameResolver` ja eh o ponto central — as mudancas nele propagam para ambos.

Ponto de atencao no `PlantUMLRenderer`:
- `renderConditional` usa `nameResolver.resolve(step)` para o label do `if(...)` — deve
  passar a usar a description do ConditionalStep em vez de `[Conditional] ConditionalStep`
- `renderLoop` usa `nameResolver.resolve(step)` para o label do `while(...)` — idem

## Output esperado nos diagramas

### PlantUML — Antes:
```
if ([Conditional] ConditionalStep?) then (sim)
  :ReservarEstoqueStep;
else (nao)
  :NotificarFaltaEstoqueStep;
endif
while ([Loop] LoopStep?)
  :AtualizarRastreioStep;
endwhile
```

### PlantUML — Depois:
```
if (Estoque disponivel?) then (sim)
  :Reservar Estoque;
else (nao)
  :Notificar Falta Estoque;
endif
while (Rastreio pendente?)
  :Atualizar Rastreio;
endwhile
```

### Mermaid — Antes:
```
C1{[Conditional] ConditionalStep}
```

### Mermaid — Depois:
```
C1{Estoque disponivel}
```

## Restricoes

- `conductor-core` continua com zero dependencias externas (annotations sao Java SE)
- A annotation `@StepLabel` e a interface `IDescribableStep` vivem em `conductor-core`
- O `StepNameResolver` atualizado vive em `conductor-diagram`
- A description eh opcional — steps sem annotation e sem description mantêm o comportamento atual
- Composite steps permanecem `final` e imutaveis
- Todos os novos construtores sao aditivos (nao quebram API existente)

## Atualizacao do conductor-sample

O `OrderProcessingWorkflow` deve ser atualizado para:
1. Adicionar `@StepLabel` em todos os step classes (ex: `@StepLabel("Validar Pedido")`)
2. Adicionar descriptions nos composite steps criados inline
3. O diagrama gerado pelo `DiagramGeneratorRunner` deve refletir as labels descritivas

## Testes

- Testar `@StepLabel` resolve corretamente no `StepNameResolver`
- Testar `IDescribableStep.getDescription()` tem prioridade sobre `@StepLabel`
- Testar fallback para comportamento atual quando nenhum label eh definido
- Testar cada composite step com e sem description
- Testar `PlantUMLRenderer` e `MermaidRenderer` produzem output correto com labels
- Testar compatibilidade retroativa: workflows existentes sem labels continuam funcionando
