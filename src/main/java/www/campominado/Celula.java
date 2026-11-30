package www.campominado;

public class Celula {
    private boolean temBomba;
    private boolean revelada;
    private boolean marcada;
    private int bombasVizinhas;

    public Celula() {
        this.temBomba = false;
        this.revelada = false;
        this.marcada = false;
        this.bombasVizinhas = 0;
    }
    public void revelar() {
        this.revelada = true;
    }

    public void definirMarcacao(boolean marcada) {
        if (!this.revelada) {
            this.marcada = marcada;
        }
    }

    public String getSimbolos() {
        if (this.marcada) {
            return "⚐";
        }
        if (!this.revelada) {
            return "◼";
        }
        if (this.temBomba) {
            return "✹";
        }
        if (this.bombasVizinhas == 0) {
            return "◻";
        }
        return String.valueOf(bombasVizinhas);
    }

    public boolean isTemBomba() {
        return this.temBomba;
    }
    public void setTemBomba(boolean temBomba) {
        this.temBomba = temBomba;
    }
    public boolean isRevelada() {
        return this.revelada;
    }
    public boolean isMarcada() {
        return this.marcada;
    }

    public int getBombasVizinhas() {
        return this.bombasVizinhas;
    }
    public void setBombasVizinhas(int bombasVizinhas) {
        this.bombasVizinhas = bombasVizinhas;
    }
}
