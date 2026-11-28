import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Sondagem da Etapa 1 (análise estática): executa o código ORIGINAL, sem alteração,
 * para confirmar as ocorrências registradas na planilha (coluna DESCRIÇÃO, IDs S1..S21).
 *
 * Não é a suíte de testes da Etapa 3: aqui só se observa o comportamento, sem
 * resultado esperado nem veredito. Deve ser executada em um diretório vazio,
 * pois o original usa os caminhos fixos "estoque.csv" e "movimentacoes.txt".
 */
public class SondagemOriginal {

    private static void csv(String conteudo) throws Exception {
        Files.writeString(Path.of("estoque.csv"), conteudo);
    }

    private static void sonda(String id, String descricao, Callable<Object> acao) {
        String resultado;
        try {
            resultado = String.valueOf(acao.call());
        } catch (Throwable t) {
            resultado = "LANÇA " + t;
        }
        System.out.printf("%-4s %-62s -> %s%n", id, descricao, resultado);
    }

    public static void main(String[] args) throws Exception {
        EstoqueArquivo e = new EstoqueArquivo();
        Files.deleteIfExists(Path.of("estoque.csv"));
        Files.deleteIfExists(Path.of("movimentacoes.txt"));

        sonda("S1", "estoque.csv ausente | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));
        sonda("S2", "estoque.csv ausente | registrarSaida(\"P01\", 0)",
                () -> e.registrarSaida("P01", 0));

        csv("﻿P01;10\nP02;5\n");
        sonda("S3", "CSV com BOM UTF-8 \"P01;10\" | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));

        csv("codigo;quantidade\nP01;10\n");
        sonda("S4", "CSV com cabeçalho | consultarQuantidade(\"codigo\")",
                () -> e.consultarQuantidade("codigo"));

        csv("P01;10\nP01;99\n");
        sonda("S5", "CSV \"P01;10\" e \"P01;99\" | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));

        csv("P01; 10\n");
        sonda("S6", "CSV \"P01; 10\" (espaço) | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));

        csv("P01;abc\n");
        sonda("S7", "CSV \"P01;abc\" | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));

        csv("P01;\n");
        sonda("S8", "CSV \"P01;\" (sem quantidade) | consultarQuantidade(\"P01\")",
                () -> e.consultarQuantidade("P01"));

        csv("P01;10\n");
        sonda("S9", "CSV \"P01;10\" | consultarQuantidade(\"P01 \") (espaço final)",
                () -> e.consultarQuantidade("P01 "));
        sonda("S10", "CSV \"P01;10\" | consultarQuantidade(\"p01\") (minúsculo)",
                () -> e.consultarQuantidade("p01"));
        sonda("S11", "CSV \"P01;10\" | registrarSaida(null, 0) e getUltimaMovimentacao()",
                () -> e.registrarSaida(null, 0) + " | ultimaMovimentacao=" + e.getUltimaMovimentacao());
        sonda("S12", "CSV \"P01;10\" | registrarSaida(\"P01\", 0)",
                () -> e.registrarSaida("P01", 0));
        sonda("S13", "CSV \"P01;10\" | registrarSaida(\"XYZ\", -5) (inexistente, negativo)",
                () -> e.registrarSaida("XYZ", -5));
        sonda("S14", "CSV \"P01;10\" | registrarSaida(\"P01\", 10) (limite)",
                () -> e.registrarSaida("P01", 10));
        sonda("S15", "CSV \"P01;10\" | registrarSaida(\"P01\", 11) (limite + 1)",
                () -> e.registrarSaida("P01", 11));
        sonda("S16", "CSV \"P01;10\" | registrarSaida(\"P01\",3) e depois (\"P01\",10)",
                () -> e.registrarSaida("P01", 3) + " e depois " + e.registrarSaida("P01", 10)
                        + " | consultarQuantidade=" + e.consultarQuantidade("P01"));
        sonda("S17", "CSV \"P01;10\" | registrarSaida(\"X\\nP01\", 0) (quebra de linha)",
                () -> e.registrarSaida("X\nP01", 0));
        sonda("S18", "bytes em movimentacoes.txt após S2, S11..S17 (8 retornos true)",
                () -> Files.size(Path.of("movimentacoes.txt")));

        csv("\nP01;10\n");
        sonda("S19", "CSV com linha em branco | consultarQuantidade(\"\")",
                () -> e.consultarQuantidade(""));

        Files.deleteIfExists(Path.of("movimentacoes.txt"));
        Files.createDirectory(Path.of("movimentacoes.txt"));
        sonda("S20", "movimentacoes.txt é um diretório | registrarSaida(\"P01\", 1)",
                () -> e.registrarSaida("P01", 1));

        sonda("S21", "objeto novo | getUltimaMovimentacao()",
                () -> "'" + new EstoqueArquivo().getUltimaMovimentacao() + "'");
    }
}
