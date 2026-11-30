package www.campominado;
import java.io.IOException;
import java.nio.file.Path;

public class JogoTerminal {
    private static final int LARGURA_CONSOLE = 120;

    public void iniciar() {
        EntradaTerminal entrada = new EntradaTerminal();

        Dificuldade dificuldade = entrada.escolherDificuldade();
        Tabuleiro tabuleiro = new Tabuleiro(dificuldade);
        JogoSolo jogo = new JogoSolo(tabuleiro);

        while (jogo.estaEmAndamento()) {
            exibirTabuleiro(tabuleiro);

            Acao acao = entrada.escolherAcao();

            if (acao == null) {
                System.out.println("opção inválida! Tente novamente.\n");
                continue;
            }

            int linha = entrada.lerLinha();
            int coluna = entrada.lerColuna();

            ResultadoJogada resultado = jogo.jogar(linha, coluna, acao);

            if  (resultado == ResultadoJogada.POSICAO_INVALIDA) {
                System.out.println("Posição inválida! Escolha dentro dos limites.");
            }
        }

        exibirTabuleiro(tabuleiro);

        if (jogo.getEstado() == EstadoPartida.DERROTA) {
            System.out.println("\n✹ BOOM! Você cavou a bomba. GAME OVER");
        } else if (jogo.getEstado() == EstadoPartida.VITORIA) {
            System.out.println("\n:) PARABÉNS! Você Limpou o campo sem explodir!");
        }

        HistoricoPartida historico = new HistoricoPartida(Path.of("historico-partidas.txt"));

        try {
            historico.salvarSolo(dificuldade, jogo.getEstado());

            var registros = historico.listar();
            int primeiroRegistro = Math.max(0, registros.size() - 5);

            System.out.println("\nÚltimas partidas:");
            for (int i = primeiroRegistro; i < registros.size(); i++) {
                System.out.println(registros.get(i));
            }
        } catch (Exception erro) {
            throw new RuntimeException("Não foi possível acessar o histórico: "+erro.getMessage());
        }

        entrada.fechar();
    }

    private void exibirTabuleiro(Tabuleiro tabuleiro) {
        int linhas =  tabuleiro.getLinhas();
        int colunas =  tabuleiro.getColunas();

        int larguraIndice = Math.max(4, String.valueOf(linhas - 1).length() + 2);
        int larguraCelula = Math.max(4, String.valueOf(colunas - 1).length() + 2);
        int larguraTabuleiro = larguraIndice + larguraCelula * colunas;
        String margem = " ".repeat(Math.max(0, (LARGURA_CONSOLE - larguraTabuleiro) / 2));

        System.out.print(margem + " ".repeat(larguraIndice));
        for (int coluna = 0;  coluna < colunas; coluna++) {
            System.out.print(centralizar(String.valueOf(coluna), larguraCelula));
        }
        System.out.println();

        for  (int linha = 0; linha < linhas; linha++) {
            System.out.printf("%s%" + (larguraIndice - 2) + "d  ", margem, linha);

            for (int coluna = 0; coluna < colunas; coluna++) {
                String simbolo = "[" + tabuleiro.getSimboloVisivel(linha, coluna) + "]";
                System.out.print(centralizar(simbolo, larguraCelula));
            }
            System.out.println();
        }
    }

    private String centralizar(String texto, int largura) {
        int espacos = largura -  texto.length();
        int esquerda = espacos / 2;
        int direita = espacos - esquerda;

        return " ".repeat(esquerda) + texto + " ".repeat(direita);
    }
}
