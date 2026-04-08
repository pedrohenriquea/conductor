package io.github.conductor.sample.infra;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RastreioServiceStub {

    private final Map<String, AtomicInteger> chamadas = new ConcurrentHashMap<>();

    public String consultarStatus(String pedidoId) {
        int count = chamadas
                .computeIfAbsent(pedidoId, k -> new AtomicInteger(0))
                .incrementAndGet();
        return count >= 3 ? "POSTADO" : "PENDENTE";
    }
}
