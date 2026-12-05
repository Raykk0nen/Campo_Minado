package www.campominado;

public class JogoSolo extends Partida {
    private final Tabuleiro tabuleiro;
    private EstadoPartida estado = EstadoPartida.EM_ANDAMENTO;

    public JogoSolo(Tabuleiro tabuleiro) {
        this.tabuleiro = tabuleiro;
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    @Override
    public boolean estaEncerrada() {
        return estado != EstadoPartida.EM_ANDAMENTO;
    }

    public ResultadoJogada jogar(int linha, int coluna, Acao acao) {

        if (estaEncerrada()) {
            return ResultadoJogada.PARTIDA_ENCERRADA;
        }
        ResultadoJogada resultado = tabuleiro.executarAcao(linha, coluna, acao);

        if (resultado == ResultadoJogada.BOMBA_REVELADA) {
            estado = EstadoPartida.DERROTA;
        } else if (resultado == ResultadoJogada.SEM_EXPLOSAO && tabuleiro.verificarVitoria()) {
            estado = EstadoPartida.VITORIA;
        }

        return resultado;
    }

    public String[][] consultarTabuleiro() {
        int linhas = tabuleiro.getLinhas();
        int colunas = tabuleiro.getColunas();
        String[][] visao = new String[linhas][colunas];

        for (int linha = 0 ; linha < linhas; linha++) {
            for (int coluna = 0 ; coluna < colunas; coluna++) {
                visao[linha][coluna] = tabuleiro.getSimboloVisivel(linha, coluna);
            }
        }

        return visao;
    }
}
