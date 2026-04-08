package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.LogisticaServiceStub;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Integrar Logistica")
@Component
public class IntegrarLogisticaStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(IntegrarLogisticaStep.class);
    private final LogisticaServiceStub logisticaService;

    public IntegrarLogisticaStep(LogisticaServiceStub logisticaService) {
        this.logisticaService = logisticaService;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] IntegrarLogistica iniciado | context: {pedidoId={}}",
                ctx.getPedido().getId());

        logisticaService.integrar(ctx.getPedido());
        ctx.getPedido().setStatus(StatusPedido.EM_LOGISTICA);
        ctx.addStep("IntegrarLogistica");

        log.info("[STEP] IntegrarLogistica concluído | context: {pedidoId={}, status={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());
    }
}
