package io.github.conductor.sample.dto;

import java.util.List;

public record PedidoProcessadoResponse(
        String pedidoId,
        String status,
        List<String> stepsExecutados,
        long duracaoMs
) {}
