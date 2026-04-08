# TASKS.md — Conductor Implementation Plan

## Fase 2.5 — Tipos de Step Compostos

### 2.5.1 — ConditionalStep
- [x] Criar `ConditionalStep<CONTEXT, OUTPUT>` com `Predicate`, `trueBranch`, `falseBranch` (M)
- [x] Testes unitários do ConditionalStep (S)

### 2.5.2 — LoopStep
- [x] Criar `LoopStep<CONTEXT, OUTPUT>` com `Predicate`, `body`, `maxIterations` (M)
- [x] Criar `MaxIterationsExceededException` no pacote `exception` (S)
- [x] Testes unitários do LoopStep (S)

### 2.5.3 — ParallelStep
- [x] Criar enum `JoinStrategy` (`ALL`, `ANY`) no pacote `step.composite` (S)
- [x] Criar `ParallelStep<CONTEXT, OUTPUT>` — recebe `List<IStepWorkflow>`, `JoinStrategy`, e `Executor` opcional (default `ForkJoinPool.commonPool()`) (L)
- [x] Implementar fork de contexto: cada branch recebe uma cópia/derivação do contexto para evitar race conditions (M)
- [x] Implementar merge de contexto: após join, consolidar resultados dos forks no contexto principal (M)
- [x] Implementar estratégia `ALL` — `CompletableFuture.allOf()`, aguarda todos os branches (M)
- [x] Implementar estratégia `ANY` — `CompletableFuture.anyOf()`, retorna quando o primeiro branch completa (M)
- [x] Tratamento de exceções: se um branch falhar, propagar exceção (ALL: após aguardar todos; ANY: imediata) (M)
- [x] Getters: `getSteps()`, `getJoinStrategy()`, `getExecutor()` com coleção unmodifiable (S)
- [x] Validações: `Objects.requireNonNull` para steps e strategy; lista não pode ser vazia (S)
- [x] Testes unitários — execução ALL com múltiplos steps (M)
- [x] Testes unitários — execução ANY retorna no primeiro (M)
- [x] Testes unitários — propagação de exceção em branch paralelo (S)
- [x] Testes unitários — validações de construtor (null, lista vazia) (S)
- [x] Testes unitários — executor customizado é utilizado (S)

### 2.5.4 — RetryStep
- [x] Criar `RetryPolicy` (classe imutável) com factory methods `fixed(maxAttempts, delay)` e `exponential(maxAttempts, baseDelay)` (M)
- [x] Implementar `retryOn(Class<? extends Exception>...)` em `RetryPolicy` para retry seletivo (só retenta para exceções listadas; se vazio, retenta para qualquer exceção) (M)
- [x] Criar `RetryStep<CONTEXT, OUTPUT>` — envolve um step com a `RetryPolicy` (M)
- [x] Implementar lógica de retry com delay via `Thread.sleep` — respeitar `fixed` vs `exponential` (backoff = baseDelay * 2^attempt) (M)
- [x] Se todas as tentativas falharem, lançar a última exceção original (não wrapper) (S)
- [x] Getters: `getDelegate()`, `getRetryPolicy()` (S)
- [x] Validações: `Objects.requireNonNull` para step e policy; maxAttempts >= 1; delay não-negativo (S)
- [x] Testes unitários — retry com sucesso na N-ésima tentativa (S)
- [x] Testes unitários — todas as tentativas falham, lança última exceção (S)
- [x] Testes unitários — política exponencial aplica backoff crescente (M)
- [x] Testes unitários — `retryOn` filtra exceções corretamente (só retenta para tipos listados) (M)
- [x] Testes unitários �� validações de construtor e factory methods (S)

### 2.5.5 — TimeoutStep
- [x] Criar `TimeoutStepException` no pacote `exception` — inclui `Duration` configurado e descrição do step (S)
- [x] Criar `TimeoutStep<CONTEXT, OUTPUT>` — envolve um step com `Duration` de timeout (M)
- [x] Implementar execução via `CompletableFuture` + `ExecutorService` com `get(timeout, unit)` (M)
- [x] Em caso de timeout, lançar `TimeoutStepException`; em caso de exceção no step, propagar exceção original (unwrap `ExecutionException`) (M)
- [x] Executor configurável via construtor (default: cached thread pool interno) (S)
- [x] Getters: `getDelegate()`, `getTimeout()` (S)
- [x] Validações: `Objects.requireNonNull` para step e duration; duration deve ser positiva (S)
- [x] Testes unitários — step completa dentro do timeout (S)
- [x] Testes unitários — step excede timeout, lança `TimeoutStepException` (M)
- [x] Testes unitários — step lança exceção, propaga exceção original (não `TimeoutStepException`) (S)
- [x] Testes unitários — validações de construtor (S)

### 2.5.7 — SagaStep
- [x] Criar `SagaStep<CONTEXT, OUTPUT>` — associa step principal (`action`) a step compensador (`compensation`) (M)
- [x] Implementar `execute()` que executa o `action` e registra o `compensation` para uso posterior (S)
- [x] Criar `SagaWorkflow` ou modificar `Workflow.run()` para manter pilha de compensadores de `SagaStep`s executados com sucesso (L)
- [x] Implementar lógica de compensação: em caso de falha em qualquer step do workflow, executar compensadores na ordem inversa (LIFO) (L)
- [x] Tratamento de exceções em compensadores: se um compensador falhar, continuar executando os restantes e agregar exceções (M)
- [x] Getters: `getAction()`, `getCompensation()` (S)
- [x] Validações: `Objects.requireNonNull` para action e compensation (S)
- [x] Testes unitários — execução normal sem falha, compensadores não são chamados (S)
- [x] Testes unitários — falha após SagaSteps, compensadores executados em ordem LIFO (M)
- [x] Testes unitários — múltiplos SagaSteps, apenas os executados com sucesso são compensados (M)
- [x] Testes unitários — compensador falha, restantes ainda executam (M)
- [x] Testes unitários — validações de construtor (S)

### 2.5.9 — Testes de integração dos compostos
- [x] Teste: `RetryStep` envolvendo um `TimeoutStep` — retry quando timeout ocorre (M)
- [x] Teste: `ConditionalStep` com branches que contêm `LoopStep` (M)
- [x] Teste: `ParallelStep` com branches que contêm `ConditionalStep` e `RetryStep` (L)
- [x] Teste: `SagaStep` cujo action é um `ParallelStep` — compensação funciona corretamente (L)
- [x] Teste: `LoopStep` cujo body é um `ConditionalStep` com `RetryStep` em um dos branches (M)
- [x] Teste: workflow completo com todos os tipos de step compostos combinados (cenário e-commerce simplificado) (L)
