# TASKS.md — Spec 005: Diagram Annotations

## Fase 5 — Labels Descritivos para Diagramas

### 5.1 — Annotation @StepLabel (conductor-core)
- [ ] Criar pacote `io.github.conductor.core.annotation` e annotation `@StepLabel` com `@Retention(RUNTIME)` e `@Target(TYPE)`, campo `String value()` (S)
- [ ] Adicionar Javadoc completo na annotation com exemplo de uso (S)
- [ ] Teste unitario: verificar que `@StepLabel` eh acessivel via reflexao em runtime (S)

### 5.2 — Interface IDescribableStep (conductor-core)
- [ ] Criar `IDescribableStep` em `io.github.conductor.core` com metodo `String getDescription()` e Javadoc (S)
- [ ] Teste unitario: validar contrato da interface com implementacao anonima (S)

### 5.3 — Campo description nos Composite Steps (conductor-core)
- [ ] Adicionar campo `private final String description` em `ConditionalStep` — novo construtor com `description` como ultimo parametro, manter construtores existentes delegando com `description = null` (M)
- [ ] Adicionar campo `private final String description` em `LoopStep` — novo construtor com `description`, construtores existentes delegam com `null` (M)
- [ ] Adicionar campo `private final String description` em `ParallelStep` — novo construtor com `description`, construtores existentes delegam com `null` (M)
- [ ] Adicionar campo `private final String description` em `RetryStep` — novo construtor com `description`, construtor existente delega com `null` (S)
- [ ] Adicionar campo `private final String description` em `TimeoutStep` — novo construtor com `description`, construtores existentes delegam com `null` (S)
- [ ] Adicionar campo `private final String description` em `SagaStep` — novo construtor com `description`, construtor existente delega com `null` (S)
- [ ] Implementar `IDescribableStep` em todos os 6 composite steps — retornar `description` no `getDescription()` (S)
- [ ] Testes unitarios: cada composite step com description nao-nula retorna corretamente via `getDescription()` (S)
- [ ] Testes unitarios: cada composite step sem description (construtores antigos) retorna `null` via `getDescription()` (S)
- [ ] Testes unitarios: verificar que construtores existentes continuam funcionando sem quebra de API (S)

### 5.4 — Atualizar StepNameResolver (conductor-diagram)
- [ ] Refatorar `resolve()` para checar `IDescribableStep.getDescription()` primeiro (prioridade 1) (M)
- [ ] Adicionar checagem de `@StepLabel` via reflexao como prioridade 2 (M)
- [ ] Manter comportamento atual (simpleName + prefixo) como fallback prioridade 3 (S)
- [ ] Para composite steps wrapper (RetryStep, TimeoutStep, SagaStep) sem description: resolver nome do delegate em vez do wrapper — depende de 5.3 (M)
- [ ] Teste unitario: step com `@StepLabel` resolve para o valor da annotation (S)
- [ ] Teste unitario: step com `IDescribableStep.getDescription()` tem prioridade sobre `@StepLabel` (S)
- [ ] Teste unitario: step sem label nem description usa fallback (simpleName) (S)
- [ ] Teste unitario: lambda/proxy sem label usa fallback `Step N` (S)
- [ ] Teste unitario: `ConditionalStep` com description resolve para a description (sem prefixo `[Conditional]`) (S)
- [ ] Teste unitario: `LoopStep` com description resolve para a description (sem prefixo `[Loop]`) (S)
- [ ] Teste unitario: `RetryStep` sem description resolve para nome do delegate com info de retry (S)
- [ ] Teste unitario: `TimeoutStep` sem description resolve para nome do delegate com info de timeout (S)

### 5.5 — Atualizar renderers (conductor-diagram)
- [ ] Verificar que `PlantUMLRenderer.renderConditional()` usa o label resolvido pelo `StepNameResolver` atualizado — ajustar se necessario (S)
- [ ] Verificar que `PlantUMLRenderer.renderLoop()` usa o label resolvido corretamente (S)
- [ ] Teste de integracao: `PlantUMLRenderer.render(Workflow)` com composite steps descritos produz output com labels descritivos em vez de nomes de classe (M)
- [ ] Teste de integracao: `MermaidRenderer.render(DiagramModel)` via `WorkflowAnalyzer` com composite steps descritos produz output com labels descritivos (M)
- [ ] Teste de regressao: workflow sem nenhum label/description gera output identico ao atual (M)

### 5.6 — Atualizar conductor-sample
- [x] Adicionar `@StepLabel` em todos os 11 step classes do sample: `ValidarPedidoStep` ("Validar Pedido"), `ReservarEstoqueStep` ("Reservar Estoque"), `NotificarFaltaEstoqueStep` ("Notificar Falta de Estoque"), `ProcessarPagamentoStep` ("Processar Pagamento"), `NotificarClienteStep` ("Notificar Cliente"), `EmitirNotaFiscalStep` ("Emitir Nota Fiscal"), `IntegrarLogisticaStep` ("Integrar Logistica"), `DebitarEstoqueStep` ("Debitar Estoque"), `EstornarEstoqueStep` ("Estornar Estoque"), `AtualizarRastreioStep` ("Atualizar Rastreio"), `FinalizarPedidoStep` ("Finalizar Pedido") (M)
- [x] Adicionar description nos composite steps inline do `OrderProcessingWorkflow.configure()`: `ConditionalStep` ("Estoque disponivel"), `LoopStep` ("Rastreio pendente") (S)
- [x] Executar `DiagramGeneratorRunner` e validar que o diagrama gerado usa labels descritivos (S)
