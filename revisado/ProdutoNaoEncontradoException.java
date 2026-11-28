/**
 * O código informado não existe no {@code estoque.csv}.
 *
 * <p>No original, produto inexistente devolvia {@code 0}, o mesmo valor de um produto com saldo
 * zero e de um arquivo ausente (planilha, item 11).
 */
public class ProdutoNaoEncontradoException extends EstoqueException {

    private final String codigo;

    /**
     * @param codigo código procurado
     */
    public ProdutoNaoEncontradoException(String codigo) {
        super("Produto não encontrado no estoque: " + codigo);
        this.codigo = codigo;
    }

    /**
     * @return código que não foi encontrado
     */
    public String getCodigo() {
        return codigo;
    }
}
