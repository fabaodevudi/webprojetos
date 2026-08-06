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
        
        local.setAtribuicao(resolverAtribuicao(dto.getAtribuicao()));
    }

    AtribuicaoMembro resolverAtribuicao(String atribuicao) {
        if (atribuicao == null || atribuicao.trim().length() == 0) {
            return AtribuicaoMembro.FUNCIONARIO;
        }
        return AtribuicaoMembro.valueOf(atribuicao.trim().toUpperCase());
    }
}
