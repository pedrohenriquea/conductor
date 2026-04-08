package io.github.conductor.sample.infra;

import io.github.conductor.sample.domain.Pedido;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryPedidoRepository {

    private final Map<String, Pedido> store = new ConcurrentHashMap<>();

    public void save(Pedido pedido) {
        store.put(pedido.getId(), pedido);
    }

    public Optional<Pedido> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }
}
