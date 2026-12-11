import java.util.ArrayList;
import java.util.List;

public class Livro {
    private String titulo;
    private String autor;
    private final String isbn;
    private final List<Exemplar> exemplares = new ArrayList<>();

    public Livro(String titulo, String autor, String isbn) {
        this.titulo = titulo;
        this.autor = autor;
        this.isbn = isbn;
    }

    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getIsbn() { return isbn; }

    public boolean possuiEmprestado() {
        return exemplares.stream().anyMatch(Exemplar::estaEmprestado);
    }

    public boolean possuiDisponivel() {
        return exemplares.stream().anyMatch(Exemplar::estaDisponivel);
    }

    public boolean aceitaReserva() {
        return possuiEmprestado() && !possuiDisponivel();
    }

    void vincular(Exemplar exemplar) { exemplares.add(exemplar); }
    void desvincular(Exemplar exemplar) { exemplares.remove(exemplar); }
    void atualizarDados(Livro dados) {
        titulo = dados.titulo;
        autor = dados.autor;
    }
}
