public final class Professor extends Membro {
    public Professor(String nome, String matricula, boolean cadastroValido) {
        super(nome, matricula, cadastroValido);
    }

    @Override
    public String getTipo() {
        return "Professor";
    }
}
