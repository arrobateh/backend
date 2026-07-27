package br.com.loghub.api.exception;

public class ProductHasSaleException extends RuntimeException {
    public ProductHasSaleException(Long id) {
        super("Não é possivel excluir o produto " + id + " porque ele possui vendas associadas!");
    }
}
