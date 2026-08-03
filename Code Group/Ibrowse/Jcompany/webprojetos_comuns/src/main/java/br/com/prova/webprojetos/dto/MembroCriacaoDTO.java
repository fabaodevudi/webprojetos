package br.com.prova.webprojetos.dto;

import java.io.Serializable;

public class MembroCriacaoDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String nome;
    private String email;

    public MembroCriacaoDTO() {}

    public MembroCriacaoDTO(String nome, String email) {
        this.nome = nome;
        this.email = email;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
