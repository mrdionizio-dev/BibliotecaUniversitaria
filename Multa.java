import java.math.BigDecimal;

public class Multa {
    private final Emprestimo emprestimo;
    private final Membro membro;
    private final BigDecimal valor;
    private boolean paga;

    Multa(Emprestimo emprestimo, BigDecimal valor) {
        this.emprestimo = emprestimo;
        this.membro = emprestimo.getMembro();
        this.valor = valor;
    }

    public Emprestimo getEmprestimo() { return emprestimo; }
    public Membro getMembro() { return membro; }
    public BigDecimal getValor() { return valor; }
    public boolean isPaga() { return paga; }
    public void atualizarPagamento(boolean paga) { this.paga = paga; }
}
