# Spec: conductor-sample — Order Processing Workflow

## Objetivo
Projeto Spring Boot executável que demonstra todos os tipos de step do Conductor
em um cenário realista de e-commerce: processamento de pedido.

## Domínio

### Pedido
- id (String, UUID gerado)
- clienteId (String)
- itens (List<ItemPedido>)
- status (StatusPedido)
- valorTotal (BigDecimal, calculado)

### ItemPedido
- sku (String)
- quantidade (int)
- precoUnitario (BigDecimal)

### StatusPedido (enum)
RECEBIDO, VALIDADO, PAGAMENTO_PROCESSADO, NOTA_EMITIDA, EM_LOGISTICA,
ESTOQUE_DEBITADO, RASTREIO_POSTADO, FINALIZADO, CANCELADO, FALTA_ESTOQUE

### PedidoContext
Context tipado com campos: pedido, stepsExecutados (List<String>), mensagens (List<String>)

## Fluxo do Workflow

```
1. [Sequential]   ValidarPedidoStep         — valida itens, clienteId
2. [Conditional]  VerificarEstoqueStep       — estoque ok? reservar : notificar falta
3. [Sequential]   ProcessarPagamentoStep     — chama PagamentoServiceStub
4. [Sequential]   NotificarClienteStep       — loga e-mail enviado
5. [Retry 3x]     EmitirNotaFiscalStep       — chama NotaFiscalServiceStub (falha 30%)
6. [Timeout 5s]   IntegrarLogisticaStep      — chama LogisticaServiceStub (delay variável)
7. [Saga]         DebitarEstoqueStep          — debita estoque, compensador: estornar
8. [Loop max 10]  AtualizarRastreioStep      — polling até POSTADO (3ª tentativa)
9. [Sequential]   FinalizarPedidoStep        — status FINALIZADO, salva no repo
```

## Stubs de Infraestrutura (tudo em memória)

| Stub                    | Comportamento                                             |
|-------------------------|-----------------------------------------------------------|
| InMemoryPedidoRepository | Map<id, Pedido>, save/findById                           |
| InMemoryEstoqueRepository| Map<sku, qtd>, inicializado com dados de teste           |
| PagamentoServiceStub     | Falha aleatória 20%                                      |
| NotaFiscalServiceStub    | Falha aleatória 30%, latência 100-300ms                  |
| LogisticaServiceStub     | Delay aleatório 1-8s (para testar timeout)               |
| RastreioServiceStub      | Retorna PENDENTE nas 2 primeiras, POSTADO na 3ª chamada  |

## Endpoint REST

### POST /pedidos/processar
```json
// Request
{ "clienteId": "123", "itens": [{"sku": "PROD-A", "quantidade": 2, "precoUnitario": 49.90}] }

// Response
{ "pedidoId": "uuid", "status": "FINALIZADO", "stepsExecutados": [...], "duracaoMs": 1234 }
```

### GET /pedidos/{id}
Retorna o pedido salvo no InMemoryPedidoRepository.

## Cenários de Teste

1. **Happy path** — pedido válido, estoque ok, pagamento ok, tudo funciona
2. **Estoque insuficiente** — deve parar com status FALTA_ESTOQUE
3. **Pagamento falha** — após retries esgotados, lança exceção
4. **Timeout logística** — LogisticaServiceStub demora > 5s, lança TimeoutStepException
