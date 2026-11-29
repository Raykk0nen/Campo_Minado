package www.campominado;

import java.util.EnumSet;

public class JogoCompetitivo {
    public enum Participante {
        PRIMEIRO,
        SEGUNDO
    }
    private static final int LINHA_INICIAL = 0;
    private static final int COLUNA_INICIAL = 0;

    private final Jogo primeiro;
    private final Jogo segundo;
    private final EnumSet<Participante> aberturas = EnumSet.noneOf(Participante.class);
    private Participante vencedor;

    public JogoCompetitivo(Dificuldade dificuldade, long semente) {
        if (!dificuldade.isPermitirCompetitivo()) {
            throw new IllegalArgumentException("Dificuldade indisponível no competitivo.");
        }

        primeiro = new Jogo(Tabuleiro.criarComCompartilhado(
                dificuldade, semente, LINHA_INICIAL, COLUNA_INICIAL));
        segundo = new Jogo(Tabuleiro.criarComCompartilhado(
                dificuldade, semente, LINHA_INICIAL, COLUNA_INICIAL));
    }

    public ResultadoJogada jogar(Participante participante, int linha, int coluna, Acao acao) {
        if (vencedor != null) {
            return ResultadoJogada.PARTIDA_ENCERRADA;
        }

        Jogo jogoDoParticipante = switch (participante) {
            case PRIMEIRO -> primeiro;
            case SEGUNDO -> segundo;
        };

        if (!aberturas.contains(participante)
                && (acao != Acao.CAVAR || linha != LINHA_INICIAL || coluna != COLUNA_INICIAL)) {
                return ResultadoJogada.ABERTURA_OBRIGATORIA;
        }

        ResultadoJogada resultado = jogoDoParticipante.jogar(linha, coluna, acao);

        if  (resultado == ResultadoJogada.SEM_EXPLOSAO) {
            aberturas.add(participante);
        }

        if (jogoDoParticipante.getEstado() == EstadoPartida.VITORIA) {
            vencedor = participante;
        } else if (jogoDoParticipante.getEstado() == EstadoPartida.DERROTA) {
            vencedor = participante == Participante.PRIMEIRO
            ? Participante.SEGUNDO
            : Participante.PRIMEIRO;
        }

        return resultado;
    }

    public Participante getVencedor() {
        return vencedor;
    }
}
