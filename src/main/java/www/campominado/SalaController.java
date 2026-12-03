package www.campominado;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// O controller recebe as requisições HTTP e devolve as respostas em JSON.
// Todas as rotas desta classe começam com /api/salas.
@RestController
@RequestMapping("/api/salas")
public class SalaController {
    // O gerenciador cuida das salas. O controller só faz a comunicação com a API.
    // final impede que essa referência seja trocada por outro gerenciador.
    private final GerenciadorSalas gerenciador = new GerenciadorSalas();

    // POST /api/salas é usado para criar uma sala. Se der certo, retorna HTTP 201 (Created).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    // @RequestBody transforma os dados do JSON enviado pelo cliente em um objeto CriarSalaPedido.
    public CriarSalaResposta criarSala(@RequestBody CriarSalaPedido pedido) {
        try {
            // Pega o nome do host e a dificuldade do pedido e passa para o gerenciador.
            // O gerenciador cria a sala e gera um código de 6 dígitos que ainda não está em uso.
            String codigo = gerenciador.criarSala(pedido.host(), pedido.dificuldade());
            // Devolve o código da sala para o cliente, no formato {"codigo": "123456"} (exemplo).
            return new CriarSalaResposta(codigo);
        // Se os dados forem inválidos (ex.: host vazio ou dificuldade inválida), cai no catch.
        } catch (IllegalArgumentException erro) {
            // Transforma o erro do Java em uma resposta HTTP 400 (Bad Request).
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erro.getMessage(), erro);
        }
    }

    // Record é uma forma mais curta de criar uma classe para guardar dados.
    // Este representa os dados recebidos: host (quem cria a sala) e dificuldade (enum).
    // host() e dificuldade() são os métodos de acesso gerados pelo próprio Java.
    public record CriarSalaPedido(String host, Dificuldade dificuldade) {}

    // Este record representa a resposta da API. Só devolve o código da sala criada.
    public record CriarSalaResposta(String codigo){}
}
