package www.campominado;

import java.util.EnumSet;
import java.time.Duration;

public class JogoCompetitivo extends Partida {
    public enum Participante {
        PRIMEIRO,
        SEGUNDO
    }
    private static final int LINHA_INICIAL = 0;
    private static final int COLUNA_INICIAL = 0;

    private final JogoSolo primeiro;
    private final JogoSolo segundo;
    private final EnumSet<Participante> aberturas = EnumSet.noneOf(Participante.class);
    private final long inicioNanos;
    private ResultadoPartida resultadoPartida;

    public JogoCompetitivo(Dificuldade dificuldade, long semente) {
        if (!dificuldade.isPermitirCompetitivo()) {
            throw new IllegalArgumentException("Dificuldade indisponível no competitivo.");
        }

        primeiro = new JogoSolo(Tabuleiro.criarComCompartilhado(
                dificuldade, semente, LINHA_INICIAL, COLUNA_INICIAL));
        segundo = new JogoSolo(Tabuleiro.criarComCompartilhado(
                dificuldade, semente, LINHA_INICIAL, COLUNA_INICIAL));

        inicioNanos = System.nanoTime();
    }

    public ResultadoJogada jogar(Participante participante, int linha, int coluna, Acao acao) {
        if (resultadoPartida != null) {
            return ResultadoJogada.PARTIDA_ENCERRADA;
        }

        JogoSolo jogoDoParticipante = jogoDe(participante);

        if (!aberturas.contains(participante)
                && (acao != Acao.CAVAR || linha != LINHA_INICIAL || coluna != COLUNA_INICIAL)) {
                return ResultadoJogada.ABERTURA_OBRIGATORIA;
        }

        ResultadoJogada resultado = jogoDoParticipante.jogar(linha, coluna, acao);

        if  (resultado == ResultadoJogada.SEM_EXPLOSAO) {
            aberturas.add(participante);
        }

        if (jogoDoParticipante.getEstado() == EstadoPartida.VITORIA) {
            encerrarPartida(participante, ResultadoPartida.Motivo.TABULEIRO_LIMPO);
        } else if (jogoDoParticipante.getEstado() == EstadoPartida.DERROTA) {
            Participante adversario = participante == Participante.PRIMEIRO
            ? Participante.SEGUNDO
            : Participante.PRIMEIRO;

            encerrarPartida(adversario, ResultadoPartida.Motivo.BOMBA_REVELADA);
        }

        return resultado;
    }

    private JogoSolo jogoDe(Participante participante) {
        return switch (participante) {
            case PRIMEIRO -> primeiro;
            case SEGUNDO -> segundo;
        };
    }

    public String[][] consultarTabuleiro(Participante participante) {
        return jogoDe(participante).consultarTabuleiro();
    }

    public void encerrarPartida(Participante vencedor, ResultadoPartida.Motivo motivo) {
        long tempoDecorrido =  System.nanoTime() -  inicioNanos;
        Duration duracao = Duration.ofNanos(tempoDecorrido);

        resultadoPartida = new  ResultadoPartida(vencedor, motivo, duracao);
    }

    @Override
    public boolean estaEncerrada() {
        return resultadoPartida != null;
    }

    public ResultadoPartida getResultadoPartida() {
        return resultadoPartida;
    }

    public Participante getVencedor() {
        return resultadoPartida == null ? null : resultadoPartida.vencedor();
    }
}
