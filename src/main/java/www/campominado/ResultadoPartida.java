package www.campominado;

import java.time.Duration;
import www.campominado.JogoCompetitivo.Participante;

public record ResultadoPartida (
        Participante vencedor,
        Motivo motivo,
        Duration duracao
) {
    public enum Motivo {
        TABULEIRO_LIMPO,
        BOMBA_REVELADA
    }
}
