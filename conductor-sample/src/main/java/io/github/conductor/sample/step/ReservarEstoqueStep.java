package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.InMemoryEstoqueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Reservar Estoque")
@Component
public class ReservarEstoqueStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(ReservarEstoqueStep.class);
    private final InMemoryEstoqueRepository estoqueRepository;

    public ReservarEstoqueStep(InMemoryEstoqueRepository estoqueRepository) {
        this.estoqueRepository = estoqueRepository;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] ReservarEstoque iniciado | context: {pedidoId={}, itens={}}",
                ctx.getPedido().getId(), ctx.getPedido().getItens().size());

        ctx.getPedido().getItens().forEach(item ->
                estoqueRepository.reservar(item.sku(), item.quantidade())
        );
        ctx.setEstoqueDisponivel(true);
        ctx.addStep("ReservarEstoque");

        log.info("[STEP] ReservarEstoque concluído | context: {pedidoId={}, estoqueDisponivel={}}",
                ctx.getPedido().getId(), ctx.isEstoqueDisponivel());
    }
}
