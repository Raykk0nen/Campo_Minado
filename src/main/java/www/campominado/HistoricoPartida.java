package www.campominado;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;

public class HistoricoPartida {
    private final Path arquivo;

    public HistoricoPartida(Path arquivo) {
        this.arquivo = arquivo;
    }

    public void salvarSolo(Dificuldade dificuldade, EstadoPartida estado) throws  IOException {
        String linha = "%s | SOLO | %s | %s".formatted(
                LocalDateTime.now().withNano(0), dificuldade, estado
        );
        gravarLinha(linha);
    }

    public void salvarCompetitivo(Dificuldade dificuldade, ResultadoPartida resultado) throws  IOException {
        String linha = "%s | COMPETITIVO | %s | Vencedor: %s | %s | %d s".formatted(
                LocalDateTime.now().withNano(0),
                dificuldade,
                resultado.vencedor(),
                resultado.motivo(),
                resultado.duracao().toSeconds()
        );
        gravarLinha(linha);
    }

    public List<String> listar() throws IOException{
        synchronized (HistoricoPartida.class) {
            try {
                return Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            } catch (NoSuchFileException error) {
                return List.of();
            }
        }
    }

    private void gravarLinha(String linha) throws IOException {
        synchronized (HistoricoPartida.class) {
            Files.writeString(
                    arquivo,
                    linha + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        }
    }
}
