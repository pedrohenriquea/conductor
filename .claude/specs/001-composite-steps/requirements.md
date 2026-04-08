# Spec: Composite Steps

## Objetivo
Implementar steps compostos que estendem o modelo de execução do Conductor
além da execução sequencial simples.

## Steps a implementar

### ConditionalStep ✅
- Avalia `Predicate<CONTEXT>` em runtime
- Executa `trueBranch` ou `falseBranch` (opcional, no-op se ausente)
- Pacote: `io.github.conductor.core.step.composite`

### LoopStep ✅
- Executa body enquanto `Predicate<CONTEXT>` for true
- Proteção via `maxIterations` (default 1000)
- Lança `MaxIterationsExceededException` ao exceder

### RetryStep
- Envolve um step com política de retry
- `RetryPolicy` com factory methods: `fixed(maxAttempts, delay)`, `exponential(maxAttempts, baseDelay)`
- Suporte a `retryOn(Class<? extends Exception>...)` para retry seletivo
- Lança a última exceção se todas as tentativas falharem

### TimeoutStep
- Envolve um step com limite de tempo (`Duration`)
- Usa `CompletableFuture` + `ExecutorService` para execução com timeout
- Lança `TimeoutStepException` com info do step e tempo configurado

### SagaStep
- Associa um step principal a um step compensador
- O Workflow mantém pilha de compensadores executados com sucesso
- Em caso de falha: executa compensadores na ordem inversa (LIFO)

### ParallelStep
- Executa lista de steps em paralelo via `CompletableFuture`
- `JoinStrategy.ALL` (aguarda todos) ou `JoinStrategy.ANY` (primeiro)
- Context é forked por branch e merged após join
- Executor configurável (default: ForkJoinPool.commonPool)

## Invariante
Todo step composto implementa `IStepWorkflow<CONTEXT, OUTPUT>` — é um step como qualquer outro.
