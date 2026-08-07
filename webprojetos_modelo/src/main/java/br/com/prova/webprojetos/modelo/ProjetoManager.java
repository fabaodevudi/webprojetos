package br.com.prova.webprojetos.modelo;

import java.util.Set;
import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseBO;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.servico.projeto.ProjetoAS;
import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;

/**
 * Business Object para ProjetoEntity.
 * Não contém regras — delega inteiramente para ProjetoAS.
 */
public class ProjetoManager extends PlcBaseBO {

    private ProjetoAS projetoAS;

    private ProjetoAS getProjetoAS() {
        if (projetoAS == null) {
            try {
                ProjetoDAO dao = (ProjetoDAO) getDAO(ProjetoDAO.class);
                projetoAS = new ProjetoAS(dao);
            } catch (PlcException e) {
                throw new RuntimeException("Erro ao obter ProjetoDAO", e);
            }
        }
        return projetoAS;
    }

    public void setProjetoAS(ProjetoAS projetoAS) {
        this.projetoAS = projetoAS;
    }

    @Override
    protected void antesPersistencia(PlcBaseVO entidadeAtual,
                                      PlcBaseVO entidadeAnterior,
                                      String modoGravacao) throws PlcException {
        ProjetoEntity projeto  = (ProjetoEntity) entidadeAtual;
        boolean       inclusao = (entidadeAnterior == null);

        getProjetoAS().validarStatusInicial(projeto, inclusao);
        getProjetoAS().validarDadosBasicos(projeto);

        if (!inclusao) {
            ProjetoEntity anterior = (ProjetoEntity) entidadeAnterior;
            getProjetoAS().validarTransicaoStatus(anterior.getStatus(), projeto.getStatus());
        }

        Set<Long> idsAtivos = getProjetoAS().validarMembros(projeto);
        getProjetoAS().validarGerenteResponsavel(projeto, idsAtivos);
        getProjetoAS().calcularEAtualizarRisco(projeto);
    }

    @Override
    protected void excluiAntes(PlcBaseVO entidade) throws PlcException {
        ProjetoEntity projeto = (ProjetoEntity) entidade;
        getProjetoAS().validarExclusao(projeto);
    }

    @Override
    protected void recuperaApos(Class classe, Object id, PlcBaseVO entidade) throws PlcException {
        super.recuperaApos(classe, id, entidade);
        if (entidade instanceof ProjetoEntity) {
            ProjetoEntity projeto = (ProjetoEntity) entidade;
            
            // Hidratação manual garantida dentro do escopo transacional
            if (projeto.getGerenteResponsavel() != null) {
                projeto.setGerenteResponsavelNome(projeto.getGerenteResponsavel().getNome());
            }
			if (projeto.getMembros() != null) {
                for (ProjetoMembro membroDetalhe : projeto.getMembros()) {
                    if (membroDetalhe.getMembro() != null) {
                        membroDetalhe.setMembroNome(membroDetalhe.getMembro().getNome());
                    }
                }
            }
        }
    }
}
