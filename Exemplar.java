import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Exemplar {
    private final String patrimonio;
    private final Livro livro;
    private String estadoConservacao;
    private boolean adequadoParaUso;
    private final List<Emprestimo> emprestimos = new ArrayList<>();

    public Exemplar(String patrimonio, Livro livro, String estado, boolean adequado) {
        this.patrimonio = patrimonio;
        this.livro = Objects.requireNonNull(livro);
        this.estadoConservacao = estado;
        this.adequadoParaUso = adequado;
    }

    public Livro getLivro() { return livro; }
    public String getPatrimonio() { return patrimonio; }
    public String getEstadoConservacao() { return estadoConservacao; }
    public boolean estaEmprestado() {
        return emprestimos.stream().anyMatch(Emprestimo::estaAtivo);
    }

    public boolean estaDisponivel() { return adequadoParaUso && !estaEmprestado(); }

    public void regularizar(String estado) {
        estadoConservacao = estado;
        adequadoParaUso = true;
    }

    void registrar(Emprestimo emprestimo) { emprestimos.add(emprestimo); }

    void atualizarDados(Exemplar dados) {
        if (livro != dados.livro) throw new IllegalArgumentException("Confira o livro do exemplar.");
        estadoConservacao = dados.estadoConservacao;
        adequadoParaUso = dados.adequadoParaUso;
    }
}
