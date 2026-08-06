package br.com.prova.webprojetos.controle.jsf.membros;

import java.util.List;

import com.powerlogic.jcompany.comuns.PlcArgVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.PlcConstantes;

import br.com.prova.webprojetos.controle.jsf.AppSelAction;
public class MembrosSelAction extends AppSelAction {
	private static final long serialVersionUID = 1L;

	private String atribuicao;

	public MembrosSelAction() {
		String atribuicaoParam = contextHelperPlc.getRequestParameter("atribuicao");
		if (atribuicaoParam != null && atribuicaoParam.trim().length() > 0) {
			this.atribuicao = atribuicaoParam.trim().toUpperCase();
		}
	}

	@Override
	protected void trataBotoesConformeLogicaApos() throws PlcException {
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EXIBE_BT_INCLUIR, "N");
		contextHelperPlc.setRequestAttribute(PlcConstantes.ACAO.EVT_INCLUIR, "N");
		super.trataBotoesConformeLogicaApos();
	}

	@Override
	protected boolean pesquisaAntes(List<com.powerlogic.jcompany.comuns.PlcArgVO> listaArgumentos) throws PlcException {
		br.com.prova.webprojetos.gateway.MembroRestGateway gateway = new br.com.prova.webprojetos.gateway.MembroRestGateway();
		try {
			List<br.com.prova.webprojetos.dto.MembroRespostaDTO> todos = gateway.listarTodos();
			List<com.powerlogic.jcompany.comuns.PlcBaseVO> filtrados = new java.util.ArrayList<com.powerlogic.jcompany.comuns.PlcBaseVO>();
			
			for (br.com.prova.webprojetos.dto.MembroRespostaDTO dto : todos) {
				String atrDto = dto.getAtribuicao();
				if (aceitaAtribuicao(atrDto)) {
					br.com.prova.webprojetos.entidade.membro.MembroEntity entidade = new br.com.prova.webprojetos.entidade.membro.MembroEntity();
					entidade.setId(dto.getId());
					entidade.setNome(dto.getNome());
					entidade.setEmail(dto.getEmail());
					
					if ("GERENTE".equals(atrDto)) {
						entidade.setAtribuicao(br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro.GERENTE);
					} else if ("FUNCIONARIO".equals(atrDto)) {
						entidade.setAtribuicao(br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro.FUNCIONARIO);
					}
					
					filtrados.add(entidade);
				}
			}
			
			// Injeta os itens da API na tela
			this.logicaItensPlc.setItensPlc(filtrados);
			
		} catch (Exception e) {
			throw new PlcException(e);
		}
		
		// Retorna false para abortar a chamada original ao DAO
		return false;
	}

	boolean aceitaAtribuicao(String atribuicaoDto) {
		if (atribuicao == null) {
			return true;
		}
		if (atribuicaoDto == null || atribuicaoDto.trim().length() == 0) {
			return false;
		}
		return atribuicao.equals(atribuicaoDto.trim().toUpperCase());
	}

	public String getAtribuicao() {
		return atribuicao;
	}

	public void setAtribuicao(String atribuicao) {
		this.atribuicao = atribuicao == null ? null : atribuicao.trim().toUpperCase();
	}
}
