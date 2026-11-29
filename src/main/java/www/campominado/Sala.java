package www.campominado;

import java.util.EnumSet;
import java.util.Random;
import www.campominado.JogoCompetitivo.Participante;

public class Sala {
    private final String host;
    private final Dificuldade dificuldade;
    private final EnumSet<Participante> prontos =  EnumSet.noneOf(Participante.class);

    private String convidado;
    private JogoCompetitivo partida;

    public Sala(String host, Dificuldade dificuldade) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do host.");
        }

        if (dificuldade == null || !dificuldade.isPermitirCompetitivo()) {
            throw new IllegalArgumentException("Escolha uma dificuldade do competitivo.");
        }

        this.host = host;
        this.dificuldade = dificuldade;
    }

    public void entrar(String nome) {
        if (convidado != null) {
            throw new IllegalStateException("A sala já está cheia.");
        }

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do convidado.");
        }

        convidado = nome;
    }

    public void marcarPronto(Participante participante) {
        if (partida != null ) {
            throw new IllegalStateException("A partida já começou.");
        }

        if (convidado == null) {
            throw new IllegalStateException("Aguardando o convidado entrar.");
        }

        prontos.add(participante);
    }

    public JogoCompetitivo iniciarPartida(Participante participante) {
        if (participante != Participante.PRIMEIRO) {
            throw new IllegalStateException("Só o host pode começar a partida.");
        }

        if (partida != null) {
            throw  new IllegalStateException("A partida já começou.");
        }

        if (prontos.size() != 2) {
            throw new IllegalStateException("Os dois jogadores precisam estar prontos.");
        }

        long semente = new Random().nextLong();
        partida = new JogoCompetitivo(dificuldade, semente);
        return partida;
    }

    public String getHost() {
        return host;
    }

    public String getConvidado() {
        return convidado;
    }

    public boolean isPronto(Participante participante) {
        return prontos.contains(participante);
    }
}
