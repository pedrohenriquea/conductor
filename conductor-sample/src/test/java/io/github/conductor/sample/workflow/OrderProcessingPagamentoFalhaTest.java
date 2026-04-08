package io.github.conductor.sample.workflow;

import io.github.conductor.sample.domain.Pedido;
import io.github.conductor.sample.dto.ProcessarPedidoRequest;
import io.github.conductor.sample.infra.PagamentoServiceStub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class OrderProcessingPagamentoFalhaTest {

    @Autowired
    private OrderProcessingWorkflow workflow;

    @MockBean
    private PagamentoServiceStub pagamentoService;

    @Test
    void shouldFailWhenPaymentAlwaysFails() {
        doThrow(new RuntimeException("Falha no gateway de pagamento"))
                .when(pagamentoService).processar(any());

        var request = new ProcessarPedidoRequest("cliente-789", List.of(
                new ProcessarPedidoRequest.ItemRequest("PROD-A", 1, new BigDecimal("99.90"))
        ));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                workflow.configure().run(request)
        );

        assertTrue(ex.getMessage().contains("Falha no gateway de pagamento"));
    }
}
