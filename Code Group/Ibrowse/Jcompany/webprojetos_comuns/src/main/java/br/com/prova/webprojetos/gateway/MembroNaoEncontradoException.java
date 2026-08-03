package br.com.prova.webprojetos.gateway;

public class MembroNaoEncontradoException extends MembroIntegracaoException {
    private static final long serialVersionUID = 1L;
    public MembroNaoEncontradoException(Long id) {
        super("Membro com ID externo " + id + " não encontrado.");
    }
}
