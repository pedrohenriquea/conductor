package io.github.conductor.sample.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record ItemPedido(String sku, int quantidade, BigDecimal precoUnitario) {

    public ItemPedido {
        Objects.requireNonNull(sku, "sku must not be null");
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade must be > 0, got: " + quantidade);
        }
        Objects.requireNonNull(precoUnitario, "precoUnitario must not be null");
    }

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
