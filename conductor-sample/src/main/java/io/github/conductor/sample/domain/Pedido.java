package io.github.conductor.sample.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Pedido {

    private final String id;
    private final String clienteId;
    private final List<ItemPedido> itens;
    private StatusPedido status;
    private final BigDecimal valorTotal;

    public Pedido(String clienteId, List<ItemPedido> itens) {
        Objects.requireNonNull(clienteId, "clienteId must not be null");
        Objects.requireNonNull(itens, "itens must not be null");
        if (itens.isEmpty()) {
            throw new IllegalArgumentException("itens must not be empty");
        }
        this.id = UUID.randomUUID().toString();
        this.clienteId = clienteId;
        this.itens = List.copyOf(itens);
        this.status = StatusPedido.RECEBIDO;
        this.valorTotal = itens.stream()
                .map(ItemPedido::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getId() { return id; }
    public String getClienteId() { return clienteId; }
    public List<ItemPedido> getItens() { return itens; }
    public StatusPedido getStatus() { return status; }
    public void setStatus(StatusPedido status) { this.status = status; }
    public BigDecimal getValorTotal() { return valorTotal; }
}
