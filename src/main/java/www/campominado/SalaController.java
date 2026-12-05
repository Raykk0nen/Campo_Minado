package www.campominado;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PathVariable;
import www.campominado.JogoCompetitivo.Participante;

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

            Sala sala = gerenciador.buscarSala(codigo);
           return new CriarSalaResposta(codigo, sala.getTokenHost());
        // Se os dados forem inválidos (ex.: host vazio ou dificuldade inválida), cai no catch.
        } catch (IllegalArgumentException erro) {
            // Transforma o erro do Java em uma resposta HTTP 400 (Bad Request).
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erro.getMessage(), erro);
        }
    }

    // Essa rota permite que um convidado entre em uma sala usando o código dela.
    // Exemplo: POST /api/salas/123456/entrar.
    @PostMapping("/{codigo}/entrar")
    public EntrarSalaResposta entrarNaSala(
            // @PathVariable pega o código que veio no endereço da requisição.
            @PathVariable("codigo") String codigo,
            // @RequestBody pega o nome do convidado que veio no JSON.
            @RequestBody EntrarSalaPedido pedido) {
        // Verifica se o nome foi informado. isBlank também pega nomes só com espaços.
        if (pedido.nome() == null || pedido.nome().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o nome do convidado.");
        }

        try {
            // O gerenciador busca a sala pelo código e tenta colocar o convidado nela.
            Sala sala = gerenciador.entrarNaSala(codigo, pedido.nome());

            // Se deu certo, devolve os dados da sala. strip() remove espaços nas pontas do código.
            return new EntrarSalaResposta(
                    codigo.strip(),
                    sala.getHost(),
                    sala.getConvidado(),
                    sala.getDificuldade(),
                    sala.getTokenConvidado()
            );
        } catch (IllegalArgumentException erro) {
            // HTTP 404: a busca da sala falhou, por exemplo se o código não existir.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, erro.getMessage(), erro);
        } catch (IllegalStateException erro) {
            // HTTP 409: a entrada não pode ser feita, por exemplo se a sala estiver cheia.
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    @PostMapping("/{codigo}/pronto")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarPronto(
            @PathVariable("codigo") String codigo,
            @RequestHeader(value = "X-Token-Jogador", required = false) String token) {
        Sala sala = buscarSala(codigo);
        Participante participante = exigirParticipante(sala, token);

        try {
            sala.marcarPronto(participante);
        } catch (IllegalStateException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    @PostMapping("/{codigo}/iniciar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void iniciarPartida(
            @PathVariable("codigo") String codigo,
            @RequestHeader(value = "X-Token-Jogador", required = false) String token) {
        Sala sala = buscarSala(codigo);
        Participante participante = exigirParticipante(sala, token);

        if (participante != Participante.PRIMEIRO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Só o host pode começar a partida.");
        }

        try {
            sala.iniciarPartida(participante);
        } catch (IllegalStateException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    @GetMapping("/{codigo}")
    public ConsultarSalaResposta consultarSala(
            @PathVariable("codigo") String codigo,
            @RequestHeader(value = "X-Token-Jogador",  required = false) String token){
        Sala sala = buscarSala(codigo);
        Participante participante = exigirParticipante(sala, token);
        Sala.EstadoSala estado = sala.consultarEstado();

        boolean podeIniciar = participante == Participante.PRIMEIRO
                && estado.hostPronto()
                && estado.convidadoPronto()
                && !estado.partidaIniciada();

        return new ConsultarSalaResposta(codigo.strip(), participante, podeIniciar,
        estado);
    }

    @GetMapping("/{codigo}/partida")
    public Sala.VisaoPartida consultarPartida(
            @PathVariable("codigo") String codigo,
            @RequestHeader(value = "X-Token-Jogador", required = false) String token) {
        Sala sala = buscarSala(codigo);
        Participante participante = exigirParticipante(sala, token);

        try {
            return sala.consultarPartida(participante);
        } catch (IllegalStateException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    @PostMapping("/{codigo}/partida/jogadas")
    public JogadaResposta jogar(
            @PathVariable("codigo") String codigo,
            @RequestHeader(value = "X-Token-Jogador", required = false) String token,
            @RequestBody JogadaPedido pedido) {
        Sala sala = buscarSala(codigo);
        Participante participante = exigirParticipante(sala, token);

        if (pedido.linha() == null || pedido.coluna() == null || pedido.acao() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Informe a linha, a coluna e a ação.");
        }
        try {
            ResultadoJogada resultado =
                    sala.jogar(participante, pedido.linha(), pedido.coluna(), pedido.acao());

            return new JogadaResposta(resultado);
        } catch (IllegalStateException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, erro.getMessage(), erro);
        }
    }

    private Sala buscarSala(String codigo) {
        try {
            return gerenciador.buscarSala(codigo);
        }  catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, erro.getMessage(), erro);
        }
    }

    private Participante exigirParticipante(Sala sala, String token) {
        Participante participante = sala.identificarParticipante(token);

        if (participante == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Token inválido para esta sala");
        }

        return participante;
    }

    public record ConsultarSalaResposta(
            String codigo,
            Participante participante,
            boolean podeIniciada,
            Sala.EstadoSala estado) {}

    // Record é uma forma mais curta de criar uma classe para guardar dados.
    // Este representa os dados recebidos: host (quem cria a sala) e dificuldade (enum).
    // host() e dificuldade() são os métodos de acesso gerados pelo próprio Java.
    public record CriarSalaPedido(String host, Dificuldade dificuldade) {}

    public record JogadaPedido (Integer linha, Integer coluna, Acao acao) {}

    public record JogadaResposta(ResultadoJogada resultado) {}

    // Este record representa a resposta da API. Só devolve o código da sala criada.
    public record CriarSalaResposta(String codigo, String token){}

    // Guarda o nome enviado pelo convidado para entrar na sala.
    public record EntrarSalaPedido(String nome) {}

    // Guarda os dados da sala que serão devolvidos ao cliente depois da entrada.
    public record EntrarSalaResposta(
    String codigo, String host, String convidado,Dificuldade dificuldade, String token) {}
}
