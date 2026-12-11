import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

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
            || livro.getIsbn().toLowerCase(Locale.ROOT).contains(busca)).toList();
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
        demonstrarFluxo();
        new Exemplos().executar();
    }

    private static void demonstrarFluxo() {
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

        LocalDate retirada = LocalDate.of(2026, 3, 1);
        Emprestimo emprestimo = biblioteca.processarEmprestimo(aluno, exemplar, retirada);
        System.out.println("Prazo para devolução: " + emprestimo.getPrazo());
        Reserva reserva = biblioteca.realizarReserva(professor, livro, retirada.plusDays(1));
        System.out.println("Reserva de " + reserva.getLivro().getTitulo() + " para " + reserva.getMembro().getNome());
        biblioteca.processarDevolucao(exemplar, emprestimo.getPrazo().plusDays(2));
        List<Multa> multas = biblioteca.consultarMultas(aluno);
        if (multas.isEmpty()) {
            System.out.println("Devolução sem multa.");
        } else {
            System.out.println("Atraso: " + emprestimo.diasDeAtraso() + " dias | Multa: R$ "
                    + multas.getFirst().getValor().toPlainString());
        }
    }

    // Cada exemplo começa com um acervo novo para poder ser executado isoladamente.
    private static final class Cenario {
        final Biblioteca b = new Biblioteca(new BigDecimal("1.50"));
        final Livro livro = new Livro("Introdução à UML", "Ana Silva", "ISBN-1");
        final Membro aluno = new Aluno("Bruno", "A01", true);
        final Membro professora = new Professor("Lia", "P01", true);
        final LocalDate dia = LocalDate.of(2026, 12, 25);
        final Exemplar exemplar;

        Cenario() {
            b.cadastrarLivro(livro);
            b.cadastrarMembro(aluno);
            b.cadastrarMembro(professora);
            exemplar = adicionarExemplar("E1", true);
        }

        Exemplar adicionarExemplar(String patrimonio, boolean adequado) {
            Exemplar novo = new Exemplar(patrimonio, livro, adequado ? "Bom" : "Danificado", adequado);
            b.cadastrarExemplar(novo);
            return novo;
        }

        Emprestimo emprestar() {
            return b.processarEmprestimo(aluno, exemplar, dia);
        }

        Reserva reservar() {
            return b.realizarReserva(professora, livro, dia);
        }
    }

    private static final class Exemplos {
        private int total;
        private int falhas;

        private void testar(String esperado, Consumer<Cenario> teste) {
            total++;
            try {
                teste.accept(new Cenario());
                System.out.println("PASSOU | " + esperado);
            } catch (RuntimeException | AssertionError erro) {
                falhas++;
                System.out.println("FALHOU | " + esperado + " | " + erro);
            }
        }

        private static void conferir(boolean resultado) {
            if (!resultado) throw new AssertionError("Resultado diferente do esperado.");
        }

        private static void esperarRecusa(Class<? extends RuntimeException> tipo, Runnable operacao) {
            try {
                operacao.run();
            } catch (RuntimeException erro) {
                if (!tipo.isInstance(erro)) throw erro;
                System.out.println("  Motivo da recusa: " + erro.getMessage());
                return;
            }
            throw new AssertionError("A operação deveria ter sido recusada.");
        }

        void executar() {
            testarCadastros();
            testarEmprestimos();
            testarReservas();
            testarDevolucoes();
            System.out.printf("%nResultado: %d de %d exemplos passaram.%n", total - falhas, total);
            if (falhas > 0) throw new AssertionError("Verifique os exemplos marcados como FALHOU.");
        }

        private void testarCadastros() {
            System.out.println("\nUC01, UC02 e UC06–08 | Acervo, cadastros e tipos de membro");
            testar("Consulta por título, autor e ISBN; pesquisa sem resultado", c -> {
                for (String termo : List.of(" uml ", "ANA", "ISBN-1")) {
                    conferir(c.b.consultarAcervo(termo).equals(List.of(c.livro)));
                }
                conferir(c.b.consultarAcervo("inexistente").isEmpty());
            });
            testar("Aluno, professor e funcionário respondem a getTipo() pela referência Membro", c -> {
                Membro funcionario = new Funcionario("Caio", "F01", true);
                c.b.cadastrarMembro(funcionario);
                List<String> tipos = List.of(c.aluno, c.professora, funcionario).stream()
                        .map(Membro::getTipo).toList();
                conferir(tipos.equals(List.of("Aluno", "Professor", "Funcionario")));
            });
            testar("Cadastros podem ser consultados, atualizados e removidos", c -> {
                c.b.atualizarLivro("ISBN-1", new Livro("UML revisada", "Ana", "ISBN-1"));
                c.b.atualizarMembro("A01", new Aluno("Bruno Silva", "A01", true));
                c.b.atualizarExemplar("E1", new Exemplar("E1", c.livro, "Danificado", false));
                conferir(c.b.consultarLivro("ISBN-1").getTitulo().equals("UML revisada"));
                conferir(c.b.consultarMembro("A01").getNome().equals("Bruno Silva"));
                conferir(!c.b.consultarExemplar("E1").estaDisponivel());
                c.b.removerExemplar("E1");
                c.b.removerLivro("ISBN-1");
                c.b.removerMembro("A01");
                conferir(c.b.consultarExemplar("E1") == null && c.b.consultarLivro("ISBN-1") == null);
                conferir(c.b.consultarMembro("A01") == null);
            });
            testar("ISBN duplicado gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.cadastrarLivro(c.livro));
            });
            testar("Patrimônio duplicado gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.cadastrarExemplar(c.exemplar));
            });
            testar("Matrícula duplicada gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.cadastrarMembro(c.aluno));
            });
            testar("Chave vazia gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.cadastrarMembro(new Aluno("Bruno", " ", true)));
            });
            testar("Atualização com chave diferente gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.atualizarLivro("ISBN-1", new Livro("Outro", "Ana", "ISBN-2")));
            });
            testar("Exemplar de livro sem cadastro gera recusa", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.cadastrarExemplar(new Exemplar("E2", new Livro("Outro", "Ana", "2"), "Bom", true)));
            });
            testar("Livro com exemplar cadastrado permanece no acervo", c -> {
                esperarRecusa(IllegalStateException.class, () -> c.b.removerLivro("ISBN-1"));
                conferir(c.b.consultarLivro("ISBN-1") == c.livro);
            });
        }

        private void testarEmprestimos() {
            System.out.println("\nUC03 | Empréstimo");
            testar("Empréstimo ativo vincula membro e exemplar; prazo de 14 dias atravessa o ano", c -> {
                Emprestimo e = c.emprestar();
                conferir(e.getMembro() == c.aluno && e.getExemplar() == c.exemplar && e.estaAtivo());
                conferir(e.getPrazo().equals(LocalDate.of(2027, 1, 8)));
                conferir(c.aluno.quantidadeAtivos() == 1 && !c.b.verificarDisponibilidade(c.livro));
            });
            testar("Membro ausente impede empréstimo", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.processarEmprestimo(null, c.exemplar, c.dia));
            });
            testar("Cadastro inválido impede empréstimo", c -> {
                c.b.atualizarMembro("A01", new Aluno("Bruno", "A01", false));
                esperarRecusa(IllegalArgumentException.class, () -> c.emprestar());
            });
            testar("Exemplar ausente impede empréstimo", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.processarEmprestimo(c.aluno, null, c.dia));
            });
            testar("Exemplar emprestado recusa um segundo empréstimo", c -> {
                c.emprestar();
                esperarRecusa(IllegalStateException.class, () -> c.b.processarEmprestimo(c.professora, c.exemplar, c.dia));
                conferir(c.professora.quantidadeAtivos() == 0);
            });
            testar("Exemplar danificado só pode ser emprestado após regularização", c -> {
                Exemplar outro = c.adicionarExemplar("E2", false);
                esperarRecusa(IllegalStateException.class, () -> c.b.processarEmprestimo(c.aluno, outro, c.dia));
                outro.regularizar("Restaurado");
                conferir(c.b.processarEmprestimo(c.aluno, outro, c.dia).estaAtivo());
            });
            testar("Terceiro empréstimo permitido; quarto recusado; devolução libera uma vaga", c -> {
                c.emprestar();
                for (String id : List.of("E2", "E3")) {
                    c.b.processarEmprestimo(c.aluno, c.adicionarExemplar(id, true), c.dia);
                }
                Exemplar quarto = c.adicionarExemplar("E4", true);
                conferir(c.aluno.quantidadeAtivos() == 3);
                esperarRecusa(IllegalStateException.class, () -> c.b.processarEmprestimo(c.aluno, quarto, c.dia));
                conferir(quarto.estaDisponivel());
                c.b.processarDevolucao(c.exemplar, c.dia);
                conferir(c.b.processarEmprestimo(c.aluno, quarto, c.dia).estaAtivo());
            });
            testar("Membro com empréstimo ativo permanece cadastrado", c -> {
                c.emprestar();
                esperarRecusa(IllegalStateException.class, () -> c.b.removerMembro("A01"));
            });
            testar("Exemplar com empréstimo ativo permanece cadastrado", c -> {
                c.emprestar();
                esperarRecusa(IllegalStateException.class, () -> c.b.removerExemplar("E1"));
            });
        }

        private void testarReservas() {
            System.out.println("\nUC05 e UC09 | Reserva e administração de reservas");
            testar("Todos disponíveis impede reserva", c -> {
                c.adicionarExemplar("E2", true);
                esperarRecusa(IllegalStateException.class, () -> c.reservar());
                conferir(c.b.consultarReservas(c.livro).isEmpty());
            });
            testar("Um emprestado e outro disponível impede reserva", c -> {
                c.emprestar();
                c.adicionarExemplar("E2", true);
                esperarRecusa(IllegalStateException.class, () -> c.reservar());
                conferir(c.b.consultarReservas(c.livro).isEmpty());
            });
            testar("Livro sem exemplares impede reserva", c -> {
                c.b.removerExemplar("E1");
                esperarRecusa(IllegalStateException.class, () -> c.reservar());
                conferir(c.b.consultarReservas(c.livro).isEmpty());
            });
            testar("Apenas exemplar danificado e nenhum emprestado impede reserva", c -> {
                c.b.atualizarExemplar("E1", new Exemplar("E1", c.livro, "Danificado", false));
                esperarRecusa(IllegalStateException.class, () -> c.reservar());
                conferir(c.b.consultarReservas(c.livro).isEmpty());
            });
            testar("Único exemplar emprestado permite cadastrar, consultar e remover reserva do livro", c -> {
                c.emprestar();
                Reserva r = c.reservar();
                conferir(r.getLivro() == c.livro && r.getMembro() == c.professora && r.getDataReserva().equals(c.dia));
                conferir(c.b.consultarReservas(c.livro).equals(List.of(r)));
                c.b.removerReserva(r);
                conferir(c.b.consultarReservas(c.livro).isEmpty());
            });
            testar("Todos emprestados permite reserva", c -> {
                c.emprestar();
                c.b.processarEmprestimo(c.aluno, c.adicionarExemplar("E2", true), c.dia);
                conferir(c.reservar().getLivro() == c.livro);
            });
            testar("Um emprestado e outro danificado permite reserva", c -> {
                c.emprestar();
                c.adicionarExemplar("E2", false);
                conferir(c.reservar().getLivro() == c.livro);
            });
            testar("Cadastro inválido impede reserva mesmo com o exemplar emprestado", c -> {
                c.emprestar();
                c.b.atualizarMembro("P01", new Professor("Lia", "P01", false));
                esperarRecusa(IllegalArgumentException.class, () -> c.reservar());
            });
            testar("Livro ausente impede reserva", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.realizarReserva(c.professora, null, c.dia));
            });
        }

        private void testarDevolucoes() {
            System.out.println("\nUC04 e UC10 | Devolução, multa e pagamento");
            testar("Exemplar sem empréstimo ativo recusa devolução", c -> {
                esperarRecusa(IllegalStateException.class, () -> c.b.processarDevolucao(c.exemplar, c.dia));
            });
            testar("Data anterior à retirada mantém o empréstimo ativo", c -> {
                Emprestimo e = c.emprestar();
                esperarRecusa(IllegalStateException.class, () -> c.b.processarDevolucao(c.exemplar, c.dia.minusDays(1)));
                conferir(e.estaAtivo() && c.b.consultarMultas(c.aluno).isEmpty());
            });
            testar("Devolução antes do prazo encerra o empréstimo sem multa", c -> {
                Emprestimo e = c.emprestar();
                LocalDate data = c.dia.plusDays(3);
                c.b.processarDevolucao(c.exemplar, data);
                conferir(!e.estaAtivo() && data.equals(e.getDevolucaoEfetiva()));
                conferir(e.diasDeAtraso() == 0 && c.b.consultarMultas(c.aluno).isEmpty());
                conferir(c.exemplar.estaDisponivel() && c.aluno.quantidadeAtivos() == 0);
            });
            testar("Devolução no vencimento encerra o empréstimo sem multa", c -> {
                Emprestimo e = c.emprestar();
                LocalDate data = c.dia.plusDays(14);
                c.b.processarDevolucao(c.exemplar, data);
                conferir(!e.estaAtivo() && data.equals(e.getDevolucaoEfetiva()));
                conferir(e.diasDeAtraso() == 0 && c.b.consultarMultas(c.aluno).isEmpty());
                conferir(c.exemplar.estaDisponivel() && c.aluno.quantidadeAtivos() == 0);
            });
            testar("Um dia de atraso gera multa de R$ 1,50 e permite registrar pagamento", c -> {
                Emprestimo e = c.emprestar();
                c.b.processarDevolucao(c.exemplar, e.getPrazo().plusDays(1));
                List<Multa> multas = c.b.consultarMultas(c.aluno);
                conferir(e.diasDeAtraso() == 1 && multas.size() == 1);
                Multa multa = multas.getFirst();
                conferir(multa.getValor().compareTo(new BigDecimal("1.50")) == 0 && !multa.isPaga());
                conferir(multa.getEmprestimo() == e && multa.getMembro() == c.aluno);
                conferir(c.b.consultarMultas(c.professora).isEmpty());
                c.b.atualizarPagamento(multa, true);
                conferir(multa.isPaga());
            });
            testar("Três dias de atraso geram multa de R$ 4,50 e permitem registrar pagamento", c -> {
                Emprestimo e = c.emprestar();
                c.b.processarDevolucao(c.exemplar, e.getPrazo().plusDays(3));
                List<Multa> multas = c.b.consultarMultas(c.aluno);
                conferir(e.diasDeAtraso() == 3 && multas.size() == 1);
                Multa multa = multas.getFirst();
                conferir(multa.getValor().compareTo(new BigDecimal("4.50")) == 0 && !multa.isPaga());
                conferir(multa.getEmprestimo() == e && multa.getMembro() == c.aluno);
                conferir(c.b.consultarMultas(c.professora).isEmpty());
                c.b.atualizarPagamento(multa, true);
                conferir(multa.isPaga());
            });
            testar("Segunda devolução não duplica a multa", c -> {
                c.emprestar();
                c.b.processarDevolucao(c.exemplar, c.dia.plusDays(15));
                esperarRecusa(IllegalStateException.class, () -> c.b.processarDevolucao(c.exemplar, c.dia.plusDays(16)));
                conferir(c.b.consultarMultas(c.aluno).size() == 1);
            });
            testar("Pagamento de multa não cadastrada é recusado", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> c.b.atualizarPagamento(null, true));
            });
            testar("Tarifa diária negativa é recusada", c -> {
                esperarRecusa(IllegalArgumentException.class, () -> new Biblioteca(new BigDecimal("-1")));
            });
        }
    }
}
