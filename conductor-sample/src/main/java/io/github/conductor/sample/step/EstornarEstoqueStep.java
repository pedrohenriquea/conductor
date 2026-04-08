package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.InMemoryEstoqueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Estornar Estoque")
@Component
public class EstornarEstoqueStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(EstornarEstoqueStep.class);
    private final InMemoryEstoqueRepository estoqueRepository;

    public EstornarEstoqueStep(InMemoryEstoqueRepository estoqueRepository) {
        this.estoqueRepository = estoqueRepository;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] EstornarEstoque iniciado | context: {pedidoId={}}",
                ctx.getPedido().getId());

        ctx.getPedido().getItens().forEach(item ->
                estoqueRepository.estornar(item.sku(), item.quantidade())
        );
        ctx.addStep("EstornarEstoque");

        log.info("[STEP] EstornarEstoque concluído | context: {pedidoId={}}",
                ctx.getPedido().getId());
    }
}
