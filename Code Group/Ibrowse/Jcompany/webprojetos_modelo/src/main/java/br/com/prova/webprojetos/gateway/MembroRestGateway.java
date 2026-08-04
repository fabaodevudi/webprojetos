package br.com.prova.webprojetos.gateway;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.IOUtils;

import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

/**
 * Gateway HTTP para API externa de membros.
 * Usa HttpURLConnection nativo (Java 5/6 compatível).
 * Timeouts configurados. Conexão sempre fechada no finally.
 * Serialização JSON: usa json-lib 2.2.3.
 */
public class MembroRestGateway implements MembroGateway {

    private static final int TIMEOUT_CONEXAO_MS = 5000;
    private static final int TIMEOUT_LEITURA_MS = 10000;
    private static final String URL_BASE_PADRAO = "http://membro-mock:8080";

    private final String urlBase;

    public MembroRestGateway() {
        this(URL_BASE_PADRAO);
    }

    public MembroRestGateway(String urlBase) {
        if (urlBase == null || urlBase.trim().length() == 0) {
            throw new IllegalArgumentException("urlBase do serviço de membros é obrigatória.");
        }
        this.urlBase = urlBase;
    }

    public MembroRespostaDTO buscarPorIdExterno(Long idExterno)
            throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros/" + idExterno);
            conn = abrirConexao(url, "GET");

            int status = conn.getResponseCode();
            if (status == 404) throw new MembroNaoEncontradoException(idExterno);
            if (status != 200) throw new ServicoMembroIndisponivelException(
                "HTTP " + status, null);

            return deserializar(conn.getInputStream());
        } catch (MembroNaoEncontradoException e) {
            throw e;
        } catch (ServicoMembroIndisponivelException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public MembroRespostaDTO criar(MembroCriacaoDTO dto) throws MembroIntegracaoException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros");
            conn = abrirConexao(url, "POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] corpo = serializar(dto);
            OutputStream os = conn.getOutputStream();
            os.write(corpo);
            os.flush();
            os.close();

            int status = conn.getResponseCode();
            if (status != 200 && status != 201) {
                throw new ServicoMembroIndisponivelException("HTTP " + status + " ao criar membro.", null);
            }
            return deserializar(conn.getInputStream());
        } catch (MembroIntegracaoException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação ao criar membro.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public List<MembroRespostaDTO> listarTodos() throws ServicoMembroIndisponivelException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlBase + "/membros");
            conn = abrirConexao(url, "GET");
            int status = conn.getResponseCode();
            if (status != 200) throw new ServicoMembroIndisponivelException("HTTP " + status, null);
            return deserializarLista(conn.getInputStream());
        } catch (ServicoMembroIndisponivelException e) {
            throw e;
        } catch (IOException e) {
            throw new ServicoMembroIndisponivelException("Falha de comunicação.", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private HttpURLConnection abrirConexao(URL url, String metodo) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(metodo);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(TIMEOUT_CONEXAO_MS);
        conn.setReadTimeout(TIMEOUT_LEITURA_MS);
        return conn;
    }

    private byte[] serializar(MembroCriacaoDTO dto) {
        JSONObject obj = new JSONObject();
        obj.put("nome", dto.getNome());
        obj.put("email", dto.getEmail());
        return obj.toString().getBytes(java.nio.charset.Charset.forName("UTF-8"));
    }

    private MembroRespostaDTO deserializar(InputStream is) throws IOException {
        String jsonStr = IOUtils.toString(is, "UTF-8");
        JSONObject obj = JSONObject.fromObject(jsonStr);
        MembroRespostaDTO dto = new MembroRespostaDTO();
        dto.setId(obj.getLong("id"));
        dto.setNome(obj.getString("nome"));
        dto.setEmail(obj.optString("email"));
        dto.setAtribuicao(obj.optString("atribuicao"));
        return dto;
    }

    private List<MembroRespostaDTO> deserializarLista(InputStream is) throws IOException {
        String jsonStr = IOUtils.toString(is, "UTF-8");
        JSONArray arr = JSONArray.fromObject(jsonStr);
        List<MembroRespostaDTO> lista = new ArrayList<MembroRespostaDTO>();
        for (int i = 0; i < arr.size(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            MembroRespostaDTO dto = new MembroRespostaDTO();
            dto.setId(obj.getLong("id"));
            dto.setNome(obj.getString("nome"));
            dto.setEmail(obj.optString("email"));
            dto.setAtribuicao(obj.optString("atribuicao"));
            lista.add(dto);
        }
        return lista;
    }
}
