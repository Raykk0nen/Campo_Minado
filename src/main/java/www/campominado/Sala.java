package www.campominado;

import java.util.EnumSet;
import java.util.Random;
import www.campominado.JogoCompetitivo.Participante;
import java.io.IOException;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.UUID;

public class Sala {
    private final String host;
    private final Dificuldade dificuldade;
    private final EnumSet<Participante> prontos =  EnumSet.noneOf(Participante.class);

    private String convidado;
    private JogoCompetitivo partida;
    private final HistoricoPartida historico = new HistoricoPartida(Path.of("historico-partidas.txt"));
    private final String tokenHost = UUID.randomUUID().toString();
    private String tokenConvidado;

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

    public synchronized void entrar(String nome) {
        if (convidado != null) {
            throw new IllegalStateException("A sala já está cheia.");
        }

        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do convidado.");
        }

        convidado = nome;
        tokenConvidado = UUID.randomUUID().toString();
    }

    public synchronized void marcarPronto(Participante participante) {
        if (partida != null ) {
            throw new IllegalStateException("A partida já começou.");
        }

        if (convidado == null) {
            throw new IllegalStateException("Aguardando o convidado entrar.");
        }

        prontos.add(participante);
    }

    public synchronized JogoCompetitivo iniciarPartida(Participante participante) {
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

    public synchronized ResultadoJogada jogar(
            Participante participante, int linha, int coluna, Acao acao) {
        if (partida == null) {
            throw new IllegalStateException("A partida ainda não começou.");
        }

        ResultadoJogada resultado = partida.jogar(participante, linha, coluna, acao);

        if (resultado != ResultadoJogada.PARTIDA_ENCERRADA && partida.estaEncerrada()) {
            try {
                historico.salvarCompetitivo(dificuldade, partida.getResultadoPartida());
            } catch (IOException erro) {
                System.getLogger(Sala.class.getName()).log(
                       System.Logger.Level.WARNING,
                        "Não foi possível salvar o resultado do duelo.",
                        erro);
            }
        }

        return resultado;
    }

    public synchronized VisaoPartida consultarPartida(Participante participante) {
        if  (partida == null) {
            throw new IllegalStateException("A partida ainda não começou.");
        }

        return new VisaoPartida(
                partida.consultarTabuleiro(participante),
                partida.estaEncerrada(),
                partida.getResultadoPartida()
        );
    }

    public record VisaoPartida(
            String[][] tabuleiro,
            boolean encerrada,
            ResultadoPartida resultado
    ) {}

    public synchronized ResultadoPartida getResultadoPartida() {
        if (partida == null) {
            return null;
        }

        return partida.getResultadoPartida();
    }

    public synchronized EstadoSala consultarEstado() {
        return new EstadoSala(
                host,
                convidado,
                dificuldade,
                prontos.contains(Participante.PRIMEIRO),
                prontos.contains(Participante.SEGUNDO),
                partida != null,
                partida != null && partida.estaEncerrada()
        );
    }

    public record EstadoSala(
            String host,
            String convidado,
            Dificuldade dificuldade,
            boolean hostPronto,
            boolean convidadoPronto,
            boolean partidaIniciada,
            boolean partidaEncerrada
    ) {}

    public String getTokenHost() {
        return tokenHost;
    }
    public synchronized String getTokenConvidado() {
        return tokenConvidado;
    }

    public synchronized Participante identificarParticipante(String token) {
        if (tokenHost.equals(token)) {
            return Participante.PRIMEIRO;
        }

        if (tokenConvidado != null && tokenConvidado.equals(token)) {
            return Participante.SEGUNDO;
        }

        return null;
    }

    public String getHost() {
        return host;
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }

    public String getConvidado() {
        return convidado;
    }

    public boolean isPronto(Participante participante) {
        return prontos.contains(participante);
    }
}
