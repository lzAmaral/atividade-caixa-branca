import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Controle de estoque em arquivos texto (versão revisada do Cenário 2).
 *
 * <p><b>{@code estoque.csv}</b> (UTF-8, sem cabeçalho): uma linha {@code codigo;quantidade} por
 * produto. Espaços em volta dos campos são ignorados, linhas em branco são puladas e o BOM do
 * início do arquivo (gravado pelo Excel em "CSV UTF-8") é removido. O código diferencia
 * maiúsculas de minúsculas: {@code P01} e {@code p01} são produtos diferentes.
 *
 * <p><b>{@code movimentacoes.txt}</b> (UTF-8): cada saída registrada acrescenta uma linha
 * {@code codigo;quantidade}.
 *
 * <p>Cada saída registrada também <b>regrava {@code estoque.csv} com o novo saldo</b>, para que a
 * próxima consulta já enxergue a baixa. A regravação vai primeiro para um arquivo temporário na
 * mesma pasta, que só substitui o original no fim; se algo falhar antes disso, o
 * {@code estoque.csv} continua como estava.
 *
 * <p>Nenhum erro é silenciado: falhas de leitura, gravação ou formato saem como
 * {@link EstoqueException}, e argumentos inválidos como {@link IllegalArgumentException}.
 */
public class EstoqueArquivo {

    /** Nome padrão do arquivo de saldos, resolvido a partir do diretório atual. */
    public static final String ARQUIVO_ESTOQUE_PADRAO = "estoque.csv";
    /** Nome padrão do arquivo de movimentações, resolvido a partir do diretório atual. */
    public static final String ARQUIVO_MOVIMENTACOES_PADRAO = "movimentacoes.txt";

    private static final String SEPARADOR = ";";
    private static final char BOM = '﻿';

    private final Path arquivoEstoque;
    private final Path arquivoMovimentacoes;

    /** Código do produto da última saída registrada; {@code ""} enquanto não houver nenhuma. */
    private String ultimaMovimentacao = "";

    /**
     * Usa {@code estoque.csv} e {@code movimentacoes.txt} no diretório atual, como o original.
     */
    public EstoqueArquivo() {
        this(Paths.get(ARQUIVO_ESTOQUE_PADRAO), Paths.get(ARQUIVO_MOVIMENTACOES_PADRAO));
    }

    /**
     * @param arquivoEstoque caminho do arquivo de saldos
     * @param arquivoMovimentacoes caminho do arquivo de movimentações
     * @throws NullPointerException se algum caminho for {@code null}
     */
    public EstoqueArquivo(Path arquivoEstoque, Path arquivoMovimentacoes) {
        this.arquivoEstoque = Objects.requireNonNull(arquivoEstoque, "arquivoEstoque");
        this.arquivoMovimentacoes = Objects.requireNonNull(arquivoMovimentacoes, "arquivoMovimentacoes");
    }

    /**
     * Consulta o saldo de um produto.
     *
     * @param codigo código do produto (não nulo, não vazio, sem {@code ;} nem quebra de linha)
     * @return saldo atual, que pode ser {@code 0}
     * @throws IllegalArgumentException se o código for inválido
     * @throws ProdutoNaoEncontradoException se o código não existir no arquivo
     * @throws EstoqueException se o arquivo não puder ser lido ou tiver linha fora do formato
     *     (a mensagem informa o número da linha)
     */
    public synchronized int consultarQuantidade(String codigo) throws EstoqueException {
        String chave = validarCodigo(codigo);
        return buscar(lerEstoque(), chave).quantidade;
    }

    /**
     * Registra a saída de {@code quantidade} unidades e baixa o saldo.
     *
     * @param codigo código do produto (mesmas regras de {@link #consultarQuantidade(String)})
     * @param quantidade unidades retiradas; deve ser maior que zero
     * @return {@code true} se a saída foi registrada; {@code false} se o saldo é insuficiente
     *     (nesse caso nada é gravado)
     * @throws IllegalArgumentException se o código ou a quantidade forem inválidos
     * @throws ProdutoNaoEncontradoException se o código não existir no arquivo
     * @throws EstoqueException se a leitura ou a gravação falhar
     */
    public synchronized boolean registrarSaida(String codigo, int quantidade) throws EstoqueException {
        String chave = validarCodigo(codigo);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser maior que zero: " + quantidade);
        }
        List<ItemEstoque> itens = lerEstoque();
        ItemEstoque item = buscar(itens, chave);
        if (quantidade > item.quantidade) {
            return false;
        }
        item.quantidade -= quantidade;
        gravarSaida(itens, chave, quantidade);
        ultimaMovimentacao = chave;
        return true;
    }

    /**
     * @return código do produto da última saída registrada por esta instância, ou {@code ""} se
     *     nenhuma saída foi registrada
     */
    public synchronized String getUltimaMovimentacao() {
        return ultimaMovimentacao;
    }

    /**
     * Ponto de extensão para teste: abre o leitor do arquivo de saldos. Um teste pode sobrescrever
     * este método para simular falha de leitura (caminho C5 do grafo).
     *
     * @return leitor UTF-8 de {@code estoque.csv}
     * @throws IOException se o arquivo não puder ser aberto
     */
    protected Reader abrirLeitorEstoque() throws IOException {
        return Files.newBufferedReader(arquivoEstoque, StandardCharsets.UTF_8);
    }

    /**
     * Ponto de extensão para teste: abre o arquivo de movimentações para acrescentar linhas. Um
     * teste pode sobrescrever este método para simular falha de gravação (caminho R4 do grafo).
     *
     * @return escritor UTF-8 em modo de acréscimo
     * @throws IOException se o arquivo não puder ser aberto
     */
    protected Writer abrirEscritorMovimentacoes() throws IOException {
        return Files.newBufferedWriter(arquivoMovimentacoes, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static String validarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("codigo não pode ser nulo nem vazio");
        }
        if (codigo.contains(SEPARADOR) || codigo.contains("\n") || codigo.contains("\r")) {
            throw new IllegalArgumentException("codigo não pode conter ';' nem quebra de linha");
        }
        return codigo.trim();
    }

    private static ItemEstoque buscar(List<ItemEstoque> itens, String chave)
            throws ProdutoNaoEncontradoException {
        for (ItemEstoque item : itens) {
            if (item.codigo.equals(chave)) {
                return item;
            }
        }
        throw new ProdutoNaoEncontradoException(chave);
    }

    private List<ItemEstoque> lerEstoque() throws EstoqueException {
        List<ItemEstoque> itens = new ArrayList<>();
        try (BufferedReader leitor = new BufferedReader(abrirLeitorEstoque())) {
            String linha;
            int numero = 0;
            while ((linha = leitor.readLine()) != null) {
                numero++;
                if (numero == 1 && !linha.isEmpty() && linha.charAt(0) == BOM) {
                    linha = linha.substring(1);
                }
                if (linha.isBlank()) {
                    continue;
                }
                ItemEstoque item = interpretarLinha(linha, numero);
                for (ItemEstoque existente : itens) {
                    if (existente.codigo.equals(item.codigo)) {
                        throw erroDeFormato(numero, linha, "código repetido");
                    }
                }
                itens.add(item);
            }
        } catch (IOException e) {
            throw new EstoqueException("Falha ao ler " + arquivoEstoque.getFileName() + ": " + descrever(e), e);
        }
        return itens;
    }

    private ItemEstoque interpretarLinha(String linha, int numero) throws EstoqueException {
        String[] colunas = linha.split(SEPARADOR, -1);
        if (colunas.length != 2) {
            throw erroDeFormato(numero, linha, "esperado codigo;quantidade");
        }
        String codigo = colunas[0].trim();
        if (codigo.isEmpty()) {
            throw erroDeFormato(numero, linha, "código vazio");
        }
        int quantidade;
        try {
            quantidade = Integer.parseInt(colunas[1].trim());
        } catch (NumberFormatException e) {
            EstoqueException erro = erroDeFormato(numero, linha, "quantidade não é um número inteiro");
            erro.initCause(e);
            throw erro;
        }
        if (quantidade < 0) {
            throw erroDeFormato(numero, linha, "quantidade negativa");
        }
        return new ItemEstoque(codigo, quantidade);
    }

    private EstoqueException erroDeFormato(int numero, String linha, String motivo) {
        return new EstoqueException(arquivoEstoque.getFileName() + ", linha " + numero + ": "
                + motivo + " (conteúdo: \"" + linha + "\")");
    }

    /**
     * Ordem: (1) novo saldo num temporário; (2) linha em movimentacoes.txt, fechada antes de
     * seguir; (3) temporário substitui estoque.csv. Falha em (1) ou (2) não altera o saldo.
     */
    private void gravarSaida(List<ItemEstoque> itens, String chave, int quantidade)
            throws EstoqueException {
        Path temporario = null;
        try {
            Path pasta = arquivoEstoque.toAbsolutePath().getParent();
            temporario = Files.createTempFile(pasta, "estoque", ".tmp");
            try (Writer saldo = Files.newBufferedWriter(temporario, StandardCharsets.UTF_8)) {
                for (ItemEstoque item : itens) {
                    saldo.write(item.codigo + SEPARADOR + item.quantidade + "\n");
                }
            }
            try (Writer movimentacoes = abrirEscritorMovimentacoes()) {
                movimentacoes.write(chave + SEPARADOR + quantidade + "\n");
            }
            Files.move(temporario, arquivoEstoque,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            apagarTemporario(temporario, e);
            throw new EstoqueException("Falha ao gravar a saída de " + chave + ": " + descrever(e), e);
        }
    }

    private static String descrever(IOException e) {
        return e.getClass().getSimpleName() + " (" + e.getMessage() + ")";
    }

    private static void apagarTemporario(Path temporario, IOException falhaPrincipal) {
        if (temporario == null) {
            return;
        }
        try {
            Files.deleteIfExists(temporario);
        } catch (IOException e) {
            falhaPrincipal.addSuppressed(e);
        }
    }

    /** Uma linha válida de estoque.csv. */
    private static final class ItemEstoque {
        private final String codigo;
        private int quantidade;

        private ItemEstoque(String codigo, int quantidade) {
            this.codigo = codigo;
            this.quantidade = quantidade;
        }
    }
}
