package www.campominado;

import java.util.Random;

public class Tabuleiro {

    private final int  linhas;

    private final int colunas;

    private final int totalBombas;

    private final Celula[][] matriz;

    private boolean bombasGeradas;

    public Tabuleiro(Dificuldade dificuldade){

        this.linhas = dificuldade.getLinhas();

        this.colunas = dificuldade.getColunas();

        this.totalBombas = dificuldade.getBombas();

        this.matriz = new Celula[linhas][colunas];

        this.bombasGeradas = false;

        inicializarTabuleiro();
    }
    private void inicializarTabuleiro(){

        for (int li = 0; li < linhas; li++) {

            for (int co = 0; co < colunas; co++) {

                matriz[li][co] = new Celula();
            }
        }
    }

    public static Tabuleiro criarComCompartilhado(
            Dificuldade dificuldade, long semente, int linhaSegura,  int colunaSegura){
        Tabuleiro tabuleiro = new Tabuleiro(dificuldade);

        if (linhaSegura < 0  || linhaSegura >= tabuleiro.linhas
            || colunaSegura < 0  || colunaSegura >= tabuleiro.colunas){
            throw new IllegalArgumentException("A posição segura precisa estar dentro do tabuleiro.");
        }

        tabuleiro.gerarBombas(linhaSegura, colunaSegura, new Random(semente));
        return tabuleiro;
    }

    private void gerarBombas(int linhaInicial, int colunaInicial, Random random){

        int bombasColocadas = 0;

        while (bombasColocadas < totalBombas){

            int li = random.nextInt(linhas);

            int co = random.nextInt(colunas);

            if ((li != linhaInicial || co != colunaInicial) && !matriz[li][co].isTemBomba()){

                matriz[li][co].setTemBomba(true);

                bombasColocadas++;
            }
        }

        this.bombasGeradas = true;

        calcularBombasVizinhas();
    }
    private void calcularBombasVizinhas(){

        for (int li = 0; li < linhas; li++) {

            for (int co = 0; co < colunas; co++) {

                if (matriz[li][co].isTemBomba()){
                    continue;
                }

                int contagem =0;

                for (int dl = -1; dl <= 1; dl++) {

                    for (int dc = -1; dc <= 1; dc++) {

                        int vizinhoL = li + dl;

                        int vizinhoC = co + dc;

                        if (vizinhoL >= 0 && vizinhoL < linhas && vizinhoC >= 0 && vizinhoC < colunas) {

                            if (dl != 0 || dc != 0) {

                                if(matriz[vizinhoL][vizinhoC].isTemBomba()){

                                    contagem++;
                                }
                            }
                        }
                    }
                }
                matriz[li][co].setBombasVizinhas(contagem);
            }
        }
    }

    public ResultadoJogada executarAcao(int linha, int coluna, Acao acao){
        if (linha < 0 || linha >= linhas || coluna < 0 || coluna >= colunas) {
            return ResultadoJogada.POSICAO_INVALIDA;
        }

        Celula celula = matriz[linha][coluna];

        if (acao == Acao.MARCAR || acao == Acao.DESMARCAR) {
            celula.definirMarcacao(acao == Acao.MARCAR);
            return ResultadoJogada.SEM_EXPLOSAO;
        }

        if (acao == Acao.CAVAR) {
            if (celula.isMarcada() || celula.isRevelada()) {
                return ResultadoJogada.SEM_EXPLOSAO;
            }

            if (!bombasGeradas) {
                gerarBombas(linha, coluna, new Random());
            }

            if (celula.isTemBomba()) {
                celula.revelar();
                revelarTodasAsBombas();
                return ResultadoJogada.BOMBA_REVELADA;
            }

            revelarEmCadeia(linha, coluna);
        }

        return ResultadoJogada.SEM_EXPLOSAO;
    }

    private void revelarEmCadeia(int li, int co){

        if (li < 0 || li >=linhas || co < 0 || co >= colunas) {
            return;
        }
        Celula celula = matriz[li][co];

        if (celula.isRevelada() || celula.isMarcada()){
            return;
        }
        celula.revelar();

        if (celula.getBombasVizinhas() == 0 && !celula.isTemBomba()){

            for (int dl = -1; dl <= 1; dl++) {

                for (int dc = -1; dc <= 1; dc++) {

                    if (dl != 0 || dc != 0){
                        revelarEmCadeia(li + dl, co + dc);
                    }
                }
            }
        }
    }
    private void revelarTodasAsBombas(){

        for (int li = 0; li < linhas; li++) {

            for (int co = 0; co < colunas; co++) {

                if (matriz[li][co].isTemBomba()){

                    matriz[li][co].revelar();
                }
            }
        }
    }

    public boolean verificarVitoria(){

        for (int li = 0; li < linhas; li++) {

            for (int co = 0; co < colunas; co++) {

                Celula celula = matriz[li][co];

                if (!celula.isTemBomba() && !celula.isRevelada()){
                    return false;
                }
            }
        }
        return true;
    }

    public String getSimboloVisivel(int linha, int coluna){
        return matriz[linha][coluna].getSimbolos();
    }

    public int getLinhas(){
        return linhas;
    }
    public int getColunas(){
        return colunas;
    }
}
