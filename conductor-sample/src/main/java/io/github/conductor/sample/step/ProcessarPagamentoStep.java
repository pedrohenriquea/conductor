package io.github.conductor.sample.step;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.sample.context.PedidoContext;
import io.github.conductor.sample.domain.StatusPedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.infra.PagamentoServiceStub;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.conductor.core.annotation.StepLabel;
import org.springframework.stereotype.Component;

@StepLabel("Processar Pagamento")
@Component
public class ProcessarPagamentoStep implements IStepWorkflow<PedidoContext, PedidoProcessadoResponse> {

    private static final Logger log = LoggerFactory.getLogger(ProcessarPagamentoStep.class);
    private final PagamentoServiceStub pagamentoService;

    public ProcessarPagamentoStep(PagamentoServiceStub pagamentoService) {
        this.pagamentoService = pagamentoService;
    }

    @Override
    public void execute(PedidoContext ctx) {
        log.info("[STEP] ProcessarPagamento iniciado | context: {pedidoId={}, valorTotal={}}",
                ctx.getPedido().getId(), ctx.getPedido().getValorTotal());

        pagamentoService.processar(ctx.getPedido());
        ctx.getPedido().setStatus(StatusPedido.PAGAMENTO_PROCESSADO);
        ctx.addStep("ProcessarPagamento");

        log.info("[STEP] ProcessarPagamento concluído | context: {pedidoId={}, status={}}",
                ctx.getPedido().getId(), ctx.getPedido().getStatus());
    }
}
