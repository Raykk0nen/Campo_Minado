package www.campominado;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public class GerenciadorSalas {
    private final Map<String, Sala> salas = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public String criarSala(String host, Dificuldade dificuldade) {
        Sala sala = new Sala(host, dificuldade);
        String codigo;

        do {
            codigo = String.valueOf(100_000 + random.nextInt(900_000));
        } while (salas.putIfAbsent(codigo, sala) != null);

        return codigo;
    }

    public Sala buscarSala(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Informe o código da sala.");
        }

        Sala sala = salas.get(codigo.strip());

        if (sala == null) {
            throw new IllegalArgumentException("Sala não encontrada.");
        }

        return sala;
    }

    public Sala entrarNaSala(String codigo, String nome) {
        Sala sala = buscarSala(codigo);

        sala.entrar(nome);

        return sala;
    }
}
