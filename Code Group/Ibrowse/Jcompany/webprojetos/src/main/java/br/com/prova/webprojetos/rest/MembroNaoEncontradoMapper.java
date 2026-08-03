package br.com.prova.webprojetos.rest;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import br.com.prova.webprojetos.dto.ErroRespostaDTO;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;

@Provider
public class MembroNaoEncontradoMapper implements ExceptionMapper<MembroNaoEncontradoException> {
    public Response toResponse(MembroNaoEncontradoException excecao) {
        return Response.status(404)
            .entity(new ErroRespostaDTO("MEMBRO_NAO_ENCONTRADO", excecao.getMessage()))
            .type(MediaType.APPLICATION_JSON)
            .build();
    }
}
