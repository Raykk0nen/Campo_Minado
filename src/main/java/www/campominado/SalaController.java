package www.campominado;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/salas")
public class SalaController {
    private final GerenciadorSalas gerenciador = new GerenciadorSalas();

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CriarSalaResposta criarSala(@RequestBody CriarSalaPedido pedido) {
        try {
            String codigo = gerenciador.criarSala(pedido.host(), pedido.dificuldade());
            return new CriarSalaResposta(codigo);
        } catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erro.getMessage(), erro);
        }
    }

    @PostMapping("/{codigo}/entrar")
    public EntrarSalaResposta entrarNaSala(
            @PathVariable("codigo") String codigo,
            @RequestBody EntrarSalaPedido pedido) {
        if (pedido.nome() == null || pedido.nome().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o nome do convidado.");
        }

        try {
            Sala sala = gerenciador.entrarNaSala(codigo, pedido.nome());

            return new EntrarSalaResposta(
                    codigo.strip(),
                    sala.getHost(),
                    sala.getConvidado(),
                    sala.getDificuldade()
            );
        } catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, erro.getMessage(), erro);
        } catch (IllegalStateException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    public record CriarSalaPedido(String host, Dificuldade dificuldade) {}

    public record CriarSalaResposta(String codigo){}

    public record EntrarSalaPedido(String nome) {}

    public record EntrarSalaResposta(
    String codigo, String host, String convidado,Dificuldade dificuldade) {}
}
