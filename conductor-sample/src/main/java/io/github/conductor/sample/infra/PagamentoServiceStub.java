package io.github.conductor.sample.infra;

import io.github.conductor.sample.domain.Pedido;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class PagamentoServiceStub {

    public void processar(Pedido pedido) {
        if (ThreadLocalRandom.current().nextInt(100) < 20) {
            throw new RuntimeException("Falha no gateway de pagamento");
        }
    }
}
