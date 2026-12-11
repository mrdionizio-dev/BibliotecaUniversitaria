import java.time.LocalDate;
import java.util.Objects;

public class Reserva {
    private final Livro livro;
    private final Membro membro;
    private final LocalDate dataReserva;

    Reserva(Livro livro, Membro membro, LocalDate dataReserva) {
        this.livro = livro;
        this.membro = membro;
        this.dataReserva = Objects.requireNonNull(dataReserva);
    }

    public Livro getLivro() { return livro; }
    public Membro getMembro() { return membro; }
    public LocalDate getDataReserva() { return dataReserva; }
}
