# TASKS.md — conductor-diagram Implementation Plan

## Fase 4 — Geracao de Diagramas (conductor-diagram)

### 4.1 — Modelo interno de nodes e edges
- [x] Criar enum `DiagramFormat` com valores `MERMAID` e `PLANTUML` — no pacote `io.github.conductor.diagram` (S)
- [x] Criar enum `NodeType` com valores `START`, `END`, `STEP`, `CONDITION`, `FORK`, `JOIN` — representa a forma visual do node no diagrama (S)
- [x] Criar classe imutavel `DiagramNode` com campos: `id` (String), `label` (String), `type` (NodeType) — representa um node no grafo do diagrama (S)
- [x] Criar classe imutavel `DiagramEdge` com campos: `fromId` (String), `toId` (String), `label` (String opcional) — representa uma aresta entre dois nodes (S)
- [x] Criar classe `DiagramModel` que agrega `List<DiagramNode>` e `List<DiagramEdge>` — representa o grafo completo do workflow; metodos `addNode()`, `addEdge()`, `getNodes()`, `getEdges()` com colecoes unmodifiable nos getters (S)

### 4.2 — Nomeacao e deteccao de tipo dos steps
- [x] Criar classe `StepNameResolver` — resolve o label de um step: se classe concreta com nome descritivo, usa `getClass().getSimpleName()`; se lambda/proxy (nome contem `$$Lambda`, `$Proxy`, ou `getSimpleName()` vazio), usa fallback generico "Step N" com contador (M)
- [x] Implementar prefixo por tipo composto em `StepNameResolver`: `[Conditional]`, `[Loop]`, `[Parallel]`, `[Retry Nx]` (usando `getRetryPolicy().getMaxAttempts()`), `[Timeout Xs]` (usando `getTimeout().getSeconds()`), `[Saga]` (M)
- [x] Testes unitarios de `StepNameResolver` — classe concreta, lambda, cada tipo composto com prefixo correto (M)

### 4.3 — Construtor do DiagramModel a partir de Workflow (WorkflowAnalyzer)
- [x] Criar classe `WorkflowAnalyzer` com metodo `analyze(Workflow)` que retorna `DiagramModel` — percorre `workflow.getSteps()` recursivamente e monta o grafo (L)
- [x] Implementar geracao de IDs unicos por node via contador interno (ex: `S1`, `S2`, `C1`, `P1`, `J1`) com prefixo por tipo (S)
- [x] Implementar analise de step simples (nao-composto): gera node retangulo com label do `StepNameResolver` (S)
- [x] Implementar analise de `ConditionalStep`: gera node losango, edges para trueBranch (`Sim`) e falseBranch (`Nao`), reconecta ambos os branches ao proximo node (M)
- [x] Implementar analise de `ConditionalStep` sem falseBranch: edge direto do losango ao proximo node quando condicao e falsa (S)
- [x] Implementar analise de `LoopStep`: gera node para condicao, node para body, edge de retorno (loop-back) com label, edge de saida quando condicao e falsa (M)
- [x] Implementar analise de `ParallelStep`: gera node fork, nodes para cada branch (recursivo), node join; edges do fork para cada branch e de cada branch para o join (M)
- [x] Implementar analise de `RetryStep`: gera node para o delegate (recursivo) com anotacao "retry Nx" no label (S)
- [x] Implementar analise de `TimeoutStep`: gera node para o delegate (recursivo) com anotacao "timeout Xs" no label (S)
- [x] Implementar analise de `SagaStep`: gera node para o action (recursivo), node para compensation com edge pontilhado/anotado (M)
- [x] Implementar composicao recursiva: cada metodo de analise chama recursivamente `analyze` para sub-steps, permitindo aninhamento arbitrario (ex: `ParallelStep` contendo `ConditionalStep`) (M)
- [x] Testes unitarios de `WorkflowAnalyzer` — workflow com steps sequenciais simples (S)
- [x] Testes unitarios de `WorkflowAnalyzer` — workflow com `ConditionalStep` (com e sem falseBranch) (M)
- [x] Testes unitarios de `WorkflowAnalyzer` — workflow com `LoopStep` (S)
- [x] Testes unitarios de `WorkflowAnalyzer` — workflow com `ParallelStep` (ALL e ANY) (M)
- [x] Testes unitarios de `WorkflowAnalyzer` — workflow com `RetryStep`, `TimeoutStep`, `SagaStep` (M)
- [x] Teste unitario de `WorkflowAnalyzer` — composicao profunda: `ParallelStep` contendo `ConditionalStep` dentro de um branch (M)

### 4.4 — Renderer Mermaid
- [ ] Criar interface `IDiagramRenderer` com metodo `String render(DiagramModel model)` — contrato para renderizadores de diagrama (S)
- [ ] Criar classe `MermaidRenderer` implementando `IDiagramRenderer` — gera output no formato `flowchart TD` usando StringBuilder (M)
- [ ] Implementar renderizacao de nodes: `([texto])` para START/END, `[texto]` para STEP, `{texto}` para CONDITION, `[[texto]]` ou similar para FORK/JOIN (S)
- [ ] Implementar renderizacao de edges: `-->` para edges sem label, `-->|label|` para edges com label (S)
- [ ] Implementar geracao de node Start e node End automaticamente (S)
- [ ] Testes unitarios de `MermaidRenderer` — output contem `flowchart TD`, nodes e edges corretos para workflow sequencial (M)
- [ ] Testes unitarios de `MermaidRenderer` — `ConditionalStep` gera losango com branches `Sim`/`Nao` (S)
- [ ] Testes unitarios de `MermaidRenderer` — `ParallelStep` gera fork/join com branches saindo do mesmo node (S)
- [ ] Teste unitario de `MermaidRenderer` — output parseavel (contem `flowchart TD`, nenhuma linha vazia entre node e edge) (S)

### 4.5 — Renderer PlantUML
- [ ] Criar classe `PlantUMLRenderer` implementando `IDiagramRenderer` — gera output no formato `@startuml ... @enduml` com sintaxe activity diagram (M)
- [ ] Implementar renderizacao sequencial: `start`, `:NomeDoStep;`, `stop` (S)
- [ ] Implementar renderizacao de `ConditionalStep`: `if (condicao?) then (sim) ... else (nao) ... endif` (M)
- [ ] Implementar renderizacao de `LoopStep`: `while (condicao?) ... endwhile` (S)
- [ ] Implementar renderizacao de `ParallelStep`: `fork ... fork again ... end fork` (S)
- [ ] Implementar anotacoes para `RetryStep`, `TimeoutStep`, `SagaStep`: `note right` com informacao relevante (S)
- [ ] Testes unitarios de `PlantUMLRenderer` — output contem `@startuml` e `@enduml` para workflow sequencial (S)
- [ ] Testes unitarios de `PlantUMLRenderer` — `ConditionalStep` gera `if/then/else/endif` (S)
- [ ] Testes unitarios de `PlantUMLRenderer` — `LoopStep` gera `while/endwhile` (S)
- [ ] Testes unitarios de `PlantUMLRenderer` — `ParallelStep` gera `fork/fork again/end fork` (S)
- [ ] Testes unitarios de `PlantUMLRenderer` — `RetryStep`, `TimeoutStep`, `SagaStep` geram `note right` com anotacao (M)

### 4.6 — API publica (DiagramGenerator)
- [ ] Criar classe `DiagramGenerator` com metodos de instancia `mermaid(Workflow)` e `plantuml(Workflow)` que retornam `String` — orquestra `WorkflowAnalyzer` + renderer apropriado (M)
- [ ] Implementar metodo generico `generate(Workflow, DiagramFormat)` que seleciona o renderer pelo enum (S)
- [ ] Implementar static helpers `toMermaid(Workflow)` e `toPlantUML(Workflow)` para uso em uma unica linha (S)
- [ ] Validacoes: `Objects.requireNonNull` para workflow e format em todos os metodos publicos (S)
- [ ] Javadoc em `DiagramGenerator`, `DiagramFormat`, `IDiagramRenderer` e todas as classes publicas (S)
- [ ] Testes unitarios de `DiagramGenerator` — `mermaid()`, `plantuml()`, `generate()` e static helpers produzem output nao-vazio e correto (M)
- [ ] Teste unitario de `DiagramGenerator` — workflow nulo lanca `NullPointerException` (S)

### 4.7 — Testes de integracao e cobertura
- [ ] Teste de integracao: workflow completo com todos os 7 tipos de step compostos — gerar Mermaid e validar que contem todos os nodes esperados (L)
- [ ] Teste de integracao: workflow completo com todos os 7 tipos de step compostos — gerar PlantUML e validar que contem todos os nodes esperados (L)
- [ ] Teste de integracao: composicao profunda (3+ niveis) — `RetryStep` envolvendo `TimeoutStep` envolvendo `ConditionalStep` — verificar output recursivo correto em ambos os formatos (M)
- [ ] Verificar cobertura minima de 80% com `mvn clean verify -pl conductor-diagram` (S)
