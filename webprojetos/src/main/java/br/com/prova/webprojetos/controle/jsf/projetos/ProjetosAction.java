package br.com.prova.webprojetos.controle.jsf.projetos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import javax.naming.InitialContext;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.config.comuns.PlcConstantes;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.controle.jsf.AppAction;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;

public class ProjetosAction extends AppAction {
	private static final long serialVersionUID = 1L;

	@Override
	protected boolean gravaValidarAntes() throws PlcException {
		HttpServletRequest request = contextHelperPlc.getRequest();
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		
		if (projeto != null && request != null) {
			String idGerente = request.getParameter("corpo:formulario:gerenteResponsavelId");
			String nomeGerente = request.getParameter("corpo:formulario:gerenteResponsavelNomeHidden");
			
			if (idGerente != null && !idGerente.trim().isEmpty()) {
				projeto.setGerenteResponsavelId(Long.valueOf(idGerente));
			}
			if (nomeGerente != null && !nomeGerente.trim().isEmpty()) {
				projeto.setGerenteResponsavelNome(nomeGerente);
			}
		}
		
		preparaProjetoParaGravacao();
		validaMembroObrigatorio(projeto);
		return super.gravaValidarAntes();
	}

	@Override
	public String grava() throws PlcException {
		preparaProjetoParaGravacao();
		return super.grava();
	}

	@Override
	protected boolean gravaSimplesAntes() throws PlcException {
		preparaProjetoParaGravacao();
		return super.gravaSimplesAntes();
	}

	@Override
	protected String editaApos() throws PlcException {
		String ret = super.editaApos();
		preencheTransientesMembros();
		return ret;
	}

	@Override
	protected String gravaApos() {
		String ret = super.gravaApos();
		preencheTransientesMembros();
		return ret;
	}

	private void preencheTransientesMembros() {
		if (this.entidadePlc instanceof ProjetoEntity) {
			ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
			
			// Mantem os vinculados visiveis depois que o jCompany remonta a tela.
			if (projeto.getGerenteResponsavel() != null) {
				projeto.setGerenteResponsavelNome(projeto.getGerenteResponsavel().getNome());
			}
			if (projeto.getMembros() != null) {
				for (ProjetoMembro membroDetalhe : projeto.getMembros()) {
					String nomeMembro = nomeMembroDetalhe(membroDetalhe);
					if (nomeMembro != null && nomeMembro.trim().length() > 0) {
						membroDetalhe.setMembroNome(nomeMembro);
					}
				}
			}
		}
	}

	private String nomeMembroDetalhe(ProjetoMembro membroDetalhe) {
		if (membroDetalhe == null) {
			return null;
		}
		String nomeAtual = null;
		try {
			nomeAtual = membroDetalhe.getMembroNome();
		} catch (Exception e) {
			// A leitura do getter tambem pode encostar em proxy lazy.
		}
		if (nomeAtual != null && nomeAtual.trim().length() > 0) {
			return nomeAtual;
		}
		if (membroDetalhe.getMembro() != null) {
			try {
				String nome = membroDetalhe.getMembro().getNome();
				if (nome != null && nome.trim().length() > 0) {
					return nome;
				}
			} catch (Exception e) {
				// Proxy lazy pode estar fora da sessao depois da gravacao.
			}
		}
		return buscaNomeMembroLocal(membroDetalhe.getMembroId());
	}

	private String buscaNomeMembroLocal(Long membroId) {
		if (membroId == null) {
			return null;
		}
		Connection conn = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			conn = getDataSource().getConnection();
			ps = conn.prepareStatement("select NM_MEMBRO from MEMBRO where OID_MEMBRO = ?");
			ps.setLong(1, membroId.longValue());
			rs = ps.executeQuery();
			if (rs.next()) {
				return rs.getString("NM_MEMBRO");
			}
		} catch (Exception e) {
			return null;
		} finally {
			fechar(rs);
			fechar(ps);
			fechar(conn);
		}
		return null;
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

	private void preparaProjetoParaGravacao() throws PlcException {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;

		if (projeto.getStatus() == null) {
			projeto.setStatus(StatusProjeto.EM_ANALISE);
		}
		
	}

	private void validaMembroObrigatorio(ProjetoEntity projeto) throws PlcException {
		if (projeto == null || projeto.getMembros() == null || projeto.getMembros().isEmpty()) {
			throw new AppException("webprojetos.projeto.membro.limite.projeto",
				new Object[] { Integer.valueOf(0) });
		}

		int membrosAtivos = 0;
		for (ProjetoMembro membro : projeto.getMembros()) {
			if (membro != null && !"S".equals(membro.getIndExcPlc())) {
				membrosAtivos++;
			}
		}

		if (membrosAtivos == 0) {
			throw new AppException("webprojetos.projeto.membro.limite.projeto",
				new Object[] { Integer.valueOf(0) });
		}
	}

	public String adicionaMembro() {
		ProjetoEntity projeto = (ProjetoEntity) this.entidadePlc;
		
		if (projeto != null) {
			if (projeto.getMembros() == null) {
				projeto.setMembros(new ArrayList<ProjetoMembro>());
			}
			ProjetoMembroEntity novoMembro = new ProjetoMembroEntity();
			novoMembro.setProjeto(projeto);
			projeto.getMembros().add(novoMembro);
		}

		return PlcConstantes.PlcJsfConstantes.NAVEGACAO.IND_MESMA_PAGINA;
	}
}
