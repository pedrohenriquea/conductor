# Tasks — conductor-sample

## 1 — Dominio

- [x] 1.1 Criar `StatusPedido` enum em `io.github.conductor.sample.domain` — valores: RECEBIDO, VALIDADO, PAGAMENTO_PROCESSADO, NOTA_EMITIDA, EM_LOGISTICA, ESTOQUE_DEBITADO, RASTREIO_POSTADO, FINALIZADO, CANCELADO, FALTA_ESTOQUE (S)
- [x] 1.2 Criar `ItemPedido` record/classe em `io.github.conductor.sample.domain` — campos: sku (String), quantidade (int), precoUnitario (BigDecimal). Validar sku nao nulo e quantidade > 0 (S)
- [x] 1.3 Criar `Pedido` classe em `io.github.conductor.sample.domain` — campos: id (String, UUID gerado no construtor), clienteId (String), itens (List<ItemPedido>), status (StatusPedido, default RECEBIDO), valorTotal (BigDecimal, calculado como soma de quantidade * precoUnitario). Validar clienteId nao nulo e itens nao vazio (S)

## 2 — Context

- [x] 2.1 Criar `PedidoContext` classe em `io.github.conductor.sample.context` — campos: pedido (Pedido), stepsExecutados (List<String>), mensagens (List<String>), rastreioStatus (String, inicia como "PENDENTE"), rastreioChamadas (int, inicia 0), estoqueDisponivel (boolean). Metodos: addStep(String), addMensagem(String), incrementRastreioChamadas(). Deve ser o CONTEXT do workflow (M)

## 3 — Infraestrutura (stubs e repositorios in-memory)

- [x] 3.1 Criar `InMemoryPedidoRepository` em `io.github.conductor.sample.infra` — Map<String, Pedido> em memoria, metodos save(Pedido) e findById(String) retornando Optional<Pedido>. Registrar como @Component (S)
- [x] 3.2 Criar `InMemoryEstoqueRepository` em `io.github.conductor.sample.infra` — Map<String, Integer> com estoque por SKU, inicializado via @PostConstruct com dados de teste (ex: "PROD-A"=100, "PROD-B"=50, "PROD-C"=0). Metodos: verificarDisponibilidade(String sku, int qtd) retorna boolean, reservar(String sku, int qtd), debitar(String sku, int qtd), estornar(String sku, int qtd). Registrar como @Component (M)
- [x] 3.3 Criar `PagamentoServiceStub` em `io.github.conductor.sample.infra` — metodo processar(Pedido) que falha aleatoriamente 20% das vezes lancando RuntimeException("Falha no gateway de pagamento"). Registrar como @Component (S)
- [x] 3.4 Criar `NotaFiscalServiceStub` em `io.github.conductor.sample.infra` — metodo emitir(Pedido) que falha aleatoriamente 30% das vezes lancando RuntimeException("Servico de NF indisponivel"), com latencia simulada de 100-300ms via Thread.sleep. Registrar como @Component (S)
- [x] 3.5 Criar `LogisticaServiceStub` em `io.github.conductor.sample.infra` — metodo integrar(Pedido) que aplica delay aleatorio entre 1-8s via Thread.sleep (para testar timeout de 5s). Registrar como @Component (S)
- [x] 3.6 Criar `RastreioServiceStub` em `io.github.conductor.sample.infra` — metodo consultarStatus(String pedidoId) que retorna "PENDENTE" nas 2 primeiras chamadas e "POSTADO" a partir da 3a. Usar AtomicInteger interno por pedidoId (Map<String, AtomicInteger>) para contar chamadas. Registrar como @Component (S)

## 4 — Steps

- [x] 4.1 Criar `ValidarPedidoStep` em `io.github.conductor.sample.step` — implementa IStepWorkflow<PedidoContext, PedidoProcessadoResponse>. Valida que pedido tem itens e clienteId. Se invalido, lanca IllegalArgumentException. Se valido, seta status VALIDADO. Log: `[STEP] ValidarPedido iniciado/concluido | context: {pedidoId, qtdItens}`. Registrar como @Component (S)
- [x] 4.2 Criar `ReservarEstoqueStep` em `io.github.conductor.sample.step` — injeta InMemoryEstoqueRepository. Reserva estoque para cada item do pedido. Seta estoqueDisponivel=true no context. Log: `[STEP] ReservarEstoque iniciado/concluido | context: {pedidoId, itens}`. Registrar como @Component (S)
- [x] 4.3 Criar `NotificarFaltaEstoqueStep` em `io.github.conductor.sample.step` — seta status FALTA_ESTOQUE no pedido, seta estoqueDisponivel=false, adiciona mensagem ao context. Lanca RuntimeException("Estoque insuficiente") para interromper workflow. Log: `[STEP] NotificarFaltaEstoque iniciado/concluido | context: {pedidoId}`. Registrar como @Component (S)
- [x] 4.4 Criar `VerificarEstoqueStep` em `io.github.conductor.sample.step` — ConditionalStep montado no OrderProcessingWorkflow.configure(). Predicado: verifica InMemoryEstoqueRepository.verificarDisponibilidade para todos os itens. True branch: ReservarEstoqueStep. False branch: NotificarFaltaEstoqueStep (M)
- [x] 4.5 Criar `ProcessarPagamentoStep` em `io.github.conductor.sample.step` — injeta PagamentoServiceStub. Chama processar(pedido), seta status PAGAMENTO_PROCESSADO. Log: `[STEP] ProcessarPagamento iniciado/concluido | context: {pedidoId, valorTotal}`. Registrar como @Component (S)
- [x] 4.6 Criar `NotificarClienteStep` em `io.github.conductor.sample.step` — loga simulacao de envio de email. Adiciona mensagem "Email enviado para cliente X" ao context. Log: `[STEP] NotificarCliente iniciado/concluido | context: {pedidoId, clienteId}`. Registrar como @Component (S)
- [x] 4.7 Criar `EmitirNotaFiscalStep` em `io.github.conductor.sample.step` — injeta NotaFiscalServiceStub. Chama emitir(pedido), seta status NOTA_EMITIDA. Envolvido com RetryStep(3x, RetryPolicy.fixed(3, 500ms)) no workflow. Log: `[STEP] EmitirNotaFiscal iniciado/concluido | context: {pedidoId}`. Registrar como @Component (S)
- [x] 4.8 Criar `IntegrarLogisticaStep` em `io.github.conductor.sample.step` — injeta LogisticaServiceStub. Chama integrar(pedido), seta status EM_LOGISTICA. Envolvido com TimeoutStep(Duration.ofSeconds(5)) no workflow. Log: `[STEP] IntegrarLogistica iniciado/concluido | context: {pedidoId}`. Registrar como @Component (S)
- [x] 4.9 Criar `DebitarEstoqueStep` em `io.github.conductor.sample.step` — injeta InMemoryEstoqueRepository. Chama debitar(sku, qtd) para cada item. Seta status ESTOQUE_DEBITADO. Envolvido com SagaStep(debitarStep, estornarStep) no workflow. Log: `[STEP] DebitarEstoque iniciado/concluido | context: {pedidoId, itens}`. Registrar como @Component (S)
- [x] 4.10 Criar `EstornarEstoqueStep` em `io.github.conductor.sample.step` — injeta InMemoryEstoqueRepository. Chama estornar(sku, qtd) para cada item (compensador do SagaStep). Log: `[STEP] EstornarEstoque iniciado/concluido | context: {pedidoId}`. Registrar como @Component (S)
- [x] 4.11 Criar `AtualizarRastreioStep` em `io.github.conductor.sample.step` — injeta RastreioServiceStub. Chama consultarStatus(pedidoId), atualiza rastreioStatus e incrementa rastreioChamadas no context. Envolvido com LoopStep(ctx -> !"POSTADO".equals(ctx.getRastreioStatus()), step, 10) no workflow. Log: `[STEP] AtualizarRastreio iniciado/concluido | context: {pedidoId, rastreioStatus, chamada}`. Registrar como @Component (S)
- [x] 4.12 Criar `FinalizarPedidoStep` em `io.github.conductor.sample.step` — injeta InMemoryPedidoRepository. Seta status FINALIZADO, salva pedido no repositorio. Log: `[STEP] FinalizarPedido iniciado/concluido | context: {pedidoId, statusFinal}`. Registrar como @Component (S)

## 5 — DTO de resposta

- [x] 5.1 Criar `PedidoProcessadoResponse` record em `io.github.conductor.sample.dto` — campos: pedidoId (String), status (String), stepsExecutados (List<String>), duracaoMs (long). Sera o OUTPUT do workflow (S)
- [x] 5.2 Criar `ProcessarPedidoRequest` record em `io.github.conductor.sample.dto` — campos: clienteId (String), itens (List<ItemRequest> com sku, quantidade, precoUnitario). Sera o INPUT do workflow (S)

## 6 — Workflow

- [x] 6.1 Criar `OrderProcessingWorkflow` em `io.github.conductor.sample.workflow` — implementa IWorkflow<ProcessarPedidoRequest, PedidoContext, PedidoProcessadoResponse>. Injeta todos os steps via construtor. Monta os 9 steps com composite steps: ConditionalStep (estoque), RetryStep 3x (NF), TimeoutStep 5s (logística), SagaStep (débito/estorno), LoopStep max 10 (rastreio). Log: `[WORKFLOW] concluído em Xms | status: STATUS` (L)

## 7 — Controller REST

- [x] 7.1 Criar `PedidoController` em `io.github.conductor.sample.controller` — POST /pedidos/processar e GET /pedidos/{id}. @ExceptionHandler para RuntimeException retornando 500 (M)

## 8 — Testes de integracao

- [x] 8.1 OrderProcessingWorkflowHappyPathTest — happy path completo, status FINALIZADO, todos os steps executados (L)
- [x] 8.2 OrderProcessingEstoqueInsuficienteTest — sku PROD-C (estoque=0), para com "Estoque insuficiente" (M)
- [x] 8.3 OrderProcessingPagamentoFalhaTest — @MockBean sempre falha, "Falha no gateway de pagamento" (M)
- [x] 8.4 OrderProcessingTimeoutLogisticaTest — @MockBean com sleep 10s > timeout 5s, TimeoutStepException (M)
