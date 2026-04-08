package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Notificar Falta de Estoque")
@Component
public class NotificarFaltaEstoqueStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(NotificarFaltaEstoqueStep.class);

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] NotificarFaltaEstoque iniciado | context: {pedidoId={}}",
                ctx.getPedido().getId());

        ctx.getPedido().setStatus(StatusPedido.FALTA_ESTOQUE);
        ctx.setEstoqueDisponivel(false);
        ctx.addMensagem("Estoque insuficiente para pedido " + ctx.getPedido().getId());
        ctx.addStep("NotificarFaltaEstoque");

        log.info("[STEP] NotificarFaltaEstoque concluído | context: {pedidoId={}, status={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());

        throw new RuntimeException("Estoque insuficiente");
    }
}
