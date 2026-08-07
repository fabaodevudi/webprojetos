package br.com.prova.webprojetos.servico.projeto;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.PapelMembroProjeto;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import br.com.prova.webprojetos.gateway.MembroGateway;
import br.com.prova.webprojetos.gateway.MembroIntegracaoException;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.ServicoMembroIndisponivelException;
import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

public class ProjetoASTest {

    @Test
    public void deveAceitarSomenteFuncionarioComoMembroDeEquipe() {
        ProjetoAS projetoAS = new ProjetoAS(null);

        assertTrue(projetoAS.isAtribuicaoFuncionario("FUNCIONARIO"));
        assertFalse(projetoAS.isAtribuicaoFuncionario("GERENTE"));
        assertFalse(projetoAS.isAtribuicaoFuncionario("TERCEIRIZADO"));
        assertFalse(projetoAS.isAtribuicaoFuncionario(null));
        assertFalse(projetoAS.isAtribuicaoFuncionario(""));
    }

    @Test
    public void deveValidarFluxoDeStatusPermitido() throws Exception {
        ProjetoAS projetoAS = criarProjetoAS();

        projetoAS.validarTransicaoStatus(StatusProjeto.EM_ANALISE, StatusProjeto.ANALISE_REALIZADA);
        projetoAS.validarTransicaoStatus(StatusProjeto.EM_ANDAMENTO, StatusProjeto.ENCERRADO);
        projetoAS.validarTransicaoStatus(StatusProjeto.PLANEJADO, StatusProjeto.PLANEJADO);
    }

    @Test(expected = AppException.class)
    public void deveBloquearTransicaoDeStatusInvalida() throws Exception {
        criarProjetoAS().validarTransicaoStatus(StatusProjeto.EM_ANALISE, StatusProjeto.INICIADO);
    }

    @Test(expected = AppException.class)
    public void deveExigirStatusInicialEmAnaliseNaInclusao() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setStatus(StatusProjeto.INICIADO);

        criarProjetoAS().validarStatusInicial(projeto, true);
    }

    @Test
    public void deveAceitarStatusDiferenteEmAlteracao() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setStatus(StatusProjeto.INICIADO);

        criarProjetoAS().validarStatusInicial(projeto, false);
    }

    @Test(expected = AppException.class)
    public void deveBloquearExclusaoDeProjetoEmAndamento() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setStatus(StatusProjeto.EM_ANDAMENTO);

        criarProjetoAS().validarExclusao(projeto);
    }

    @Test
    public void devePermitirExclusaoDeProjetoEmAnalise() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setStatus(StatusProjeto.EM_ANALISE);

        criarProjetoAS().validarExclusao(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearOrcamentoNaoPositivo() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setOrcamentoTotal(BigDecimal.ZERO);

        criarProjetoAS().validarDadosBasicos(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearPrevisaoAnteriorAoInicio() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setDataInicio(data(2026, 8, 7));
        projeto.setPrevisaoTermino(data(2026, 8, 6));

        criarProjetoAS().validarDadosBasicos(projeto);
    }

    @Test(expected = AppException.class)
    public void deveExigirDataRealParaProjetoEncerrado() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setStatus(StatusProjeto.ENCERRADO);

        criarProjetoAS().validarDadosBasicos(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearDataRealAnteriorAoInicio() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setDataInicio(data(2026, 8, 7));
        projeto.setDataRealTermino(data(2026, 8, 6));

        criarProjetoAS().validarDadosBasicos(projeto);
    }

    @Test
    public void deveValidarEquipeComFuncionarioAtivo() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        ProjetoEntity projeto = projetoComMembros(membroProjeto(1L, "Ana"));

        Set<Long> ids = projetoAS.validarMembros(projeto);

        assertTrue(ids.contains(Long.valueOf(1L)));
    }

    @Test(expected = AppException.class)
    public void deveBloquearProjetoSemMembros() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setMembros(new ArrayList<ProjetoMembro>());

        criarProjetoAS().validarMembros(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearMaisDeDezMembrosAtivos() throws Exception {
        List<ProjetoMembro> membros = new ArrayList<ProjetoMembro>();
        for (long id = 1L; id <= 11L; id++) {
            membros.add(membroProjeto(id, "Membro " + id));
        }

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setMembros(membros);

        criarProjetoAS().validarMembros(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroDuplicadoNoMesmoProjeto() throws Exception {
        ProjetoEntity projeto = projetoComMembros(
            membroProjeto(1L, "Ana"),
            membroProjeto(1L, "Ana"));

        criarProjetoAS().validarMembros(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroNaoFuncionarioPelaApi() throws Exception {
        ProjetoAS projetoAS = criarProjetoAS();
        ((FakeMembroGateway) getGateway(projetoAS)).registrar(1L, "GERENTE");

        projetoAS.validarMembros(projetoComMembros(membroProjeto(1L, "Bruno")));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroInativo() throws Exception {
        ProjetoEntity projeto = projetoComMembros(membroProjeto(1L, "Ana", PlcSimNao.N));

        criarProjetoAS().validarMembros(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroComTresProjetosAtivos() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.registrarProjetosAtivos(1L, 3L);

        ProjetoEntity projeto = projetoComMembros(membroProjeto(1L, "Ana"));

        projetoAS.validarMembros(projeto);
    }

    @Test
    public void deveValidarGerenteQuandoEstaNaEquipeEAtribuicaoEhGerente() throws Exception {
        ProjetoAS projetoAS = criarProjetoAS();
        ((FakeMembroGateway) getGateway(projetoAS)).registrar(99L, "GERENTE");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        Set<Long> idsEquipe = new HashSet<Long>();
        idsEquipe.add(Long.valueOf(99L));

        projetoAS.validarGerenteResponsavel(projeto, idsEquipe);
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteForaDaEquipe() throws Exception {
        ProjetoAS projetoAS = criarProjetoAS();
        ((FakeMembroGateway) getGateway(projetoAS)).registrar(99L, "GERENTE");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        projetoAS.validarGerenteResponsavel(projeto, new HashSet<Long>());
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteSemAtribuicaoGerenteNaApi() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        Set<Long> idsEquipe = new HashSet<Long>();
        idsEquipe.add(Long.valueOf(99L));

        criarProjetoAS().validarGerenteResponsavel(projeto, idsEquipe);
    }

    private FakeProjetoAS criarProjetoAS() {
        FakeProjetoAS projetoAS = new FakeProjetoAS();
        FakeMembroGateway gateway = new FakeMembroGateway();
        gateway.registrar(1L, "FUNCIONARIO");
        gateway.registrar(2L, "FUNCIONARIO");
        gateway.registrar(3L, "FUNCIONARIO");
        gateway.registrar(4L, "FUNCIONARIO");
        gateway.registrar(5L, "FUNCIONARIO");
        gateway.registrar(6L, "FUNCIONARIO");
        gateway.registrar(7L, "FUNCIONARIO");
        gateway.registrar(8L, "FUNCIONARIO");
        gateway.registrar(9L, "FUNCIONARIO");
        gateway.registrar(10L, "FUNCIONARIO");
        gateway.registrar(11L, "FUNCIONARIO");
        projetoAS.setMembroGateway(gateway);
        return projetoAS;
    }

    private MembroGateway getGateway(ProjetoAS projetoAS) throws Exception {
        java.lang.reflect.Field field = ProjetoAS.class.getDeclaredField("membroGateway");
        field.setAccessible(true);
        return (MembroGateway) field.get(projetoAS);
    }

    private ProjetoEntity projetoComMembros(ProjetoMembro... membros) {
        ProjetoEntity projeto = new ProjetoEntity();
        List<ProjetoMembro> lista = new ArrayList<ProjetoMembro>();
        for (int i = 0; i < membros.length; i++) {
            lista.add(membros[i]);
        }
        projeto.setMembros(lista);
        return projeto;
    }

    private ProjetoMembro membroProjeto(Long id, String nome) {
        return membroProjeto(id, nome, PlcSimNao.S);
    }

    private ProjetoMembro membroProjeto(Long id, String nome, PlcSimNao ativo) {
        ProjetoMembroEntity detalhe = new ProjetoMembroEntity();
        detalhe.setMembro(membro(id, nome, ativo));
        detalhe.setPapel(PapelMembroProjeto.DESENVOLVEDOR);
        return detalhe;
    }

    private MembroEntity membro(Long id, String nome, PlcSimNao ativo) {
        MembroEntity membro = new MembroEntity();
        membro.setId(id);
        membro.setNome(nome);
        membro.setAtivo(ativo);
        return membro;
    }

    private Date data(int ano, int mes, int dia) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(ano, mes - 1, dia, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    private static class FakeProjetoAS extends ProjetoAS {
        private final Map<Long, Long> projetosAtivosPorMembro = new HashMap<Long, Long>();

        FakeProjetoAS() {
            super(null);
        }

        void registrarProjetosAtivos(Long membroId, Long total) {
            projetosAtivosPorMembro.put(membroId, total);
        }

        @Override
        protected long contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual) throws PlcException {
            Long total = projetosAtivosPorMembro.get(membroId);
            return total == null ? 0L : total.longValue();
        }
    }

    private static class FakeMembroGateway implements MembroGateway {
        private final Map<Long, MembroRespostaDTO> membros = new HashMap<Long, MembroRespostaDTO>();

        void registrar(Long id, String atribuicao) {
            MembroRespostaDTO dto = new MembroRespostaDTO();
            dto.setId(id);
            dto.setNome("Membro " + id);
            dto.setAtribuicao(atribuicao);
            membros.put(id, dto);
        }

        public MembroRespostaDTO buscarPorIdExterno(Long idExterno)
                throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
            return membros.get(idExterno);
        }

        public MembroRespostaDTO criar(MembroCriacaoDTO dto) throws MembroIntegracaoException {
            throw new UnsupportedOperationException();
        }

        public List<MembroRespostaDTO> listarTodos() throws ServicoMembroIndisponivelException {
            return new ArrayList<MembroRespostaDTO>(membros.values());
        }
    }
}
