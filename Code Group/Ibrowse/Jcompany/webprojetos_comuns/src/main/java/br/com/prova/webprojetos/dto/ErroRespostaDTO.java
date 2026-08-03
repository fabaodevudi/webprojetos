package br.com.prova.webprojetos.dto;

import java.io.Serializable;

public class ErroRespostaDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String codigo;
    private String mensagem;
    
    public ErroRespostaDTO(String codigo, String mensagem) {
        this.codigo = codigo;
        this.mensagem = mensagem;
    }
    
    public String getCodigo() { return codigo; }
    public String getMensagem() { return mensagem; }
}
