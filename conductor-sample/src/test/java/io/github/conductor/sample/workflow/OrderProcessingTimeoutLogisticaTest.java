package io.github.conductor.sample.workflow;

import io.github.conductor.core.exception.TimeoutStepException;
import io.github.conductor.sample.domain.Pedido;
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
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
class OrderProcessingTimeoutLogisticaTest {

    @Autowired
    private OrderProcessingWorkflow workflow;

    @MockBean
    private PagamentoServiceStub pagamentoService;

    @MockBean
    private NotaFiscalServiceStub notaFiscalService;

    @MockBean
    private LogisticaServiceStub logisticaService;

    @Test
    void shouldFailWithTimeoutWhenLogisticaIsSlow() {
        doNothing().when(pagamentoService).processar(any());
        doNothing().when(notaFiscalService).emitir(any());
        doAnswer(invocation -> {
            Thread.sleep(10_000); // 10s > 5s timeout
            return null;
        }).when(logisticaService).integrar(any());

        var request = new ProcessarPedidoRequest("cliente-timeout", List.of(
                new ProcessarPedidoRequest.ItemRequest("PROD-A", 1, new BigDecimal("19.90"))
        ));

        TimeoutStepException ex = assertThrows(TimeoutStepException.class, () ->
                workflow.configure().run(request)
        );

        assertNotNull(ex.getTimeout());
        assertEquals(5000, ex.getTimeout().toMillis());
    }
}
