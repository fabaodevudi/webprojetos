package br.com.prova.webprojetos.rest;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.facade.IAppFacade;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.controle.PlcControleLocator;

@Path("/app")
public class AppResource {

	@GET
	@Path("/ping")
	@Produces(MediaType.TEXT_PLAIN)
	public String ping() {
		return "OK";
	}

	@GET
	@Path("/portfolio")
	@Produces(MediaType.APPLICATION_JSON)
	public Response portfolio() {
		try {
			IAppFacade facade = (IAppFacade) PlcControleLocator.getInstance().getFacadePadrao();
			PortfolioResumoDTO dto = facade.recuperarPortfolio();
			return Response.ok(toJson(dto), MediaType.APPLICATION_JSON).build();
		} catch (Exception e) {
			return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
					.entity("{\"erro\":\"" + escape(e.getClass().getName()) + "\",\"mensagem\":\"" + escape(e.getMessage())
							+ "\",\"mensagemRaiz\":\"" + escape(mensagemRaiz(e)) + "\",\"causa\":\"" + escape(causa(e)) + "\"}")
					.type(MediaType.APPLICATION_JSON)
					.build();
		}
	}

	private String toJson(PortfolioResumoDTO dto) {
		StringBuilder json = new StringBuilder();
		json.append('{');
		json.append("\"quantidadePorStatus\":").append(mapLongToJson(dto.getQuantidadePorStatus())).append(',');
		json.append("\"totalOrcadoPorStatus\":").append(mapBigDecimalToJson(dto.getTotalOrcadoPorStatus())).append(',');
		json.append("\"mediaDuracaoEncerradosEmDias\":").append(number(dto.getMediaDuracaoEncerradosEmDias())).append(',');
		json.append("\"totalMembrosUnicosAlocados\":").append(dto.getTotalMembrosUnicosAlocados());
		json.append('}');
		return json.toString();
	}

	private String mapLongToJson(Map<String, Long> values) {
		StringBuilder json = new StringBuilder();
		json.append('{');
		Iterator<Map.Entry<String, Long>> it = values.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<String, Long> entry = it.next();
			json.append('"').append(escape(entry.getKey())).append("\":").append(entry.getValue());
			if (it.hasNext()) {
				json.append(',');
			}
		}
		json.append('}');
		return json.toString();
	}

	private String mapBigDecimalToJson(Map<String, BigDecimal> values) {
		StringBuilder json = new StringBuilder();
		json.append('{');
		Iterator<Map.Entry<String, BigDecimal>> it = values.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<String, BigDecimal> entry = it.next();
			json.append('"').append(escape(entry.getKey())).append("\":").append(number(entry.getValue()));
			if (it.hasNext()) {
				json.append(',');
			}
		}
		json.append('}');
		return json.toString();
	}

	private String number(BigDecimal value) {
		return value == null ? "0" : value.toPlainString();
	}

	private String escape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private String causa(Throwable e) {
		if (e instanceof PlcException) {
			Throwable causaRaiz = ((PlcException) e).getCausaRaiz();
			if (causaRaiz != null) {
				return causaRaiz.getClass().getName() + ": " + causaRaiz.getMessage();
			}
		}
		Throwable causa = e.getCause();
		if (causa == null) {
			return "";
		}
		return causa.getClass().getName() + ": " + causa.getMessage();
	}

	private String mensagemRaiz(Throwable e) {
		if (e instanceof PlcException) {
			return ((PlcException) e).getMensagemRaiz();
		}
		return "";
	}
}
