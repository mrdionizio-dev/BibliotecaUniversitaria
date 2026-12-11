import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class Emprestimo {
    private final Membro membro;
    private final Exemplar exemplar;
    private final LocalDate retirada;
    private final LocalDate prazo;
    private LocalDate devolucaoEfetiva;

    Emprestimo(Membro membro, Exemplar exemplar, LocalDate retirada) {
        this.membro = membro;
        this.exemplar = exemplar;
        this.retirada = Objects.requireNonNull(retirada);
        this.prazo = retirada.plusDays(14);
    }

    public Membro getMembro() { return membro; }
    public Exemplar getExemplar() { return exemplar; }
    public LocalDate getRetirada() { return retirada; }
    public LocalDate getPrazo() { return prazo; }
    public LocalDate getDevolucaoEfetiva() { return devolucaoEfetiva; }
    public boolean estaAtivo() { return devolucaoEfetiva == null; }

    public void encerrar(LocalDate data) {
        if (!estaAtivo() || data.isBefore(retirada)) {
            throw new IllegalStateException("Confira o empréstimo e a data de devolução.");
        }
        devolucaoEfetiva = data;
    }

    public long diasDeAtraso() {
        return estaAtivo() ? 0 : Math.max(0, ChronoUnit.DAYS.between(prazo, devolucaoEfetiva));
    }
}
