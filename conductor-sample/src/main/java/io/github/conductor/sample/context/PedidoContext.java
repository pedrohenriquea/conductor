package io.github.conductor.sample.context;

import io.github.conductor.sample.domain.Pedido;

import java.util.ArrayList;
import java.util.List;

public class PedidoContext {

    private final Pedido pedido;
    private final List<String> stepsExecutados = new ArrayList<>();
    private final List<String> mensagens = new ArrayList<>();
    private String rastreioStatus = "PENDENTE";
    private int rastreioChamadas = 0;
    private boolean estoqueDisponivel = false;
    private long inicioMs;

    public PedidoContext(Pedido pedido) {
        this.pedido = pedido;
        this.inicioMs = System.currentTimeMillis();
    }

    public Pedido getPedido() { return pedido; }
    public List<String> getStepsExecutados() { return stepsExecutados; }
    public List<String> getMensagens() { return mensagens; }
    public String getRastreioStatus() { return rastreioStatus; }
    public void setRastreioStatus(String rastreioStatus) { this.rastreioStatus = rastreioStatus; }
    public int getRastreioChamadas() { return rastreioChamadas; }
    public boolean isEstoqueDisponivel() { return estoqueDisponivel; }
    public void setEstoqueDisponivel(boolean estoqueDisponivel) { this.estoqueDisponivel = estoqueDisponivel; }
    public long getInicioMs() { return inicioMs; }

    public void addStep(String step) { stepsExecutados.add(step); }
    public void addMensagem(String msg) { mensagens.add(msg); }
    public void incrementRastreioChamadas() { rastreioChamadas++; }
}
