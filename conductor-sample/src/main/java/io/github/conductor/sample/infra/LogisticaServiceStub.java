package io.github.conductor.sample.infra;

import io.github.conductor.sample.domain.Pedido;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class LogisticaServiceStub {

    public void integrar(Pedido pedido) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(1000, 8000));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
