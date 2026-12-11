import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Biblioteca {
    private final Cadastro<Livro> livros = new Cadastro<>(Livro::getIsbn, Livro::atualizarDados);
    private final Cadastro<Exemplar> exemplares = new Cadastro<>(Exemplar::getPatrimonio, Exemplar::atualizarDados);
    private final Cadastro<Membro> membros = new Cadastro<>(Membro::getMatricula, Membro::atualizarDados);
    private final List<Reserva> reservas = new ArrayList<>();
    private final List<Emprestimo> emprestimos = new ArrayList<>();
    private final List<Multa> multas = new ArrayList<>();
    private final BigDecimal tarifaDiaria;

    public Biblioteca(BigDecimal tarifaDiaria) {
        if (tarifaDiaria == null || tarifaDiaria.signum() < 0) {
            throw new IllegalArgumentException("Informe uma tarifa diária válida.");
        }
        this.tarifaDiaria = tarifaDiaria;
    }

    public void cadastrarLivro(Livro livro) { livros.cadastrar(livro); }
    public Livro consultarLivro(String isbn) { return livros.consultar(isbn); }
    public void atualizarLivro(String isbn, Livro livro) { livros.atualizar(isbn, livro); }

    public void removerLivro(String isbn) {
        Livro livro = consultarLivro(isbn);
        if (exemplares.listar().stream().anyMatch(e -> e.getLivro() == livro)) {
            throw new IllegalStateException("O livro ainda possui exemplares cadastrados.");
        }
        livros.remover(isbn);
    }

    public void cadastrarExemplar(Exemplar exemplar) {
        exigirLivro(exemplar.getLivro());
        exemplares.cadastrar(exemplar);
        exemplar.getLivro().vincular(exemplar);
    }

    public Exemplar consultarExemplar(String patrimonio) { return exemplares.consultar(patrimonio); }
    public void atualizarExemplar(String patrimonio, Exemplar dados) { exemplares.atualizar(patrimonio, dados); }

    public void removerExemplar(String patrimonio) {
        Exemplar exemplar = consultarExemplar(patrimonio);
        if (exemplar == null) return;
        if (exemplar.estaEmprestado()) throw new IllegalStateException("Exemplar com empréstimo ativo.");
        exemplares.remover(patrimonio);
        exemplar.getLivro().desvincular(exemplar);
    }

    public void cadastrarMembro(Membro membro) { membros.cadastrar(membro); }
    public Membro consultarMembro(String matricula) { return membros.consultar(matricula); }
    public void atualizarMembro(String matricula, Membro membro) { membros.atualizar(matricula, membro); }

    public void removerMembro(String matricula) {
        Membro membro = consultarMembro(matricula);
        if (membro != null && membro.quantidadeAtivos() > 0) {
            throw new IllegalStateException("Membro com empréstimo ativo.");
        }
        membros.remover(matricula);
    }

    public List<Livro> consultarAcervo(String termo) {
        String busca = termo.strip().toLowerCase(Locale.ROOT);
        return livros.listar().stream().filter(livro ->
            livro.getTitulo().toLowerCase(Locale.ROOT).contains(busca)
            || livro.getAutor().toLowerCase(Locale.ROOT).contains(busca)
            || livro.getIsbn().contains(busca)).toList();
    }

    public boolean verificarDisponibilidade(Livro livro) {
        exigirLivro(livro);
        return livro.possuiDisponivel();
    }

    public Emprestimo processarEmprestimo(Membro membro, Exemplar exemplar, LocalDate retirada) {
        exigirMembroValido(membro);
        if (!membro.podeEmprestar()) throw new IllegalStateException("Limite de três empréstimos ativos.");
        if (exemplar == null || consultarExemplar(exemplar.getPatrimonio()) != exemplar) {
            throw new IllegalArgumentException("Exemplar não cadastrado.");
        }
        if (!exemplar.estaDisponivel()) {
            throw new IllegalStateException("Exemplar emprestado ou sem condições de uso.");
        }
        Emprestimo emprestimo = new Emprestimo(membro, exemplar, retirada);
        emprestimos.add(emprestimo);
        membro.registrar(emprestimo);
        exemplar.registrar(emprestimo);
        return emprestimo;
    }

    public Emprestimo processarDevolucao(Exemplar exemplar, LocalDate data) {
        for (Emprestimo emprestimo : emprestimos) {
            if (emprestimo.getExemplar() == exemplar && emprestimo.estaAtivo()) {
                emprestimo.encerrar(data);
                long dias = emprestimo.diasDeAtraso();
                if (dias > 0) {
                    BigDecimal valor = tarifaDiaria.multiply(BigDecimal.valueOf(dias));
                    multas.add(new Multa(emprestimo, valor));
                }
                return emprestimo;
            }
        }
        throw new IllegalStateException("Nenhum empréstimo ativo para este exemplar.");
    }

    public Reserva realizarReserva(Membro membro, Livro livro, LocalDate data) {
        exigirMembroValido(membro);
        exigirLivro(livro);
        if (!livro.aceitaReserva()) {
            throw new IllegalStateException("A reserva exige um exemplar emprestado e nenhum disponível.");
        }
        Reserva reserva = new Reserva(livro, membro, data);
        reservas.add(reserva);
        return reserva;
    }

    public List<Reserva> consultarReservas(Livro livro) {
        return reservas.stream().filter(r -> r.getLivro() == livro).toList();
    }

    public void removerReserva(Reserva reserva) { reservas.remove(reserva); }

    public List<Multa> consultarMultas(Membro membro) {
        return multas.stream().filter(multa -> multa.getMembro() == membro).toList();
    }

    public void atualizarPagamento(Multa multa, boolean paga) {
        if (!multas.contains(multa)) throw new IllegalArgumentException("Multa não registrada.");
        multa.atualizarPagamento(paga);
    }

    private void exigirLivro(Livro livro) {
        if (livro == null || consultarLivro(livro.getIsbn()) != livro) {
            throw new IllegalArgumentException("Livro não cadastrado.");
        }
    }

    private void exigirMembroValido(Membro membro) {
        if (membro == null || consultarMembro(membro.getMatricula()) != membro || !membro.isCadastroValido()) {
            throw new IllegalArgumentException("Cadastro de membro ausente ou inválido.");
        }
    }

    public static void main(String[] args) {
        // Tarifa ilustrativa para a demonstração. A biblioteca recebe o valor no construtor.
        Biblioteca biblioteca = new Biblioteca(new BigDecimal("1.00"));
        Livro livro = new Livro("Introdução à UML", "Ana Silva", "9780000000002");
        Exemplar exemplar = new Exemplar("EX-01", livro, "Bom", true);
        biblioteca.cadastrarLivro(livro);
        biblioteca.cadastrarExemplar(exemplar);

        Aluno aluno = new Aluno("Bruno", "A01", true);
        Professor professor = new Professor("Lia", "P01", true);
        Funcionario funcionario = new Funcionario("Caio", "F01", true);
        for (Membro membro : List.of(aluno, professor, funcionario)) {
            biblioteca.cadastrarMembro(membro);
            System.out.println(membro.getTipo() + " | " + membro.getNome());
        }

        DateTimeFormatter data = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate retirada = LocalDate.of(2026, 3, 1);
        System.out.println("\nHistórico de circulação");
        Emprestimo primeiro = biblioteca.processarEmprestimo(aluno, exemplar, retirada);
        imprimirEmprestimo(1, primeiro, data);

        Reserva reserva = biblioteca.realizarReserva(professor, livro, retirada.plusDays(1));
        System.out.printf("%s | Reserva do livro %s por %s%n", data.format(reserva.getDataReserva()),
                reserva.getLivro().getTitulo(), reserva.getMembro().getNome());

        biblioteca.processarDevolucao(exemplar, primeiro.getPrazo().plusDays(2));
        System.out.printf("%s | Devolução do exemplar %s por %s | 1º empréstimo encerrado%n",
                data.format(primeiro.getDevolucaoEfetiva()), exemplar.getPatrimonio(), aluno.getNome());
        for (Multa multa : biblioteca.consultarMultas(aluno)) {
            if (multa.getEmprestimo() == primeiro) {
                System.out.printf(Locale.forLanguageTag("pt-BR"), "Atraso de %d dias | Multa de R$ %.2f%n",
                        primeiro.diasDeAtraso(), multa.getValor());
            }
        }

        LocalDate novaRetirada = primeiro.getDevolucaoEfetiva().plusDays(1);
        Emprestimo segundo = biblioteca.processarEmprestimo(professor, exemplar, novaRetirada);
        biblioteca.removerReserva(reserva);
        imprimirEmprestimo(2, segundo, data);
    }

    private static void imprimirEmprestimo(int numero, Emprestimo emprestimo, DateTimeFormatter data) {
        Exemplar exemplar = emprestimo.getExemplar();
        System.out.printf("%s | %dº empréstimo | %s | Exemplar %s | Retirado por %s | Prazo %s%n",
                data.format(emprestimo.getRetirada()), numero, exemplar.getLivro().getTitulo(),
                exemplar.getPatrimonio(), emprestimo.getMembro().getNome(), data.format(emprestimo.getPrazo()));
    }
}
