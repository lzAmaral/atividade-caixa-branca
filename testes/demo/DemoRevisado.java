import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Demonstração da versão REVISADA: executa o fluxo básico e três fluxos alternativos e mostra
 * o conteúdo dos arquivos depois de cada saída. Roda no diretório atual, como o original; o
 * script rodar_demo.sh cria uma pasta temporária com um estoque.csv de exemplo.
 */
public class DemoRevisado {

    public static void main(String[] args) throws Exception {
        EstoqueArquivo estoque = new EstoqueArquivo();

        arquivos("Arquivos iniciais");

        passo("consultarQuantidade(\"P01\")", () -> estoque.consultarQuantidade("P01"));
        passo("registrarSaida(\"P01\", 3)        fluxo básico", () -> estoque.registrarSaida("P01", 3));
        passo("getUltimaMovimentacao()", estoque::getUltimaMovimentacao);
        arquivos("Arquivos depois da saída");

        passo("registrarSaida(\"P01\", 10)       saldo insuficiente", () -> estoque.registrarSaida("P01", 10));
        passo("consultarQuantidade(\"XYZ\")      produto inexistente", () -> estoque.consultarQuantidade("XYZ"));
        passo("registrarSaida(\"P01\", -5)       quantidade inválida", () -> estoque.registrarSaida("P01", -5));
        passo("consultarQuantidade(\"P01\")", () -> estoque.consultarQuantidade("P01"));
    }

    private interface Chamada {
        Object executar() throws Exception;
    }

    private static void passo(String descricao, Chamada chamada) {
        String resultado;
        try {
            resultado = "-> " + chamada.executar();
        } catch (Exception e) {
            resultado = "-> " + e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        System.out.printf("%-55s %s%n", descricao, resultado);
    }

    private static void arquivos(String titulo) throws Exception {
        System.out.println();
        System.out.println("--- " + titulo);
        for (String nome : new String[] {"estoque.csv", "movimentacoes.txt"}) {
            Path arquivo = Paths.get(nome);
            String conteudo = Files.exists(arquivo)
                    ? new String(Files.readAllBytes(arquivo), StandardCharsets.UTF_8).replace("\n", "\\n")
                    : "(não existe)";
            System.out.printf("%-18s %s%n", nome + ":", conteudo);
        }
        System.out.println();
    }
}
