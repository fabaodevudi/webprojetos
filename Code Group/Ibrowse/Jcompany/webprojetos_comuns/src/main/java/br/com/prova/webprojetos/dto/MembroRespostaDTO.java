package br.com.prova.webprojetos.dto;

import java.io.Serializable;

public class MembroRespostaDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private String nome;
    private String email;
    private String atribuicao;

    public MembroRespostaDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAtribuicao() { return atribuicao; }
    public void setAtribuicao(String atribuicao) { this.atribuicao = atribuicao; }
}
