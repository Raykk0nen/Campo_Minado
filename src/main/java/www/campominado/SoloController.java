package www.campominado;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/solo")
public class SoloController {
    private final Map<UUID, SessaoSolo> partidas = new ConcurrentHashMap<>();
    private final HistoricoPartida historico =
            new HistoricoPartida(Path.of("historico-partidas.txt"));

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VisaoSolo criarPartida(@RequestBody CriarSoloPedido pedido) {
        Dificuldade dificuldade = pedido.dificuldade();

        if (dificuldade == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a dificuldade.");
        }

        UUID id = UUID.randomUUID();
        SessaoSolo sessao = new SessaoSolo(dificuldade, new JogoSolo(new Tabuleiro(dificuldade)));
        partidas.put(id, sessao);

        return montarVisao(id, sessao);
    }

    @GetMapping("/{id}")
    public VisaoSolo consultarPartida(@PathVariable("id") UUID id) {
        SessaoSolo sessao = buscarPartida(id);

        synchronized (sessao) {
            return montarVisao(id, sessao);
        }
    }

    @PostMapping("/{id}/jogadas")
    public JogadaSoloResposta jogar(
            @PathVariable("id") UUID id,
            @RequestBody JogadaSoloPedido pedido) {
        if (pedido.linha() == null || pedido.coluna() == null || pedido.acao() == null) {
            throw  new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Informe a linha, a coluna e ação.");
        }

        SessaoSolo sessao = buscarPartida(id);

        synchronized (sessao) {
            JogoSolo jogo = sessao.jogo();
            ResultadoJogada resultado = jogo.jogar(pedido.linha(), pedido.coluna(),
                    pedido.acao());

            if (resultado != ResultadoJogada.PARTIDA_ENCERRADA && jogo.estaEncerrada()) {
                try {
                    historico.salvarSolo(sessao.dificuldade(), jogo.getEstado());
                } catch (IOException erro) {
                    System.getLogger(SoloController.class.getName()).log(
                            System.Logger.Level.WARNING,
                            "Não foi possível salvar o resultado do solo.",
                            erro);
                }
            }

            return new JogadaSoloResposta(resultado, montarVisao(id, sessao));
        }
    }

    private SessaoSolo buscarPartida(UUID id) {
        SessaoSolo sessao = partidas.get(id);

        if (sessao == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida não encontrada.");
        }

        return sessao;
    }

    private VisaoSolo montarVisao(UUID id, SessaoSolo sessao) {
        return new VisaoSolo(
                id, sessao.dificuldade(), sessao.jogo().getEstado(),
                sessao.jogo().consultarTabuleiro()
        );
    }

    private record SessaoSolo(Dificuldade dificuldade, JogoSolo jogo) {}

    private record CriarSoloPedido(Dificuldade dificuldade) {}

    private record JogadaSoloPedido(Integer linha, Integer coluna, Acao acao) {}

    private record VisaoSolo(
            UUID id, Dificuldade dificuldade, EstadoPartida estado, String[][]tabuleiro
    ) {}

    public record JogadaSoloResposta(ResultadoJogada resultado, VisaoSolo partida) {}
}
