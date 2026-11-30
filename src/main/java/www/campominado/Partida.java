package www.campominado;

public abstract class Partida {
    public abstract boolean estaEncerrada();

    public final boolean estaEmAndamento() {
        return !estaEncerrada();
    }
}
