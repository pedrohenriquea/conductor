package io.github.conductor.sample.workflow;

import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.dto.ProcessarPedidoRequest;
import io.github.conductor.sample.infra.LogisticaServiceStub;
import io.github.conductor.sample.infra.NotaFiscalServiceStub;
import io.github.conductor.sample.infra.PagamentoServiceStub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
class OrderProcessingWorkflowHappyPathTest {

    @Autowired
    private OrderProcessingWorkflow workflow;

    @MockBean
    private PagamentoServiceStub pagamentoService;

    @MockBean
    private NotaFiscalServiceStub notaFiscalService;

    @MockBean
    private LogisticaServiceStub logisticaService;

    @Test
    void shouldProcessOrderSuccessfully() {
        // Stubs: all succeed
        doNothing().when(pagamentoService).processar(any());
        doNothing().when(notaFiscalService).emitir(any());
        doNothing().when(logisticaService).integrar(any());

        var request = new ProcessarPedidoRequest("cliente-123", List.of(
                new ProcessarPedidoRequest.ItemRequest("PROD-A", 2, new BigDecimal("49.90"))
        ));

        PedidoProcessadoResponse response = workflow.configure().run(request);

        assertEquals("FINALIZADO", response.status());
        assertNotNull(response.pedidoId());
        assertTrue(response.duracaoMs() >= 0);

        var steps = response.stepsExecutados();
        assertTrue(steps.contains("ValidarPedido"));
        assertTrue(steps.contains("ReservarEstoque"));
        assertTrue(steps.contains("ProcessarPagamento"));
        assertTrue(steps.contains("NotificarCliente"));
        assertTrue(steps.contains("EmitirNotaFiscal"));
        assertTrue(steps.contains("IntegrarLogistica"));
        assertTrue(steps.contains("DebitarEstoque"));
        assertTrue(steps.contains("AtualizarRastreio"));
        assertTrue(steps.contains("FinalizarPedido"));
    }
}
