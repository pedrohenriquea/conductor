# Spec: conductor-diagram — Geracao de Fluxogramas

## Objetivo
Implementar o modulo `conductor-diagram` para gerar diagramas visuais (Mermaid e PlantUML)
a partir de instancias de `Workflow`, permitindo documentar e visualizar fluxos de negocio
de forma automatica.

O usuario deve conseguir gerar um diagrama com um unico comando, sem configuracao complexa.

## API Publica

### DiagramGenerator (classe principal)

Ponto de entrada unico e simples. Recebe um `Workflow` e produz o diagrama como `String`.

```java
DiagramGenerator generator = new DiagramGenerator();

// Gerar Mermaid
String mermaid = generator.mermaid(workflow);

// Gerar PlantUML
String plantuml = generator.plantuml(workflow);
```

### DiagramFormat (enum)

Alternativa generica para quem quiser parametrizar o formato:

```java
String diagram = generator.generate(workflow, DiagramFormat.MERMAID);
String diagram = generator.generate(workflow, DiagramFormat.PLANTUML);
```

### Comando simples (static helper)

Para uso rapido em uma unica linha:

```java
String mermaid = DiagramGenerator.toMermaid(workflow);
String plantuml = DiagramGenerator.toPlantUML(workflow);
```

## Introspeccao dos Steps

O gerador deve percorrer recursivamente a arvore de steps do `Workflow` via `getSteps()`
e identificar cada tipo composto pelos getters de introspeccao ja existentes:

| Step | Getters | Representacao no diagrama |
|------|---------|--------------------------|
| Sequential (step simples) | — | Retangulo com nome da classe |
| ConditionalStep | `getCondition()`, `getTrueBranch()`, `getFalseBranch()` | Losango (decision) com dois branches |
| LoopStep | `getCondition()`, `getBody()`, `getMaxIterations()` | Seta de retorno (loop) com label da condicao |
| ParallelStep | `getSteps()`, `getJoinStrategy()` | Fork/join com branches paralelos |
| RetryStep | `getDelegate()`, `getRetryPolicy()` | Retangulo com anotacao "retry Nx" |
| TimeoutStep | `getDelegate()`, `getTimeout()` | Retangulo com anotacao "timeout Xs" |
| SagaStep | `getAction()`, `getCompensation()` | Retangulo com seta pontilhada para compensador |

## Nomeacao dos Nodes

- Se o step for uma instancia nomeavel (classe concreta com nome descritivo), usar `step.getClass().getSimpleName()` como label
- Se for lambda/proxy, usar label generico: "Step 1", "Step 2", etc.
- Steps compostos devem ter label prefixado pelo tipo: "[Conditional]", "[Loop]", "[Parallel]", "[Retry 3x]", "[Timeout 5s]", "[Saga]"

## Output Mermaid

Formato `flowchart TD` (top-down). Exemplo esperado para um workflow com ConditionalStep:

```mermaid
flowchart TD
    Start([Inicio]) --> Step1[ValidarPedido]
    Step1 --> Cond1{EstoqueDisponivel?}
    Cond1 -->|Sim| Step2[ReservarEstoque]
    Cond1 -->|Nao| Step3[NotificarFalta]
    Step2 --> Step4[ProcessarPagamento]
    Step3 --> Step4
    Step4 --> End([Fim])
```

### Regras Mermaid
- Usar `([texto])` para inicio/fim (stadium shape)
- Usar `[texto]` para steps normais (retangulo)
- Usar `{texto}` para condicoes (losango)
- Usar `-->|label|` para edges com label
- Gerar IDs unicos para cada node (ex: `S1`, `S2`, `C1`, `P1`)
- ParallelStep: representar como fork/join com todos os branches saindo do mesmo node

## Output PlantUML

Formato `@startuml ... @enduml` com sintaxe de activity diagram.

### Regras PlantUML
- Usar `start` / `stop`
- Usar `:NomeDoStep;` para steps normais
- Usar `if (condicao?) then (sim) ... else (nao) ... endif` para ConditionalStep
- Usar `while (condicao?) ... endwhile` para LoopStep
- Usar `fork ... fork again ... end fork` para ParallelStep
- Anotar RetryStep, TimeoutStep e SagaStep com `note right`

## Composicao Recursiva

Steps compostos podem conter outros steps compostos. O gerador deve ser recursivo:
- Um `ParallelStep` contendo `ConditionalStep` em um branch deve renderizar
  o fork com um losango dentro de um dos branches
- Um `RetryStep` envolvendo um `TimeoutStep` deve mostrar as duas anotacoes

## Restricoes

- Zero dependencias externas (string concatenation/StringBuilder apenas)
- Pacote: `io.github.conductor.diagram`
- O modulo so depende de `conductor-core` (ja configurado no pom.xml)
- Javadoc em todas as classes e metodos publicos
- Minimo 80% de cobertura de testes

## Testes

### Unitarios
- Workflow vazio (deve lancar excecao ou gerar diagrama minimo start/end)
- Workflow com steps sequenciais simples
- Workflow com ConditionalStep (com e sem falseBranch)
- Workflow com LoopStep
- Workflow com ParallelStep (ALL e ANY)
- Workflow com RetryStep (verificar anotacao de tentativas)
- Workflow com TimeoutStep (verificar anotacao de duracao)
- Workflow com SagaStep (verificar compensador)
- Composicao profunda: ParallelStep com ConditionalStep dentro
- Validar que output Mermaid e parseavel (contem `flowchart TD`, nodes, edges)
- Validar que output PlantUML e parseavel (contem `@startuml`, `@enduml`)

### Integracao
- Gerar diagrama do OrderProcessingWorkflow do conductor-sample e validar
  que contem todos os steps esperados
