package br.com.prova.webprojetos.gateway;

public class ServicoMembroIndisponivelException extends MembroIntegracaoException {
    private static final long serialVersionUID = 1L;
    public ServicoMembroIndisponivelException(String detalhe, Throwable causa) {
        super("Serviço de membros indisponível: " + detalhe, causa);
    }
}
