import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mesma matriz CT01-CT27, executada contra o código REVISADO.
 *
 * <p>Cada teste recebe uma pasta temporária própria ({@code @TempDir}) e passa os caminhos pelo
 * construtor; nada é gravado no diretório atual. CT06 e CT18, que no original não são executáveis,
 * aqui usam <i>stubs</i>: uma subclasse anônima sobrescreve o método que abre o arquivo e devolve
 * um leitor ou escritor que sempre lança {@link IOException}.
 */
@DisplayName("EstoqueArquivo REVISADO")
@TestMethodOrder(MethodOrderer.MethodName.class)
class EstoqueArquivoRevisadoTest {

    @TempDir
    Path pasta;

    private Path estoque;
    private Path movimentacoes;
    private TestReporter relatorio;

    @BeforeEach
    void preparar(TestReporter relatorio) {
        this.relatorio = relatorio;
        estoque = pasta.resolve("estoque.csv");
        movimentacoes = pasta.resolve("movimentacoes.txt");
    }

    private EstoqueArquivo novo() {
        return new EstoqueArquivo(estoque, movimentacoes);
    }

    // ------------------------------------------------------------------ consultarQuantidade

    @Test
    @DisplayName("CT01 [C3] código na 1ª linha -> 10")
    void ct01() throws Exception {
        estoque("P01;10", "P02;5");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT02 [C4+C3] código na 3ª linha (3 iterações) -> 7")
    void ct02() throws Exception {
        estoque("P01;10", "P02;5", "P03;7");
        Object r = observar(() -> novo().consultarQuantidade("P03"));
        assertEquals(7, r);
    }

    @Test
    @DisplayName("CT03 [C2] arquivo vazio (0 iterações) -> produto inexistente sinalizado")
    void ct03() throws Exception {
        estoque();
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertInstanceOf(ProdutoNaoEncontradoException.class, r);
    }

    @Test
    @DisplayName("CT04 [C4] código ausente -> produto inexistente sinalizado")
    void ct04() throws Exception {
        estoque("P02;5");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertInstanceOf(ProdutoNaoEncontradoException.class, r);
    }

    @Test
    @DisplayName("CT05 [C1] estoque.csv ausente -> erro de leitura sinalizado")
    void ct05() {
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertAll(
                () -> assertInstanceOf(EstoqueException.class, r),
                () -> assertInstanceOf(IOException.class, ((Exception) r).getCause(), "causa preservada"));
    }

    @Test
    @DisplayName("CT06 [C5] readLine lança IOException (stub) -> erro de leitura sinalizado")
    void ct06() throws Exception {
        estoque("P01;10");
        EstoqueArquivo comLeitorQueFalha = new EstoqueArquivo(estoque, movimentacoes) {
            @Override
            protected Reader abrirLeitorEstoque() {
                return new Reader() {
                    @Override
                    public int read(char[] destino, int inicio, int tamanho) throws IOException {
                        throw new IOException("falha simulada de leitura (stub)");
                    }

                    @Override
                    public void close() {
                    }
                };
            }
        };
        Object r = observar(() -> comLeitorQueFalha.consultarQuantidade("P01"));
        assertAll(
                () -> assertInstanceOf(EstoqueException.class, r),
                () -> assertInstanceOf(IOException.class, ((Exception) r).getCause(), "causa preservada"));
    }

    @Test
    @DisplayName("CT07 [C3] saldo zero -> 0")
    void ct07() throws Exception {
        estoque("P01;0");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertEquals(0, r);
    }

    @Test
    @DisplayName("CT08 [C3] espaço após ';' -> 10")
    void ct08() throws Exception {
        estoque("P01; 10");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT09 [C3] quantidade não numérica -> erro de formato com o nº da linha")
    void ct09() throws Exception {
        estoque("P01;abc");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertErroComLinha(r, 1);
    }

    @Test
    @DisplayName("CT10 [C3] quantidade ausente -> erro de formato com o nº da linha")
    void ct10() throws Exception {
        estoque("P01;");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertErroComLinha(r, 1);
    }

    @Test
    @DisplayName("CT11 [C3] arquivo com BOM UTF-8 -> 10")
    void ct11() throws Exception {
        estoque("﻿P01;10");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT12 [validação] código null -> IllegalArgumentException")
    void ct12() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().consultarQuantidade(null));
        assertInstanceOf(IllegalArgumentException.class, r);
    }

    // ------------------------------------------------------------------ registrarSaida

    @Test
    @DisplayName("CT13 [R2] saída válida -> true, linha gravada, getter = P01")
    void ct13() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = novo();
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
        Object r = observar(() -> novo().registrarSaida("P02", 8));
        assertAll(
                () -> assertEquals(false, r),
                () -> assertEquals("", movimentacoes()),
                () -> assertEquals("P01;10\nP02;5\n", conteudoEstoque(), "estoque.csv intacto"));
    }

    @Test
    @DisplayName("CT15 [R2] limite: quantidade = saldo -> true")
    void ct15() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().registrarSaida("P01", 10));
        assertEquals(true, r);
    }

    @Test
    @DisplayName("CT16 [R1] limite: quantidade = saldo + 1 -> false")
    void ct16() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().registrarSaida("P01", 11));
        assertEquals(false, r);
    }

    @Test
    @DisplayName("CT17 [R3] movimentacoes.txt não pode ser aberto -> erro de gravação sinalizado")
    void ct17() throws Exception {
        estoque("P01;10");
        Files.createDirectory(movimentacoes);
        Object r = observar(() -> novo().registrarSaida("P01", 1));
        assertAll(
                () -> assertInstanceOf(EstoqueException.class, r),
                () -> assertEquals("P01;10\n", conteudoEstoque(), "saldo não pode baixar sem a movimentação"),
                () -> assertFalse(sobrouTemporario(), "arquivo temporário deveria ter sido apagado"));
    }

    @Test
    @DisplayName("CT18 [R4] write lança IOException (stub) -> erro de gravação sinalizado")
    void ct18() throws Exception {
        estoque("P01;10");
        EstoqueArquivo comEscritorQueFalha = new EstoqueArquivo(estoque, movimentacoes) {
            @Override
            protected Writer abrirEscritorMovimentacoes() {
                return new Writer() {
                    @Override
                    public void write(char[] origem, int inicio, int tamanho) throws IOException {
                        throw new IOException("falha simulada de gravação (stub)");
                    }

                    @Override
                    public void flush() {
                    }

                    @Override
                    public void close() {
                    }
                };
            }
        };
        Object r = observar(() -> comEscritorQueFalha.registrarSaida("P01", 1));
        assertAll(
                () -> assertInstanceOf(EstoqueException.class, r),
                () -> assertInstanceOf(IOException.class, ((Exception) r).getCause(), "causa preservada"),
                () -> assertEquals("P01;10\n", conteudoEstoque(), "saldo não pode baixar sem a movimentação"),
                () -> assertEquals("", comEscritorQueFalha.getUltimaMovimentacao()),
                () -> assertFalse(sobrouTemporario(), "arquivo temporário deveria ter sido apagado"));
    }

    @Test
    @DisplayName("CT19 [validação] quantidade 0 -> IllegalArgumentException")
    void ct19() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().registrarSaida("P01", 0));
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", movimentacoes()));
    }

    @Test
    @DisplayName("CT20 [validação] produto inexistente e quantidade negativa -> IllegalArgumentException")
    void ct20() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().registrarSaida("XYZ", -5));
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", movimentacoes()));
    }

    @Test
    @DisplayName("CT21 [validação] código null -> IllegalArgumentException; getter continua \"\"")
    void ct21() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = novo();
        Object r = observar(() -> e.registrarSaida(null, 0));
        relatorio.publishEntry("getUltimaMovimentacao", e.getUltimaMovimentacao() == null ? "null" : "\"" + e.getUltimaMovimentacao() + "\"");
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", e.getUltimaMovimentacao()));
    }

    @Test
    @DisplayName("CT22 [R1+C1] estoque.csv ausente -> erro de leitura propagado")
    void ct22() {
        Object r = observar(() -> novo().registrarSaida("P01", 1));
        assertInstanceOf(EstoqueException.class, r);
    }

    @Test
    @DisplayName("CT23 [R2 depois R1] tira 3 de 10, depois tenta 10 -> true, false, saldo 7")
    void ct23() throws Exception {
        estoque("P01;10");
        EstoqueArquivo e = novo();
        Object primeira = observar(() -> e.registrarSaida("P01", 3));
        Object segunda = observar(() -> e.registrarSaida("P01", 10));
        Object saldo = observar(() -> e.consultarQuantidade("P01"));
        assertAll(
                () -> assertEquals(true, primeira),
                () -> assertEquals(false, segunda, "o saldo deveria ter baixado para 7"),
                () -> assertEquals(7, saldo),
                () -> assertEquals(7, novo().consultarQuantidade("P01"), "outra instância lê o saldo do arquivo"));
    }

    @Test
    @DisplayName("CT24 [validação] código com quebra de linha -> IllegalArgumentException")
    void ct24() throws Exception {
        estoque("P01;10");
        Object r = observar(() -> novo().registrarSaida("X\nP01", 0));
        assertAll(
                () -> assertInstanceOf(IllegalArgumentException.class, r),
                () -> assertEquals("", movimentacoes()));
    }

    // ------------------------------------------------------------------ acrescentados na Etapa 3

    @Test
    @DisplayName("CT25 [C4+C3] linha em branco antes do produto -> 10")
    void ct25() throws Exception {
        estoque("", "P01;10");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertEquals(10, r);
    }

    @Test
    @DisplayName("CT26 [C3] código repetido no arquivo -> erro de formato com o nº da linha")
    void ct26() throws Exception {
        estoque("P01;10", "P01;4");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
        assertErroComLinha(r, 2);
    }

    @Test
    @DisplayName("CT27 [C3] quantidade negativa no arquivo -> erro de formato com o nº da linha")
    void ct27() throws Exception {
        estoque("P01;-3");
        Object r = observar(() -> novo().consultarQuantidade("P01"));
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

    private String descrever(Object resultado) {
        if (resultado instanceof Throwable) {
            Throwable t = (Throwable) resultado;
            // A pasta temporária muda a cada execução; trocar por <tmp> deixa a evidência estável.
            String mensagem = String.valueOf(t.getMessage()).replace(pasta.toString(), "<tmp>");
            return "exceção " + t.getClass().getSimpleName() + ": " + mensagem;
        }
        return "retorno " + resultado;
    }

    private static void assertErroComLinha(Object resultado, int linha) {
        assertInstanceOf(EstoqueException.class, resultado, "linha malformada deveria gerar erro");
        String mensagem = String.valueOf(((Exception) resultado).getMessage());
        assertTrue(mensagem.contains("linha " + linha),
                "a mensagem deveria indicar a linha " + linha + ", mas foi: " + mensagem);
    }

    private void estoque(String... linhas) throws IOException {
        StringBuilder conteudo = new StringBuilder();
        for (String linha : linhas) {
            conteudo.append(linha).append('\n');
        }
        Files.write(estoque, conteudo.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String conteudoEstoque() throws IOException {
        return new String(Files.readAllBytes(estoque), StandardCharsets.UTF_8);
    }

    private String movimentacoes() throws IOException {
        return Files.isRegularFile(movimentacoes)
                ? new String(Files.readAllBytes(movimentacoes), StandardCharsets.UTF_8)
                : "";
    }

    private boolean sobrouTemporario() throws IOException {
        try (Stream<Path> itens = Files.list(pasta)) {
            return itens.anyMatch(p -> p.getFileName().toString().endsWith(".tmp"));
        }
    }
}
