# OrderProcessingWorkflow

```mermaid
flowchart TD
    Start1([Inicio])
    S2[Validar Pedido]
    C3{Estoque disponivel}
    S4[Reservar Estoque]
    S5[Notificar Falta de Estoque]
    CJ6[[merge]]
    S7[Processar Pagamento]
    S8[Notificar Cliente]
    S9[Emitir Nota Fiscal (retry 3x)]
    S10[Integrar Logistica (timeout 5s)]
    S11[Debitar Estoque]
    SC12[Estornar Estoque (compensation)]
    L13{Rastreio pendente}
    S14[Atualizar Rastreio]
    S15[Finalizar Pedido]
    End16([Fim])
    Start1 --> S2
    C3 -->|Sim| S4
    C3 -->|Nao| S5
    S4 --> CJ6
    S5 --> CJ6
    S2 --> C3
    CJ6 --> S7
    S7 --> S8
    S8 --> S9
    S9 --> S10
    S11 -->|compensate| SC12
    S10 --> S11
    L13 -->|Sim| S14
    S14 -->|loop| L13
    S11 --> L13
    L13 --> S15
    S15 --> End16

```
