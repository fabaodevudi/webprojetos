package br.com.prova.webprojetos.servico.membro;

import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

public class MembroMapper {

    public void atualizarEntidade(MembroRespostaDTO dto, MembroEntity local) {
        local.setNome(dto.getNome());
        local.setEmail(dto.getEmail());
        local.setAtivo(PlcSimNao.S);
        
        // Em um sistema real, o DTO poderia trazer a atribuição.
        // Aqui mantemos default para FUNCIONARIO, ou preservamos se já existir e for válido.
        if (local.getAtribuicao() == null) {
            local.setAtribuicao(AtribuicaoMembro.FUNCIONARIO);
        }
    }
}
