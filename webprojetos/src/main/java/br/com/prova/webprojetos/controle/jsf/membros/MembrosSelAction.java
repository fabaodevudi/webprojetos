package br.com.prova.webprojetos.controle.jsf.membros;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.naming.InitialContext;
import javax.sql.DataSource;

import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcArgVO;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.PlcConstantes;
import com.powerlogic.jcompany.controle.PlcControleLocator;

import br.com.prova.webprojetos.controle.jsf.AppSelAction;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;
import br.com.prova.webprojetos.facade.IAppFacade;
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
		atualizarAtribuicaoDaRequisicao();
		if (atribuicao == null || aceitaAtribuicao(atribuicao)) {
			IAppFacade facade = (IAppFacade) PlcControleLocator.getInstance().getFacadePadrao();
			facade.listarMembrosSincronizados();
			this.logicaItensPlc.setItensPlc(pesquisarMembrosLocais());
		}
		return false;
	}

	private List<PlcBaseVO> pesquisarMembrosLocais() throws PlcException {
		List<PlcBaseVO> membros = new ArrayList<PlcBaseVO>();
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = getDataSource().getConnection();
			if (atribuicao == null) {
				ps = conn.prepareStatement(
					"select OID_MEMBRO, NM_MEMBRO, DS_EMAIL, TP_ATRIBUICAO from MEMBRO where ID_ATIVO = 'S' order by NM_MEMBRO asc"
				);
			} else {
				ps = conn.prepareStatement(
					"select OID_MEMBRO, NM_MEMBRO, DS_EMAIL, TP_ATRIBUICAO from MEMBRO where ID_ATIVO = 'S' and TP_ATRIBUICAO = ? order by NM_MEMBRO asc"
				);
				ps.setString(1, atribuicao);
			}
			rs = ps.executeQuery();
			while (rs.next()) {
				MembroEntity membro = new MembroEntity();
				membro.setId(Long.valueOf(rs.getLong("OID_MEMBRO")));
				membro.setNome(rs.getString("NM_MEMBRO"));
				membro.setEmail(rs.getString("DS_EMAIL"));
				membro.setAtribuicao(AtribuicaoMembro.valueOf(rs.getString("TP_ATRIBUICAO")));
				membros.add(membro);
			}
			return membros;
		} catch (Exception e) {
			throw new PlcException("Falha ao pesquisar membros locais para selecao.", e);
		} finally {
			fechar(rs);
			fechar(ps);
			fechar(conn);
		}
	}

	private DataSource getDataSource() throws Exception {
		return (DataSource) new InitialContext().lookup("java:comp/env/jdbc/webprojetos");
	}

	private void fechar(ResultSet rs) {
		if (rs != null) {
			try {
				rs.close();
			} catch (SQLException e) {
				// Nada a fazer no fechamento.
			}
		}
	}

	private void fechar(PreparedStatement ps) {
		if (ps != null) {
			try {
				ps.close();
			} catch (SQLException e) {
				// Nada a fazer no fechamento.
			}
		}
	}

	private void fechar(Connection conn) {
		if (conn != null) {
			try {
				conn.close();
			} catch (SQLException e) {
				// Nada a fazer no fechamento.
			}
		}
	}

	private void atualizarAtribuicaoDaRequisicao() {
		String atribuicaoParam = contextHelperPlc.getRequestParameter("atribuicao");
		if (atribuicaoParam != null && atribuicaoParam.trim().length() > 0) {
			this.atribuicao = atribuicaoParam.trim().toUpperCase();
		}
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
