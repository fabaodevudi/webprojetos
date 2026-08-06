package br.com.prova.webprojetos.gateway;

public class MembroIntegracaoException extends Exception {
    private static final long serialVersionUID = 1L;
    public MembroIntegracaoException(String mensagem)                   { super(mensagem); }
    public MembroIntegracaoException(String mensagem, Throwable causa)  { super(mensagem, causa); }
}
