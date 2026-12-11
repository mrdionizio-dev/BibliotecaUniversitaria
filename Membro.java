import java.util.ArrayList;
import java.util.List;

public abstract class Membro {
    private String nome;
    private final String matricula;
    private boolean cadastroValido;
    private final List<Emprestimo> emprestimos = new ArrayList<>();

    protected Membro(String nome, String matricula, boolean cadastroValido) {
        this.nome = nome;
        this.matricula = matricula;
        this.cadastroValido = cadastroValido;
    }

    public abstract String getTipo();

    public String getNome() { return nome; }
    public String getMatricula() { return matricula; }
    public boolean isCadastroValido() { return cadastroValido; }

    public int quantidadeAtivos() {
        return (int) emprestimos.stream().filter(Emprestimo::estaAtivo).count();
    }

    public boolean podeEmprestar() {
        return cadastroValido && quantidadeAtivos() < 3;
    }

    void registrar(Emprestimo emprestimo) { emprestimos.add(emprestimo); }

    void atualizarDados(Membro dados) {
        if (getClass() != dados.getClass()) {
            throw new IllegalArgumentException("A atualização requer o mesmo tipo de membro.");
        }
        nome = dados.nome;
        cadastroValido = dados.cadastroValido;
    }
}
