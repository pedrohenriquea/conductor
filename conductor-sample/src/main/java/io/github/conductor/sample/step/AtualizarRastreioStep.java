package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.RastreioServiceStub;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Atualizar Rastreio")
@Component
public class AtualizarRastreioStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(AtualizarRastreioStep.class);
    private final RastreioServiceStub rastreioService;

    public AtualizarRastreioStep(RastreioServiceStub rastreioService) {
        this.rastreioService = rastreioService;
    }

    @Override
    public void execute(PedidoContext ctx) {
        ctx.incrementRastreioChamadas();
        log.info("[STEP] AtualizarRastreio iniciado | context: {pedidoId={}, rastreioStatus={}, chamada={}}",
                ctx.getPedido().getId(), ctx.getRastreioStatus(), ctx.getRastreioChamadas());

        String status = rastreioService.consultarStatus(ctx.getPedido().getId());
        ctx.setRastreioStatus(status);

        if ("POSTADO".equals(status)) {
            ctx.getPedido().setStatus(StatusPedido.RASTREIO_POSTADO);
        }
        ctx.addStep("AtualizarRastreio");

        log.info("[STEP] AtualizarRastreio concluído | context: {pedidoId={}, rastreioStatus={}, chamada={}}",
                ctx.getPedido().getId(), ctx.getRastreioStatus(), ctx.getRastreioChamadas());
    }
}
