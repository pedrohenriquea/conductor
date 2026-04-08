package io.github.conductor.sample.domain;

public enum StatusPedido {
    RECEBIDO,
    VALIDADO,
    PAGAMENTO_PROCESSADO,
    NOTA_EMITIDA,
    EM_LOGISTICA,
    ESTOQUE_DEBITADO,
    RASTREIO_POSTADO,
    FINALIZADO,
    CANCELADO,
    FALTA_ESTOQUE
}
