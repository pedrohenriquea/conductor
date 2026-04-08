package io.github.conductor.sample.infra;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryEstoqueRepository {

    private final Map<String, Integer> estoque = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        estoque.put("PROD-A", 100);
        estoque.put("PROD-B", 50);
        estoque.put("PROD-C", 0);
    }

    public boolean verificarDisponibilidade(String sku, int quantidade) {
        return estoque.getOrDefault(sku, 0) >= quantidade;
    }

    public void reservar(String sku, int quantidade) {
        estoque.merge(sku, -quantidade, Integer::sum);
    }

    public void debitar(String sku, int quantidade) {
        estoque.merge(sku, -quantidade, Integer::sum);
    }

    public void estornar(String sku, int quantidade) {
        estoque.merge(sku, quantidade, Integer::sum);
    }

    public int getQuantidade(String sku) {
        return estoque.getOrDefault(sku, 0);
    }
}
