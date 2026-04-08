package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.NotaFiscalServiceStub;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Emitir Nota Fiscal")
@Component
public class EmitirNotaFiscalStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(EmitirNotaFiscalStep.class);
    private final NotaFiscalServiceStub notaFiscalService;

    public EmitirNotaFiscalStep(NotaFiscalServiceStub notaFiscalService) {
        this.notaFiscalService = notaFiscalService;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] EmitirNotaFiscal iniciado | context: {pedidoId={}}",
                ctx.getPedido().getId());

        notaFiscalService.emitir(ctx.getPedido());
        ctx.getPedido().setStatus(StatusPedido.NOTA_EMITIDA);
        ctx.addStep("EmitirNotaFiscal");

        log.info("[STEP] EmitirNotaFiscal concluído | context: {pedidoId={}, status={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());
    }
}
