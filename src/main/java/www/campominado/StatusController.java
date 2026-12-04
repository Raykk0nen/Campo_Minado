package www.campominado;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Controller simples para conferir se a API está respondendo.
@RestController
public class StatusController {
    // GET é usado para consultar informações, sem criar ou alterar dados.
    // Ao acessar /api/status, o Spring executa o método status().
    @GetMapping("/api/status")
    public Map<String, String> status(){
        // Map.of cria um mapa que não pode ser alterado, com chave "status" e valor "OK".
        // O Spring converte esse mapa em JSON: {"status": "OK"}, normalmente com HTTP 200.
        // Isso confirma que essa rota respondeu, não que todas as funções do jogo estão funcionando.
        return Map.of("status", "OK");
    }
}
