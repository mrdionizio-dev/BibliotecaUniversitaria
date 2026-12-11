public final class Funcionario extends Membro {
    public Funcionario(String nome, String matricula, boolean cadastroValido) {
        super(nome, matricula, cadastroValido);
    }

    @Override
    public String getTipo() {
        return "Funcionario";
    }
}
