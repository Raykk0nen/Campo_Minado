const porId = (id) => document.getElementById(id);
const tabuleiro = porId("tabuleiro");
const modeloCasa = porId("modelo-casa");
const botaoPronto = porId("marcar-pronto");
const botaoIniciar = porId("iniciar-competitivo");

const chaveSessao = "campo-minado:sessao";
const intervaloConsulta = 1000;
const intervaloToqueDuplo = 300;
const toquesPendentes = new Map();
const nomesDificuldade = Object.fromEntries(
    [...document.querySelectorAll('#form-solo input[name="dificuldade"]')].map((opcao) => [
        opcao.value, opcao.closest("label").querySelector("strong").textContent
    ])
);
const classesNumero = [
    "", "is-one", "is-two", "is-three", "is-four",
    "is-five", "is-six", "is-seven", "is-eight"
];
const mensagensJogada = {
    POSICAO_INVALIDA: "Essa posição está fora do tabuleiro.",
    ABERTURA_OBRIGATORIA: "Cave a primeira casa, no canto superior esquerdo, para começar.",
    PARTIDA_ENCERRADA: "A partida já terminou."
};

let sessao = recuperarSessao();
let ultimoPonteiro;
let versaoControles = 0;
let consultaAtual;
let proximaConsulta;

function recuperarSessao() {
    try {
        return JSON.parse(sessionStorage.getItem(chaveSessao));
    } catch {
        return null;
    }
}

function guardarSessao(atual) {
    try {
        const { modo, id, codigo, token } = atual;
        sessionStorage.setItem(chaveSessao, JSON.stringify({ modo, id, codigo, token }));
    } catch {
        // A página também funciona com a sessão guardada só em memória.
    }
}

function mostrarMensagem(id, texto = "", erro = false) {
    const elemento = porId(id);
    elemento.dataset.tipo = erro ? "erro" : "";
    elemento.textContent = texto;
}

async function requisitar(url, { metodo = "GET", dados, token, sinal } = {}) {
    const headers = {};
    if (token) {
        headers["X-Token-Jogador"] = token;
    }
    if (dados) {
        headers["Content-Type"] = "application/json";
    }

    const resposta = await fetch(url, {
        method: metodo,
        headers,
        body: dados ? JSON.stringify(dados) : undefined,
        signal: sinal,
        cache: "no-store"
    });

    if (!resposta.ok) {
        const erro = new Error("Resposta HTTP " + resposta.status);
        erro.status = resposta.status;
        throw erro;
    }
    return resposta.status === 204 ? null : resposta.json();
}

function telaAtual() {
    return location.hash.slice(1) || "inicio";
}

function continuaNaTela(atual, tela) {
    return atual === sessao && tela === telaAtual();
}

function urlSala(atual) {
    return "/api/salas/" + encodeURIComponent(atual.codigo);
}

function urlSolo(atual) {
    return "/api/solo/" + encodeURIComponent(atual.id);
}

// A criação e a entrada em partidas usam o mesmo fluxo de envio de formulário.
function ligarFormulario(id, mensagem, criarSessao, explicarErro) {
    const formulario = porId(id);
    const botao = formulario.querySelector('button[type="submit"]');

    formulario.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        if (botao.disabled) return;

        const origem = telaAtual();
        const dados = Object.fromEntries(new FormData(formulario));
        botao.disabled = true;
        mostrarMensagem(mensagem, "Aguarde…");

        try {
            const novaSessao = await criarSessao(dados);
            if (telaAtual() !== origem) return;

            cancelarConsulta();
            sessao = novaSessao;
            guardarSessao(sessao);
            mostrarMensagem("mensagem-partida");
            mostrarMensagem("mensagem-sala");
            limparSala();
            porId("detalhes-resultado").hidden = true;
            porId("titulo-resultado").textContent = "Resultado da partida";
            porId("resumo-resultado").textContent = "O resultado aparece quando a partida termina.";
            location.hash = sessao.modo === "Solo" ? "partida" : "sala";
        } catch (erro) {
            mostrarMensagem(mensagem, explicarErro(erro.status), true);
        } finally {
            botao.disabled = false;
            if (telaAtual() !== origem) mostrarMensagem(mensagem);
        }
    });
    botao.disabled = false;
}

ligarFormulario("form-solo", "mensagem-solo", async ({ dificuldade }) => {
    const visao = await requisitar("/api/solo", { metodo: "POST", dados: { dificuldade } });
    return { modo: "Solo", id: visao.id, dificuldade: visao.dificuldade, visao };
}, () => "Não deu pra criar a partida. Tente de novo.");

ligarFormulario("form-criar-sala", "mensagem-criar-sala", async ({ host, dificuldade }) => {
    const { codigo, token } = await requisitar("/api/salas", {
        metodo: "POST", dados: { host: host.trim(), dificuldade }
    });
    return { modo: "Competitivo", codigo, token };
}, (status) => status === 400 ? "Preencha seu nome e escolha a dificuldade." : "Não deu pra criar a sala. Tente de novo.");

ligarFormulario("form-entrar-sala", "mensagem-entrar-sala", async ({ codigo, nome }) => {
    const entrada = await requisitar(urlSala({ codigo }) + "/entrar", {
        metodo: "POST", dados: { nome: nome.trim() }
    });
    return { modo: "Competitivo", codigo: entrada.codigo, token: entrada.token };
}, (status) => ({
    400: "Preencha seu nome para entrar.",
    404: "Sala não encontrada. Confira o código.",
    409: "Essa sala já está cheia."
}[status] || "Não deu pra entrar na sala. Tente de novo."));

function cancelarConsulta() {
    clearTimeout(proximaConsulta);
    consultaAtual?.abort();
}

function mostrarStatusJogador(id, pronto) {
    const status = porId(id);
    status.textContent = pronto ? "Pronto" : "Aguardando";
    status.dataset.pronto = String(pronto);
}

function limparSala() {
    porId("retrato-convidado").dataset.presente = "false";
    porId("codigo-sala").value = "—";
    for (const id of ["dificuldade-sala", "nome-host", "nome-convidado"]) porId(id).textContent = "—";
    porId("copiar-codigo").disabled = true;
    mostrarStatusJogador("status-host", false);
    mostrarStatusJogador("status-convidado", false);
    botaoPronto.textContent = "Estou pronto";
    botaoPronto.disabled = true;
    botaoIniciar.hidden = true;
    botaoIniciar.disabled = true;
}

function atualizarSala(atual, resposta) {
    const { estado, participante, podeIniciar } = resposta;
    atual.participante = participante;
    atual.dificuldade = estado.dificuldade;
    atual.iniciada = estado.partidaIniciada;
    const anfitriao = participante === "PRIMEIRO";
    const jaPronto = anfitriao ? estado.hostPronto : estado.convidadoPronto;

    porId("codigo-sala").value = resposta.codigo;
    porId("dificuldade-sala").textContent = nomesDificuldade[estado.dificuldade];
    porId("nome-host").textContent = estado.host;
    porId("nome-convidado").textContent = estado.convidado ?? "—";
    porId("retrato-convidado").dataset.presente = String(Boolean(estado.convidado));
    porId("copiar-codigo").disabled = false;
    mostrarStatusJogador("status-host", estado.hostPronto);
    mostrarStatusJogador("status-convidado", estado.convidadoPronto);
    botaoPronto.disabled = !estado.convidado || jaPronto || atual.iniciada;
    botaoPronto.textContent = jaPronto ? "Você está pronto" : "Estou pronto";
    botaoIniciar.hidden = !anfitriao;
    botaoIniciar.disabled = !podeIniciar;
}

// Só mantém a consulta periódica enquanto a sala ou o duelo estiver em uso.
async function consultarCompetitivo(atual, tela) {
    if (!continuaNaTela(atual, tela) || atual.ocupada) return;

    cancelarConsulta();
    const controlador = new AbortController();
    consultaAtual = controlador;
    const opcoes = { token: atual.token, sinal: controlador.signal };
    const ativa = () => !controlador.signal.aborted && continuaNaTela(atual, tela);
    let repetir = tela !== "resultado" && !atual.encerrada;

    try {
        const base = urlSala(atual);
        if (tela === "sala" || !atual.participante) {
            const resposta = await requisitar(base, opcoes);
            if (!ativa()) return;

            if (!atual.participante || atual.falhaConsulta) mostrarMensagem("mensagem-sala");
            atual.falhaConsulta = false;
            atualizarSala(atual, resposta);
            if (tela === "sala") {
                if (atual.iniciada) {
                    location.hash = "partida";
                }
                return;
            }
            if (!atual.iniciada) {
                location.hash = "sala";
                return;
            }
        }

        const visao = await requisitar(base + "/partida", opcoes);
        if (ativa()) atualizarPartida(atual, visao);
    } catch (erro) {
        if (!ativa()) return;
        const disponivel = erro.status !== 404 && erro.status !== 403;
        repetir = repetir && disponivel;
        if (!disponivel) {
            if (tela === "sala") limparSala();
            if (tela === "partida") ocultarTabuleiro();
        }
        mostrarMensagem(
            tela === "sala" ? "mensagem-sala" : tela === "resultado" ? "resumo-resultado" : "mensagem-partida",
            disponivel ? "Não foi possível atualizar a partida." : "Essa sala não está disponível. Crie ou entre em outra.",
            true
        );
        atual.falhaConsulta = repetir;
    } finally {
        if (ativa() && repetir && !atual.encerrada) {
            proximaConsulta = setTimeout(() => consultarCompetitivo(atual, tela), intervaloConsulta);
        }
    }
}

async function enviarAcaoSala(acaoSala) {
    const atual = sessao;
    if (!atual || atual.ocupada || telaAtual() !== "sala") return;

    cancelarConsulta();
    atual.ocupada = true;
    botaoPronto.disabled = true;
    botaoIniciar.disabled = true;
    mostrarMensagem("mensagem-sala");

    try {
        await requisitar(urlSala(atual) + "/" + acaoSala, { metodo: "POST", token: atual.token });
    } catch {
        if (continuaNaTela(atual, "sala")) {
            mostrarMensagem("mensagem-sala", "Não deu pra atualizar a sala. Tente de novo.", true);
        }
    } finally {
        atual.ocupada = false;
        if (continuaNaTela(atual, "sala")) consultarCompetitivo(atual, "sala");
    }
}

botaoPronto.addEventListener("click", () => enviarAcaoSala("pronto"));
botaoIniciar.addEventListener("click", () => enviarAcaoSala("iniciar"));
porId("copiar-codigo").addEventListener("click", async () => {
    const codigo = porId("codigo-sala").value;
    try {
        await navigator.clipboard.writeText(codigo);
        mostrarMensagem("mensagem-sala", "Código copiado.");
    } catch {
        mostrarMensagem("mensagem-sala", "Selecione e copie o código exibido acima.", true);
    }
});

function montarCasas(linhas, colunas) {
    if (tabuleiro.dataset.colunas === String(colunas) && tabuleiro.children.length === linhas * colunas) {
        return;
    }

    const casas = document.createDocumentFragment();
    for (let linha = 0; linha < linhas; linha++) {
        for (let coluna = 0; coluna < colunas; coluna++) {
            const casa = modeloCasa.content.firstElementChild.cloneNode(true);
            casa.dataset.linha = String(linha);
            casa.dataset.coluna = String(coluna);
            casa.setAttribute("aria-keyshortcuts", "F");
            casas.append(casa);
        }
    }
    tabuleiro.dataset.colunas = String(colunas);
    tabuleiro.style.setProperty("--colunas", String(colunas));
    tabuleiro.replaceChildren(casas);
    porId("area-tabuleiro").scrollTo(0, 0);
}

function pintarCasa(casa, simbolo, abertura) {
    const fechada = simbolo === "◼";
    const marcada = simbolo === "⚐";
    const mina = simbolo === "✹";
    const vazio = simbolo === "◻";
    casa.dataset.simbolo = simbolo;
    casa.className = "tile board-cell";
    if (marcada) casa.classList.add("is-flagged");
    if (mina) casa.classList.add("is-mine");
    if (!fechada && !marcada && !mina) {
        casa.classList.add("is-open");
        const classe = classesNumero[Number(simbolo)];
        if (classe) casa.classList.add(classe);
    }
    if (abertura) casa.classList.add("is-focus");
    casa.textContent = fechada || vazio ? "" : marcada ? "⚑" : simbolo;

    const estado = fechada ? "fechada" : marcada ? "marcada" : mina ? "mina" : vazio ? "aberta, sem minas vizinhas" : simbolo;
    casa.setAttribute("aria-label", "Linha " + (Number(casa.dataset.linha) + 1) +
        ", coluna " + (Number(casa.dataset.coluna) + 1) + ", " + estado);
}

function desenharTabuleiro(matriz, encerrada, aberturaPendente) {
    const colunas = matriz[0].length;
    montarCasas(matriz.length, colunas);

    matriz.forEach((linha, i) => {
        linha.forEach((simbolo, j) => {
            const casa = tabuleiro.children[i * colunas + j];
            const abertura = aberturaPendente && i === 0 && j === 0;
            if (casa.dataset.simbolo !== simbolo || casa.classList.contains("is-focus") !== abertura) {
                pintarCasa(casa, simbolo, abertura);
            }
            const disponivel = simbolo === "◼" || simbolo === "⚐";
            casa.disabled = encerrada || !disponivel || (aberturaPendente && !abertura);
        });
    });
}

function ocultarTabuleiro() {
    porId("area-tabuleiro").hidden = true;
}

function atualizarPartida(atual, visao, resultadoJogada) {
    const competitivo = atual.modo === "Competitivo";
    const encerrada = competitivo ? visao.encerrada : visao.estado !== "EM_ANDAMENTO";
    const acabouAgora = encerrada && !atual.encerrada;
    const aberturaPendente = competitivo && !encerrada && visao.tabuleiro[0][0] === "◼";
    atual.visao = visao;
    atual.encerrada = encerrada;
    if (!competitivo) atual.dificuldade = visao.dificuldade;

    porId("modo-partida").textContent = atual.modo;
    porId("retrato-partida").classList.toggle("retrato-convidado", competitivo && atual.participante === "SEGUNDO");
    porId("dificuldade-partida").textContent = nomesDificuldade[atual.dificuldade];
    porId("aviso-tabuleiro").hidden = true;
    porId("area-tabuleiro").hidden = false;
    desenharTabuleiro(visao.tabuleiro, encerrada, aberturaPendente);

    if (encerrada) {
        mostrarMensagem("mensagem-partida", "Partida encerrada.");
        mostrarResultado(atual, visao);
        if (acabouAgora) location.hash = "resultado";
    } else if (aberturaPendente) {
        mostrarMensagem("mensagem-partida", mensagensJogada.ABERTURA_OBRIGATORIA);
    } else if (resultadoJogada || atual.falhaConsulta) {
        const mensagem = mensagensJogada[resultadoJogada];
        mostrarMensagem("mensagem-partida", mensagem, Boolean(mensagem));
    }
    atual.falhaConsulta = false;
}

// Mouse, teclado e toque passam pela mesma fila de jogadas.
function enfileirarJogada(casa, gesto) {
    const atual = sessao;
    if (!atual?.visao || casa.disabled || !continuaNaTela(atual, "partida")) return;

    const versao = versaoControles;
    atual.filaJogadas = (atual.filaJogadas ?? Promise.resolve()).then(() => {
        if (versao === versaoControles) return enviarJogada(atual, casa, gesto);
    });
}

function acaoDaCasa(casa, gesto) {
    const marcada = casa.dataset.simbolo === "⚐";
    if (casa.classList.contains("is-focus")) {
        return gesto === "bandeira" ? null : "CAVAR";
    }
    if (gesto === "bandeira") return marcada ? "DESMARCAR" : "MARCAR";
    if (gesto === "toque") return marcada ? "DESMARCAR" : "CAVAR";
    return marcada ? null : "CAVAR";
}

async function enviarJogada(atual, casa, gesto) {
    if (!continuaNaTela(atual, "partida") || atual.encerrada || casa.disabled || !casa.isConnected) return;

    const acao = acaoDaCasa(casa, gesto);
    if (!acao) return;

    cancelarConsulta();
    atual.ocupada = true;
    const dados = {
        linha: Number(casa.dataset.linha),
        coluna: Number(casa.dataset.coluna),
        acao
    };
    const competitivo = atual.modo === "Competitivo";
    const base = competitivo ? urlSala(atual) + "/partida" : urlSolo(atual);

    try {
        const jogada = await requisitar(base + "/jogadas", { metodo: "POST", dados, token: atual.token });
        const visao = competitivo ? await requisitar(base, { token: atual.token }) : jogada.partida;
        atual.visao = visao;
        if (continuaNaTela(atual, "partida")) atualizarPartida(atual, visao, jogada.resultado);
    } catch (erro) {
        if (continuaNaTela(atual, "partida")) {
            mostrarMensagem("mensagem-partida", erro.status === 404
                ? "Essa partida não está disponível. Comece outra pelo menu."
                : "Não deu pra confirmar a jogada. Confira a conexão e tente de novo.", true);
            if (erro.status === 404) ocultarTabuleiro();
        }
    } finally {
        atual.ocupada = false;
        if (competitivo && !atual.encerrada && continuaNaTela(atual, "partida")) {
            proximaConsulta = setTimeout(() => consultarCompetitivo(atual, "partida"), intervaloConsulta);
        }
    }
}

// Um toque espera a janela do segundo. No toque duplo, só a bandeira é enviada.
function tocarCasa(casa) {
    if (casa.classList.contains("is-focus")) {
        enfileirarJogada(casa, "cavar");
        return;
    }

    if (toquesPendentes.has(casa)) {
        clearTimeout(toquesPendentes.get(casa));
        toquesPendentes.delete(casa);
        enfileirarJogada(casa, "bandeira");
        return;
    }

    const espera = setTimeout(() => {
        toquesPendentes.delete(casa);
        enfileirarJogada(casa, "toque");
    }, intervaloToqueDuplo);
    toquesPendentes.set(casa, espera);
}

function veioDeToque(evento, casa) {
    if (evento.pointerType) return evento.pointerType === "touch";
    return ultimoPonteiro?.casa === casa && ultimoPonteiro.tipo === "touch";
}

tabuleiro.addEventListener("pointerdown", (evento) => {
    ultimoPonteiro = { casa: evento.target.closest(".board-cell"), tipo: evento.pointerType };
});

tabuleiro.addEventListener("pointercancel", () => { ultimoPonteiro = null; });

tabuleiro.addEventListener("click", (evento) => {
    const casa = evento.target.closest(".board-cell");
    if (!casa || casa.disabled) return;

    const toque = evento.detail > 0 && veioDeToque(evento, casa);
    ultimoPonteiro = null;
    if (toque) tocarCasa(casa);
    else enfileirarJogada(casa, "cavar");
});

tabuleiro.addEventListener("contextmenu", (evento) => {
    const casa = evento.target.closest(".board-cell");
    if (!casa) return;

    evento.preventDefault();
    if (!veioDeToque(evento, casa)) enfileirarJogada(casa, "bandeira");
});

tabuleiro.addEventListener("keydown", (evento) => {
    if (evento.key.toLowerCase() !== "f" || evento.repeat || evento.ctrlKey || evento.altKey || evento.metaKey) return;

    const casa = evento.target.closest(".board-cell");
    if (!casa) return;
    evento.preventDefault();
    enfileirarJogada(casa, "bandeira");
});

function formatarTempo(duracao) {
    let segundos = duracao;
    if (typeof duracao === "string") {
        const partes = /^PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d+)?)S)?$/.exec(duracao);
        if (!partes) return "";
        segundos = Number(partes[1] || 0) * 3600 + Number(partes[2] || 0) * 60 + Number(partes[3] || 0);
    }
    if (!Number.isFinite(segundos)) return "";
    const total = Math.floor(segundos);
    const minutos = Math.floor(total / 60);
    return minutos ? minutos + " min " + (total % 60) + " s" : total + " s";
}

function mostrarResultado(atual, visao) {
    const competitivo = atual.modo === "Competitivo";
    const venceu = competitivo ? visao.resultado.vencedor === atual.participante : visao.estado === "VITORIA";
    const motivo = competitivo ? visao.resultado.motivo : venceu ? "TABULEIRO_LIMPO" : "BOMBA_REVELADA";
    const resumo = motivo === "TABULEIRO_LIMPO"
        ? (venceu ? "Você limpou o tabuleiro." : "O adversário limpou o tabuleiro primeiro.")
        : (venceu ? "O adversário encontrou uma mina." : "Você encontrou uma mina.");
    const tempo = competitivo ? formatarTempo(visao.resultado.duracao) : "";

    porId("titulo-resultado").textContent = venceu ? "Você venceu!" : "Você perdeu";
    porId("resumo-resultado").textContent = resumo;
    porId("modo-resultado").textContent = atual.modo;
    porId("dificuldade-resultado").textContent = nomesDificuldade[atual.dificuldade];
    porId("tempo-resultado").textContent = tempo;
    porId("linha-tempo-resultado").hidden = !tempo;
    porId("detalhes-resultado").hidden = false;
}

async function carregarHistorico(sinal) {
    const lista = porId("lista-historico");
    const vazio = porId("historico-vazio");
    lista.replaceChildren();
    vazio.hidden = true;
    mostrarMensagem("mensagem-historico", "Carregando histórico…");

    try {
        const { partidas } = await requisitar("/api/historico", { sinal });
        if (sinal.aborted || telaAtual() !== "historico") return;

        const modelo = porId("modelo-partida-historico").content.firstElementChild;
        const itens = [...partidas].reverse().map((linha) => {
            const item = modelo.cloneNode(true);
            item.textContent = linha;
            return item;
        });
        lista.replaceChildren(...itens);
        vazio.hidden = itens.length > 0;
        if (!itens.length) vazio.textContent = "Nenhuma partida concluída ainda.";
        mostrarMensagem("mensagem-historico");
    } catch {
        if (!sinal.aborted && telaAtual() === "historico") {
            mostrarMensagem("mensagem-historico", "Não foi possível consultar o histórico agora.", true);
        }
    }
}

async function atualizarTela() {
    cancelarConsulta();
    versaoControles++;
    for (const espera of toquesPendentes.values()) clearTimeout(espera);
    toquesPendentes.clear();
    ultimoPonteiro = null;
    const tela = telaAtual();
    const atual = sessao;

    if (tela === "historico") {
        consultaAtual = new AbortController();
        carregarHistorico(consultaAtual.signal);
        return;
    }
    if (tela === "sala") {
        if (atual?.modo === "Competitivo") {
            if (!atual.participante) mostrarMensagem("mensagem-sala", "Consultando a sala…");
            consultarCompetitivo(atual, tela);
        } else {
            limparSala();
            mostrarMensagem("mensagem-sala", "Crie ou entre em uma sala pelo menu Competitivo.");
        }
        return;
    }

    if (tela === "resultado" && atual?.encerrada && atual.visao) {
        mostrarResultado(atual, atual.visao);
    }
    if (tela !== "partida" && tela !== "resultado") return;
    if (tela === "resultado" && (atual?.encerrada || !atual)) return;

    if (tela === "partida" && !atual?.visao) ocultarTabuleiro();
    if (!atual) {
        mostrarMensagem("mensagem-partida", "Escolha um modo para começar uma partida.");
        return;
    }

    if (atual.visao && tela === "partida") {
        atualizarPartida(atual, atual.visao);
        if (atual.modo === "Solo") return;
    }
    if (atual.ocupada) return;
    if (atual.modo === "Competitivo") {
        consultarCompetitivo(atual, tela);
        return;
    }

    const controlador = new AbortController();
    consultaAtual = controlador;
    try {
        const visao = await requisitar(urlSolo(atual), { sinal: controlador.signal });
        if (!controlador.signal.aborted && continuaNaTela(atual, tela)) atualizarPartida(atual, visao);
    } catch {
        if (!controlador.signal.aborted && continuaNaTela(atual, tela)) {
            const mensagem = tela === "resultado" ? "resumo-resultado" : "mensagem-partida";
            mostrarMensagem(mensagem, "Não foi possível consultar a partida. Comece outra pelo menu.", true);
        }
    }
}

const iniciarAbertura = porId("iniciar-abertura");
const transicaoAbertura = porId("transicao-abertura");

iniciarAbertura.addEventListener("click", async (evento) => {
    if (evento.button !== 0 || evento.altKey || evento.ctrlKey || evento.metaKey || evento.shiftKey ||
        matchMedia("(prefers-reduced-motion: reduce)").matches || !transicaoAbertura.animate) return;
    evento.preventDefault();
    if (!transicaoAbertura.hidden) return;

    const telaDeOrigem = location.hash;
    const caixa = iniciarAbertura.getBoundingClientRect();
    const x = Math.round(caixa.left + caixa.width / 2);
    const y = Math.round(caixa.top + caixa.height / 2);
    const raio = Math.ceil(Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y))) + 8;
    const centro = " at " + x + "px " + y + "px)";
    transicaoAbertura.hidden = false;

    try {
        await transicaoAbertura.animate([
            {clipPath: "circle(0px" + centro},
            {clipPath: "circle(" + raio + "px" + centro}
        ], {duration: 420, easing: "steps(16, end)", fill: "forwards"}).finished;

        if (location.hash !== telaDeOrigem) return;
        location.hash = iniciarAbertura.hash;
        porId("titulo-modos").focus({preventScroll: true});
        await transicaoAbertura.animate([{opacity: 1}, {opacity: 0}],
            {duration: 260, easing: "steps(8, end)", fill: "forwards"}).finished;
    } finally {
        transicaoAbertura.hidden = true;
        for (const animacao of transicaoAbertura.getAnimations()) animacao.cancel();
    }
});

window.addEventListener("hashchange", atualizarTela);
atualizarTela();
