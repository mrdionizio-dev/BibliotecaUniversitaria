public final class Aluno extends Membro {
    public Aluno(String nome, String matricula, boolean cadastroValido) {
        super(nome, matricula, cadastroValido);
    }

    @Override
    public String getTipo() {
        return "Aluno";
    }
}
