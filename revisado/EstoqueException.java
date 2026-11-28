/**
 * Falha ao ler ou gravar os arquivos do estoque, ou linha do {@code estoque.csv} fora do formato.
 *
 * <p>Substitui os {@code catch} vazios do código original: o erro chega a quem chamou, com a causa
 * original preservada em {@link #getCause()}, em vez de virar {@code 0} ou {@code false}.
 */
public class EstoqueException extends Exception {

    /**
     * @param mensagem descrição do problema (inclui o número da linha quando é erro de formato)
     */
    public EstoqueException(String mensagem) {
        super(mensagem);
    }

    /**
     * @param mensagem descrição do problema
     * @param causa exceção de baixo nível (por exemplo, {@link java.io.IOException})
     */
    public EstoqueException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
