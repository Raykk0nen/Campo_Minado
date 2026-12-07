package www.campominado;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class HistoricoController {
    private final HistoricoPartida historico =
            new HistoricoPartida(Path.of("historico-partidas.txt"));

    @GetMapping("/api/historico")
    public HistoricoResposta consulatr() {
        try {
            return new HistoricoResposta(historico.listar());
        } catch (IOException erro) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível ler o histórico.",
                    erro);
        }
    }

    public record HistoricoResposta(List<String> partidas) {}
}
