package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.InMemoryEstoqueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Debitar Estoque")
@Component
public class DebitarEstoqueStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(DebitarEstoqueStep.class);
    private final InMemoryEstoqueRepository estoqueRepository;

    public DebitarEstoqueStep(InMemoryEstoqueRepository estoqueRepository) {
        this.estoqueRepository = estoqueRepository;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] DebitarEstoque iniciado | context: {pedidoId={}, itens={}}",
                ctx.getPedido().getId(), ctx.getPedido().getItens().size());

        ctx.getPedido().getItens().forEach(item ->
                estoqueRepository.debitar(item.sku(), item.quantidade())
        );
        ctx.getPedido().setStatus(StatusPedido.ESTOQUE_DEBITADO);
        ctx.addStep("DebitarEstoque");

        log.info("[STEP] DebitarEstoque concluído | context: {pedidoId={}, status={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());
    }
}
