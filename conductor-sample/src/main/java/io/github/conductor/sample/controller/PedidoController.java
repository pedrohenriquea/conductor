package io.github.conductor.sample.controller;

import io.github.conductor.sample.domain.Pedido;
import io.github.conductor.sample.dto.PedidoProcessadoResponse;
import io.github.conductor.sample.dto.ProcessarPedidoRequest;
import io.github.conductor.sample.infra.InMemoryPedidoRepository;
import io.github.conductor.sample.workflow.OrderProcessingWorkflow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private static final Logger log = LoggerFactory.getLogger(PedidoController.class);

    private final OrderProcessingWorkflow workflow;
    private final InMemoryPedidoRepository pedidoRepository;

    public PedidoController(OrderProcessingWorkflow workflow, InMemoryPedidoRepository pedidoRepository) {
        this.workflow = workflow;
        this.pedidoRepository = pedidoRepository;
    }

    @PostMapping("/processar")
    public ResponseEntity<PedidoProcessadoResponse> processar(@RequestBody ProcessarPedidoRequest request) {
        PedidoProcessadoResponse response = workflow.configure().run(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> buscar(@PathVariable String id) {
        return pedidoRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleError(RuntimeException ex) {
        log.error("Erro no processamento do pedido", ex);
        return ResponseEntity.internalServerError()
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Erro interno"));
    }
}
