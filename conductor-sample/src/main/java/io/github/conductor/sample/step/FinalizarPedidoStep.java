package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.InMemoryPedidoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Finalizar Pedido")
@Component
public class FinalizarPedidoStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(FinalizarPedidoStep.class);
    private final InMemoryPedidoRepository pedidoRepository;

    public FinalizarPedidoStep(InMemoryPedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] FinalizarPedido iniciado | context: {pedidoId={}, statusAtual={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());

        ctx.getPedido().setStatus(StatusPedido.FINALIZADO);
        pedidoRepository.save(ctx.getPedido());
        ctx.addStep("FinalizarPedido");

        log.info("[STEP] FinalizarPedido concluído | context: {pedidoId={}, statusFinal={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());
    }
}
