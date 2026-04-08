package io.github.conductor.sample.infra;

import io.github.conductor.sample.domain.Pedido;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class NotaFiscalServiceStub {

    public void emitir(Pedido pedido) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(100, 300));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (ThreadLocalRandom.current().nextInt(100) < 30) {
            throw new RuntimeException("Servico de NF indisponivel");
        }
    }
}
