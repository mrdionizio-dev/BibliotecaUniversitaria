import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class Cadastro<T> {
    private final List<T> registros = new ArrayList<>();
    private final Function<T, String> chaveDe;
    private final BiConsumer<T, T> copiarDados;

    public Cadastro(Function<T, String> chaveDe, BiConsumer<T, T> copiarDados) {
        this.chaveDe = chaveDe;
        this.copiarDados = copiarDados;
    }

    public void cadastrar(T item) {
        String chave = Objects.requireNonNull(chaveDe.apply(item));
        if (chave.isBlank() || consultar(chave) != null) {
            throw new IllegalArgumentException("Chave vazia ou já cadastrada: " + chave);
        }
        registros.add(item);
    }

    public T consultar(String chave) {
        for (T item : registros) {
            if (chaveDe.apply(item).equals(chave)) return item;
        }
        return null;
    }

    public void atualizar(String chave, T item) {
        T atual = consultar(chave);
        if (atual == null || !chave.equals(chaveDe.apply(item))) {
            throw new IllegalArgumentException("Confira a chave do registro.");
        }
        // Preserva o objeto referenciado por empréstimos e reservas.
        copiarDados.accept(atual, item);
    }

    public void remover(String chave) {
        registros.remove(consultar(chave));
    }

    public List<T> listar() {
        return List.copyOf(registros);
    }
}
