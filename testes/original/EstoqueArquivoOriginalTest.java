import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;

/**
 * Matriz CT01-CT27 executada contra o código ORIGINAL, sem nenhuma alteração nele.
 *
 * <p>O resultado esperado é o comportamento correto (README, seção 7.1). Os testes que falham
 * aqui são a demonstração dos defeitos do original (regra 3.7 do enunciado).
 *
 * <p>O original usa caminhos fixos ("estoque.csv", "movimentacoes.txt") relativos ao diretório
 * atual, e o Java não permite trocar o diretório atual dentro da JVM. Por isso o script
 * {@code testes/rodar_testes.sh} inicia a JVM dentro de uma pasta temporária, e cada teste apaga
 * os dois arquivos antes de começar. Sem o script, os testes se recusam a rodar.
 */
@DisplayName("EstoqueArquivo ORIGINAL")
@TestMethodOrder(MethodOrderer.MethodName.class)
class EstoqueArquivoOriginalTest {

    private static final Path ESTOQUE = Paths.get("estoque.csv");
    private static final Path MOVIMENTACOES = Paths.get("movimentacoes.txt");

    private TestReporter relatorio;

    @BeforeAll
    static void exigirPastaIsolada() {
        assertEquals("true", System.getProperty("teste.isolado"),
                "Rode pelo script testes/rodar_testes.sh: o original grava no diretório atual.");
    }

    @BeforeEach
    void limpar(TestReporter relatorio) throws IOException {
        this.relatorio = relatorio;
        apagar(ESTOQUE);
        apagar(MOVIMENTACOES);
    }

    // ------------------------------------------------------------------ consultarQuantidade

    @Test
    @DisplayName("CT01 [C3] código na 1ª linha -> 10")
    void ct01() throws Exception {
        estoque("P01;10", "P02;5");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT02 [C4+C3] código na 3ª linha (3 iterações) -> 7")
    void ct02() throws Exception {
        estoque("P01;10", "P02;5", "P03;7");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P03"));
        assertEquals(7, r);
    }

    @Test
    @DisplayName("CT03 [C2] arquivo vazio (0 iterações) -> produto inexistente sinalizado")
    void ct03() throws Exception {
        estoque();
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertInstanceOf(Exception.class, r, "produto inexistente deveria ser sinalizado, não virar 0");
    }

    @Test
    @DisplayName("CT04 [C4] código ausente -> produto inexistente sinalizado")
    void ct04() throws Exception {
        estoque("P02;5");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertInstanceOf(Exception.class, r, "produto inexistente deveria ser sinalizado, não virar 0");
    }

    @Test
    @DisplayName("CT05 [C1] estoque.csv ausente -> erro de leitura sinalizado")
    void ct05() {
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertInstanceOf(Exception.class, r, "arquivo ausente deveria ser sinalizado, não virar 0");
    }

    @Test
    @Disabled("Não executável no original: o FileReader é criado dentro do método (L13), "
            + "sem ponto para injetar um leitor que falhe no readLine. Ver README 6.3.")
    @DisplayName("CT06 [C5] readLine lança IOException -> erro de leitura sinalizado")
    void ct06() {
    }

    @Test
    @DisplayName("CT07 [C3] saldo zero -> 0")
    void ct07() throws Exception {
        estoque("P01;0");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertEquals(0, r);
    }

    @Test
    @DisplayName("CT08 [C3] espaço após ';' -> 10")
    void ct08() throws Exception {
        estoque("P01; 10");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT09 [C3] quantidade não numérica -> erro de formato com o nº da linha")
    void ct09() throws Exception {
        estoque("P01;abc");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertErroComLinha(r, 1);
    }

    @Test
    @DisplayName("CT10 [C3] quantidade ausente -> erro de formato com o nº da linha")
    void ct10() throws Exception {
        estoque("P01;");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertErroComLinha(r, 1);
    }

    @Test
    @DisplayName("CT11 [C3] arquivo com BOM UTF-8 -> 10")
    void ct11() throws Exception {
        estoque("﻿P01;10");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT12 [validação] código null -> IllegalArgumentException")
    void ct12() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade(null));
        assertInstanceOf(IllegalArgumentException.class, r);
    }

    // ------------------------------------------------------------------ registrarSaida

    @Test
    @DisplayName("CT13 [R2] saída válida -> true, linha gravada, getter = P01")
    void ct13() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = new EstoqueArquivo();
        Object r = observar(() -> e.registrarSaida("P01", 3));
        String gravado = movimentacoes();
        relatorio.publishEntry("movimentacoes.txt", "\"" + gravado + "\" (" + gravado.length() + " caracteres)");
        assertAll(
                () -> assertEquals(true, r),
                () -> assertEquals("P01;3\n", gravado, "a saída deveria estar gravada em disco"),
                () -> assertEquals("P01", e.getUltimaMovimentacao()));
    }

    @Test
    @DisplayName("CT14 [R1] saldo insuficiente -> false e nada gravado")
    void ct14() throws Exception {
        estoque("P01;10", "P02;5");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P02", 8));
        assertAll(
                () -> assertEquals(false, r),
                () -> assertEquals("", movimentacoes()));
    }

    @Test
    @DisplayName("CT15 [R2] limite: quantidade = saldo -> true")
    void ct15() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P01", 10));
        assertEquals(true, r);
    }

    @Test
    @DisplayName("CT16 [R1] limite: quantidade = saldo + 1 -> false")
    void ct16() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P01", 11));
        assertEquals(false, r);
    }

    @Test
    @DisplayName("CT17 [R3] movimentacoes.txt não pode ser aberto -> erro de gravação sinalizado")
    void ct17() throws Exception {
        estoque("P01;10");
        Files.createDirectory(MOVIMENTACOES);
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P01", 1));
        assertInstanceOf(Exception.class, r, "falha de gravação deveria ser sinalizada, não virar false");
    }

    @Test
    @Disabled("Não executável no original: o FileWriter é criado dentro do método (L32), "
            + "sem ponto para injetar um escritor que falhe no write. Ver README 6.3.")
    @DisplayName("CT18 [R4] write lança IOException -> erro de gravação sinalizado")
    void ct18() {
    }

    @Test
    @DisplayName("CT19 [validação] quantidade 0 -> IllegalArgumentException")
    void ct19() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P01", 0));
        assertInstanceOf(IllegalArgumentException.class, r);
    }

    @Test
    @DisplayName("CT20 [validação] produto inexistente e quantidade negativa -> IllegalArgumentException")
    void ct20() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("XYZ", -5));
        assertInstanceOf(IllegalArgumentException.class, r);
    }

    @Test
    @DisplayName("CT21 [validação] código null -> IllegalArgumentException; getter continua \"\"")
    void ct21() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = new EstoqueArquivo();
        Object r = observar(() -> e.registrarSaida(null, 0));
        relatorio.publishEntry("getUltimaMovimentacao", e.getUltimaMovimentacao() == null ? "null" : "\"" + e.getUltimaMovimentacao() + "\"");
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", e.getUltimaMovimentacao()));
    }

    @Test
    @DisplayName("CT22 [R1+C1] estoque.csv ausente -> erro de leitura propagado")
    void ct22() {
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("P01", 1));
        assertInstanceOf(Exception.class, r, "arquivo ausente não deveria parecer 'estoque insuficiente'");
    }

    @Test
    @DisplayName("CT23 [R2 depois R1] tira 3 de 10, depois tenta 10 -> true, false, saldo 7")
    void ct23() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = new EstoqueArquivo();
        Object primeira = observar(() -> e.registrarSaida("P01", 3));
        Object segunda = observar(() -> e.registrarSaida("P01", 10));
        Object saldo = observar(() -> e.consultarQuantidade("P01"));
        assertAll(
                () -> assertEquals(true, primeira),
                () -> assertEquals(false, segunda, "o saldo deveria ter baixado para 7"),
                () -> assertEquals(7, saldo));
    }

    @Test
    @DisplayName("CT24 [validação] código com quebra de linha -> IllegalArgumentException")
    void ct24() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> new EstoqueArquivo().registrarSaida("X\nP01", 0));
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", movimentacoes()));
    }

    // ------------------------------------------------------------------ acrescentados na Etapa 3

    @Test
    @DisplayName("CT25 [C4+C3] linha em branco antes do produto -> 10")
    void ct25() throws Exception {
        estoque("", "P01;10");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT26 [C3] código repetido no arquivo -> erro de formato com o nº da linha")
    void ct26() throws Exception {
        estoque("P01;10", "P01;4");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertErroComLinha(r, 2);
    }

    @Test
    @DisplayName("CT27 [C3] quantidade negativa no arquivo -> erro de formato com o nº da linha")
    void ct27() throws Exception {
        estoque("P01;-3");
        Object r = observar(() -> new EstoqueArquivo().consultarQuantidade("P01"));
        assertErroComLinha(r, 1);
    }

    // ------------------------------------------------------------------ apoio

    /** Executa a chamada e devolve o retorno ou a exceção, registrando o observado na saída. */
    private Object observar(Callable<?> chamada) {
        Object resultado;
        try {
            resultado = chamada.call();
        } catch (Exception e) {
            resultado = e;
        }
        relatorio.publishEntry("observado", descrever(resultado));
        return resultado;
    }

    private static String descrever(Object resultado) {
        if (resultado instanceof Throwable) {
            Throwable t = (Throwable) resultado;
            return "exceção " + t.getClass().getSimpleName() + ": " + t.getMessage();
        }
        return "retorno " + resultado;
    }

    private static void assertErroComLinha(Object resultado, int linha) {
        assertInstanceOf(Exception.class, resultado, "linha malformada deveria gerar erro");
        String mensagem = String.valueOf(((Exception) resultado).getMessage());
        assertTrue(mensagem.contains("linha " + linha),
                "a mensagem deveria indicar a linha " + linha + ", mas foi: " + mensagem);
    }

    private static void estoque(String... linhas) throws IOException {
        StringBuilder conteudo = new StringBuilder();
        for (String linha : linhas) {
            conteudo.append(linha).append('\n');
        }
        Files.write(ESTOQUE, conteudo.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String movimentacoes() throws IOException {
        return Files.isRegularFile(MOVIMENTACOES)
                ? new String(Files.readAllBytes(MOVIMENTACOES), StandardCharsets.UTF_8)
                : "";
    }

    private static void apagar(Path caminho) throws IOException {
        if (!Files.exists(caminho)) {
            return;
        }
        try (Stream<Path> itens = Files.walk(caminho)) {
            for (Path p : (Iterable<Path>) itens.sorted(Comparator.reverseOrder())::iterator) {
                Files.delete(p);
            }
        }
    }
}
