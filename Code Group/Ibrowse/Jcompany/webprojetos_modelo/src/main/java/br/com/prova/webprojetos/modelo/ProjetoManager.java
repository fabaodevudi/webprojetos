package br.com.prova.webprojetos.modelo;

import java.util.Set;
import javax.inject.Inject;
import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseBO;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;
import com.powerlogic.jcompany.modelo.PlcBaseBO;

/**
 * Business Object para ProjetoEntity.
 * Auto-wiring: ProjetoEntity → ProjetoManager (sem configuração XML).
 * Não contém regras — delega inteiramente para ProjetoAS.
 */
public class ProjetoManager extends PlcBaseBO {

    private ProjetoAS projetoAS;

    @Inject
    public void setProjetoAS(ProjetoAS projetoAS) {
        if (projetoAS == null) {
            throw new IllegalArgumentException("ProjetoAS é obrigatório.");
        }
        this.projetoAS = projetoAS;
    }

    @Override
    protected void antesPersistencia(PlcBaseVO entidadeAtual,
                                      PlcBaseVO entidadeAnterior,
                                      String modoGravacao) throws PlcException {
        ProjetoEntity projeto  = (ProjetoEntity) entidadeAtual;
        boolean       inclusao = (entidadeAnterior == null);

        projetoAS.validarStatusInicial(projeto, inclusao);
        projetoAS.validarDadosBasicos(projeto);

        if (!inclusao) {
            ProjetoEntity anterior = (ProjetoEntity) entidadeAnterior;
            projetoAS.validarTransicaoStatus(anterior.getStatus(), projeto.getStatus());
        }

        Set<Long> idsAtivos = projetoAS.validarMembros(projeto);
        projetoAS.validarGerenteResponsavel(projeto, idsAtivos);
        projetoAS.calcularEAtualizarRisco(projeto);
    }

    @Override
    protected void antesExclusao(PlcBaseVO entidade) throws PlcException {
        ProjetoEntity projeto = (ProjetoEntity) entidade;
        projetoAS.validarExclusao(projeto);
    }
}
