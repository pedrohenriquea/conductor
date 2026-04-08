package io.github.conductor.sample.workflow;

import io.github.conductor.sample.dto.ProcessarPedidoRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderProcessingEstoqueInsuficienteTest {

    @Autowired
    private OrderProcessingWorkflow workflow;

    @Test
    void shouldStopWithFaltaEstoqueWhenStockInsufficient() {
        // PROD-C has 0 stock in InMemoryEstoqueRepository
        var request = new ProcessarPedidoRequest("cliente-456", List.of(
                new ProcessarPedidoRequest.ItemRequest("PROD-C", 5, new BigDecimal("29.90"))
        ));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                workflow.configure().run(request)
        );

        assertEquals("Estoque insuficiente", ex.getMessage());
    }
}
