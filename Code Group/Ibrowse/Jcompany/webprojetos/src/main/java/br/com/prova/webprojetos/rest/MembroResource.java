package br.com.prova.webprojetos.rest;

import java.util.Iterator;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.naming.InitialContext;
import javax.servlet.ServletContext;
import javax.sql.DataSource;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import br.com.prova.persistencia.hibernate.membro.MembroDAO;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.MembroRestGateway;
import br.com.prova.webprojetos.gateway.ServicoMembroIndisponivelException;
import br.com.prova.webprojetos.servico.membro.MembroService;

import net.sf.json.JSONObject;

@Path("/membro")
public class MembroResource {

	@Context
	private ServletContext servletContext;

	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Response listar() {
		try {
			List<MembroRespostaDTO> membros = criarService().listarTodosESincronizar();
			sincronizarBancoLocal(membros);
			return Response.ok(listaToJson(membros), MediaType.APPLICATION_JSON).build();
		} catch (ServicoMembroIndisponivelException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (IllegalStateException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (Exception e) {
			return erro(Response.Status.INTERNAL_SERVER_ERROR, e);
		}
	}

	@GET
	@Path("/{idExterno}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response buscarPorIdExterno(@PathParam("idExterno") Long idExterno) {
		try {
			MembroRespostaDTO membro = criarService().buscarESincronizarPorIdExterno(idExterno);
			sincronizarBancoLocal(membro);
			return Response.ok(membroToJson(membro), MediaType.APPLICATION_JSON).build();
		} catch (MembroNaoEncontradoException e) {
			return erro(Response.Status.NOT_FOUND, e);
		} catch (ServicoMembroIndisponivelException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (IllegalStateException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (Exception e) {
			return erro(Response.Status.INTERNAL_SERVER_ERROR, e);
		}
	}

	@POST
	@Produces(MediaType.APPLICATION_JSON)
	public Response criar(String corpo) {
		try {
			MembroRespostaDTO membro = criarService().criarESincronizar(parseCriacao(corpo));
			sincronizarBancoLocal(membro);
			return Response.status(Response.Status.CREATED).entity(membroToJson(membro)).type(MediaType.APPLICATION_JSON).build();
		} catch (MembroIntegracaoException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (IllegalStateException e) {
			return erro(Response.Status.SERVICE_UNAVAILABLE, e);
		} catch (Exception e) {
			return erro(Response.Status.INTERNAL_SERVER_ERROR, e);
		}
	}

	private MembroService criarService() {
		String urlBase = servletContext.getInitParameter("membro.api.urlBase");
		if (urlBase == null || urlBase.trim().length() == 0) {
			throw new IllegalStateException("Parametro membro.api.urlBase nao configurado no web.xml.");
		}

		MembroService service = new MembroService();
		service.setGateway(new MembroRestGateway(urlBase));
		service.setMembroDAO(new MembroDAO());
		return service;
	}

	private void sincronizarBancoLocal(List<MembroRespostaDTO> membros) throws Exception {
		for (Iterator<MembroRespostaDTO> it = membros.iterator(); it.hasNext();) {
			sincronizarBancoLocal(it.next());
		}
	}

	private void sincronizarBancoLocal(MembroRespostaDTO membro) throws Exception {
		if (membro == null || membro.getId() == null) {
			return;
		}

		Connection conn = null;
		try {
			conn = getDataSource().getConnection();
			conn.setAutoCommit(false);

			if (atualizarMembro(conn, membro) == 0) {
				inserirMembro(conn, membro);
			}

			conn.commit();
		} catch (Exception e) {
			if (conn != null) {
				try {
					conn.rollback();
				} catch (SQLException rollbackException) {
					// Mantem a excecao original como causa visivel da falha REST.
				}
			}
			throw e;
		} finally {
			if (conn != null) {
				try {
					conn.close();
				} catch (SQLException e) {
					// Nada a fazer no fechamento.
				}
			}
		}
	}

	private int atualizarMembro(Connection conn, MembroRespostaDTO membro) throws SQLException {
		PreparedStatement ps = null;
		try {
			ps = conn.prepareStatement(
				"update MEMBRO " +
				"set NM_MEMBRO = ?, DS_EMAIL = ?, TP_ATRIBUICAO = COALESCE(?, 'FUNCIONARIO'), ID_ATIVO = ?, DT_ULT_ALTER = current_timestamp, DS_USU_ALTER = ? " +
				"where ID_EXTERNO = ?"
			);
			ps.setString(1, membro.getNome());
			ps.setString(2, membro.getEmail());
				ps.setString(3, normalizarAtribuicao(membro));
			ps.setString(4, "S");
			ps.setString(5, "rest");
			ps.setLong(6, membro.getId().longValue());
			return ps.executeUpdate();
		} finally {
			fechar(ps);
		}
	}

	private void inserirMembro(Connection conn, MembroRespostaDTO membro) throws SQLException {
		PreparedStatement ps = null;
		try {
			ps = conn.prepareStatement(
				"insert into MEMBRO " +
				"(OID_MEMBRO, VS_VERSAO, DT_ULT_ALTER, DS_USU_ALTER, NM_MEMBRO, DS_EMAIL, TP_ATRIBUICAO, ID_ATIVO, ID_EXTERNO) " +
				"values (nextval('SE_MEMBRO'), 0, current_timestamp, ?, ?, ?, COALESCE(?, 'FUNCIONARIO'), ?, ?)"
			);
			ps.setString(1, "rest");
			ps.setString(2, membro.getNome());
			ps.setString(3, membro.getEmail());
				ps.setString(4, normalizarAtribuicao(membro));
			ps.setString(5, "S");
			ps.setLong(6, membro.getId().longValue());
			ps.executeUpdate();
		} finally {
			fechar(ps);
		}
	}

	private DataSource getDataSource() throws Exception {
		return (DataSource) new InitialContext().lookup("java:comp/env/jdbc/webprojetos");
	}

	private String normalizarAtribuicao(MembroRespostaDTO membro) {
		String atribuicao = membro.getAtribuicao();
		if (atribuicao == null || atribuicao.trim().length() == 0) {
			return "FUNCIONARIO";
		}
		return atribuicao.trim().toUpperCase();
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

	private MembroCriacaoDTO parseCriacao(String corpo) {
		JSONObject json = JSONObject.fromObject(corpo == null ? "{}" : corpo);
		MembroCriacaoDTO dto = new MembroCriacaoDTO();
		dto.setNome(json.optString("nome"));
		dto.setEmail(json.optString("email"));
		return dto;
	}

	private String listaToJson(List<MembroRespostaDTO> membros) {
		StringBuilder json = new StringBuilder();
		json.append('[');
		Iterator<MembroRespostaDTO> it = membros.iterator();
		while (it.hasNext()) {
			json.append(membroToJson(it.next()));
			if (it.hasNext()) {
				json.append(',');
			}
		}
		json.append(']');
		return json.toString();
	}

	private String membroToJson(MembroRespostaDTO membro) {
		StringBuilder json = new StringBuilder();
		json.append('{');
		json.append("\"id\":").append(membro.getId() == null ? "null" : membro.getId()).append(',');
		json.append("\"nome\":\"").append(escape(membro.getNome())).append("\",");
		json.append("\"email\":\"").append(escape(membro.getEmail())).append("\",");
		json.append("\"atribuicao\":\"").append(escape(normalizarAtribuicao(membro))).append("\"");
		json.append('}');
		return json.toString();
	}

	private Response erro(Response.Status status, Exception e) {
		String json = "{\"erro\":\"" + escape(e.getClass().getName()) + "\",\"mensagem\":\"" + escape(e.getMessage()) + "\"}";
		return Response.status(status).entity(json).type(MediaType.APPLICATION_JSON).build();
	}

	private String escape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
