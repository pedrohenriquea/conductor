package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Notificar Cliente")
@Component
public class NotificarClienteStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(NotificarClienteStep.class);

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] NotificarCliente iniciado | context: {pedidoId={}, clienteId={}}",
                ctx.getPedido().getId(), ctx.getPedido().getClienteId());

        ctx.addMensagem("Email enviado para cliente " + ctx.getPedido().getClienteId());
        ctx.addStep("NotificarCliente");

        log.info("[STEP] NotificarCliente concluído | context: {pedidoId={}, clienteId={}}",
                ctx.getPedido().getId(), ctx.getPedido().getClienteId());
    }
}
