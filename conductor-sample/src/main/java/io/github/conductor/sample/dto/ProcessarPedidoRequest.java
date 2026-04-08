package io.github.conductor.sample.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProcessarPedidoRequest(String clienteId, List<ItemRequest> itens) {

    public record ItemRequest(String sku, int quantidade, BigDecimal precoUnitario) {}
}
