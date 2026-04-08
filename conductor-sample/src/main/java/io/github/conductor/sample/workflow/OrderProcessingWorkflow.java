package io.github.conductor.sample.workflow;

import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.RetryPolicy;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.ItemPedido;
import io.github.conductor.sample.domain.Pedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.dto.ProcessarPedidoRequest;
import io.github.conductor.sample.infra.InMemoryEstoqueRepository;
import io.github.conductor.sample.step.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.stream.Collectors;

@Component
public class OrderProcessingWorkflow implements IWorkflow<ProcessarPedidoRequest, PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(OrderProcessingWorkflow.class);

    private final ValidarPedidoStep validarPedidoStep;
    private final ReservarEstoqueStep reservarEstoqueStep;
    private final NotificarFaltaEstoqueStep notificarFaltaEstoqueStep;
    private final ProcessarPagamentoStep processarPagamentoStep;
    private final NotificarClienteStep notificarClienteStep;
    private final EmitirNotaFiscalStep emitirNotaFiscalStep;
    private final IntegrarLogisticaStep integrarLogisticaStep;
    private final DebitarEstoqueStep debitarEstoqueStep;
    private final EstornarEstoqueStep estornarEstoqueStep;
    private final AtualizarRastreioStep atualizarRastreioStep;
    private final FinalizarPedidoStep finalizarPedidoStep;
    private final InMemoryEstoqueRepository estoqueRepository;

    public OrderProcessingWorkflow(
            ValidarPedidoStep validarPedidoStep,
            ReservarEstoqueStep reservarEstoqueStep,
            NotificarFaltaEstoqueStep notificarFaltaEstoqueStep,
            ProcessarPagamentoStep processarPagamentoStep,
            NotificarClienteStep notificarClienteStep,
            EmitirNotaFiscalStep emitirNotaFiscalStep,
            IntegrarLogisticaStep integrarLogisticaStep,
            DebitarEstoqueStep debitarEstoqueStep,
            EstornarEstoqueStep estornarEstoqueStep,
            AtualizarRastreioStep atualizarRastreioStep,
            FinalizarPedidoStep finalizarPedidoStep,
            InMemoryEstoqueRepository estoqueRepository) {
        this.validarPedidoStep = validarPedidoStep;
        this.reservarEstoqueStep = reservarEstoqueStep;
        this.notificarFaltaEstoqueStep = notificarFaltaEstoqueStep;
        this.processarPagamentoStep = processarPagamentoStep;
        this.notificarClienteStep = notificarClienteStep;
        this.emitirNotaFiscalStep = emitirNotaFiscalStep;
        this.integrarLogisticaStep = integrarLogisticaStep;
        this.debitarEstoqueStep = debitarEstoqueStep;
        this.estornarEstoqueStep = estornarEstoqueStep;
        this.atualizarRastreioStep = atualizarRastreioStep;
        this.finalizarPedidoStep = finalizarPedidoStep;
        this.estoqueRepository = estoqueRepository;
    }

    @Override
    public PedidoContext createContext(ProcessarPedidoRequest request) {
        var itens = request.itens().stream()
                .map(i -> new ItemPedido(i.sku(), i.quantidade(), i.precoUnitario()))
                .collect(Collectors.toList());
        var pedido = new Pedido(request.clienteId(), itens);
        return new PedidoContext(pedido);
    }

    @Override
    public Workflow<ProcessarPedidoRequest, PedidoContext, PedidoProcessadoResponse> configure() {
        // 2. Conditional: check stock availability
        var verificarEstoque = new ConditionalStep<PedidoContext, PedidoProcessadoResponse>(
                ctx -> ctx.getPedido().getItens().stream()
                        .allMatch(item -> estoqueRepository.verificarDisponibilidade(item.sku(), item.quantidade())),
                reservarEstoqueStep,
                notificarFaltaEstoqueStep,
                "Estoque disponivel"
        );

        // 5. Retry: emit invoice (3 attempts, 500ms fixed delay)
        var emitirNotaComRetry = new RetryStep<>(
                emitirNotaFiscalStep,
                RetryPolicy.fixed(3, Duration.ofMillis(500))
        );

        // 6. Timeout: logistics integration (5s max)
        var logisticaComTimeout = new TimeoutStep<>(
                integrarLogisticaStep,
                Duration.ofSeconds(5)
        );

        // 7. Saga: debit stock with rollback
        var debitarComSaga = new SagaStep<>(
                debitarEstoqueStep,
                estornarEstoqueStep
        );

        // 8. Loop: poll tracking until POSTADO (max 10 iterations)
        var rastreioLoop = new LoopStep<>(
                ctx -> !"POSTADO".equals(ctx.getRastreioStatus()),
                atualizarRastreioStep,
                10,
                "Rastreio pendente"
        );

        return Workflow.<ProcessarPedidoRequest, PedidoContext, PedidoProcessadoResponse>builder(this)
                .addStep(validarPedidoStep)          // 1. Sequential: validate
                .addStep(verificarEstoque)            // 2. Conditional: check stock
                .addStep(processarPagamentoStep)      // 3. Sequential: payment
                .addStep(notificarClienteStep)        // 4. Sequential: notify client
                .addStep(emitirNotaComRetry)           // 5. Retry: invoice
                .addStep(logisticaComTimeout)           // 6. Timeout: logistics
                .addStep(debitarComSaga)                // 7. Saga: debit stock
                .addStep(rastreioLoop)                  // 8. Loop: tracking
                .addStep(finalizarPedidoStep)          // 9. Sequential: finalize
                .build();
    }

    @Override
    public PedidoProcessadoResponse buildOutput(PedidoContext ctx) {
        long duracaoMs = System.currentTimeMillis() - ctx.getInicioMs();

        log.info("[WORKFLOW] concluído em {}ms | status: {}",
                duracaoMs, ctx.getPedido().getStatus());

        return new PedidoProcessadoResponse(
                ctx.getPedido().getId(),
                ctx.getPedido().getStatus().name(),
                ctx.getStepsExecutados(),
                duracaoMs
        );
    }
}
