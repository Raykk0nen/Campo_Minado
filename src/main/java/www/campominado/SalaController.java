package www.campominado;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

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

    public record CriarSalaPedido(String host, Dificuldade dificuldade) {}

    public record CriarSalaResposta(String codigo){}
}
