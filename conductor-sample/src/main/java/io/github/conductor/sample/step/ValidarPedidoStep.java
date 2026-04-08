package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Validar Pedido")
@Component
public class ValidarPedidoStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(ValidarPedidoStep.class);

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] ValidarPedido iniciado | context: {pedidoId={}, qtdItens={}}",
                ctx.getPedido().getId(), ctx.getPedido().getItens().size());

        var pedido = ctx.getPedido();
        if (pedido.getClienteId() == null || pedido.getClienteId().isBlank()) {
            throw new IllegalArgumentException("clienteId é obrigatório");
        }
        if (pedido.getItens().isEmpty()) {
            throw new IllegalArgumentException("Pedido deve ter pelo menos um item");
        }

        pedido.setStatus(StatusPedido.VALIDADO);
        ctx.addStep("ValidarPedido");

        log.info("[STEP] ValidarPedido concluído | context: {pedidoId={}, status={}}",
                pedido.getId(), pedido.getStatus());
    }
}
