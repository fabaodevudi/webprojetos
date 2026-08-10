package br.com.prova.webprojetos.servico.projeto;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.dto.MembroCriacaoDTO;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.PapelMembroProjeto;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembroEntity;
import br.com.prova.webprojetos.entidade.projeto.RiscoProjeto;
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
    public void deveBloquearTransicaoComStatusNulo() throws Exception {
        criarProjetoAS().validarTransicaoStatus(null, StatusProjeto.INICIADO);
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
    public void deveValidarDadosBasicosValidos() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setOrcamentoTotal(new BigDecimal("1000"));
        projeto.setDataInicio(data(2026, 8, 1));
        projeto.setPrevisaoTermino(data(2026, 8, 10));
        projeto.setDataRealTermino(data(2026, 8, 9));
        projeto.setStatus(StatusProjeto.ENCERRADO);

        criarProjetoAS().validarDadosBasicos(projeto);
    }

    @Test
    public void deveCalcularEAtualizarRisco() {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setOrcamentoTotal(new BigDecimal("600000"));
        projeto.setDataInicio(data(2026, 1, 1));
        projeto.setPrevisaoTermino(data(2026, 2, 1));

        criarProjetoAS().calcularEAtualizarRisco(projeto);

        assertEquals(RiscoProjeto.ALTO, projeto.getRisco());
    }

    @Test
    public void deveValidarEquipeComFuncionarioAtivo() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        ProjetoEntity projeto = projetoComMembros(membroProjeto(1L, "Ana"));

        Set<Long> ids = projetoAS.validarMembros(projeto);

        assertTrue(ids.contains(Long.valueOf(1L)));
    }

    @Test(expected = AppException.class)
    public void deveBloquearProjetoComListaDeMembrosNula() throws Exception {
        criarProjetoAS().validarMembros(new ProjetoEntity());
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

    @Test
    public void devePermitirDezMembrosAtivos() throws Exception {
        List<ProjetoMembro> membros = new ArrayList<ProjetoMembro>();
        for (long id = 1L; id <= 10L; id++) {
            membros.add(membroProjeto(id, "Membro " + id));
        }

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setMembros(membros);

        Set<Long> ids = criarProjetoAS().validarMembros(projeto);

        assertEquals(10, ids.size());
    }

    @Test(expected = AppException.class)
    public void deveBloquearEquipeSemMembrosAtivos() throws Exception {
        ProjetoMembro membro = membroProjeto(1L, "Ana");
        membro.setIndExcPlc("S");

        criarProjetoAS().validarMembros(projetoComMembros(membro));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroDuplicadoNoMesmoProjeto() throws Exception {
        ProjetoEntity projeto = projetoComMembros(
            membroProjeto(1L, "Ana"),
            membroProjeto(1L, "Ana"));

        criarProjetoAS().validarMembros(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearDetalheSemMembro() throws Exception {
        ProjetoMembroEntity detalhe = new ProjetoMembroEntity();
        detalhe.setPapel(PapelMembroProjeto.DESENVOLVEDOR);

        criarProjetoAS().validarMembros(projetoComMembros(detalhe));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroSemId() throws Exception {
        criarProjetoAS().validarMembros(projetoComMembros(membroProjeto(null, "Ana")));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroNaoEncontradoNaApi() throws Exception {
        criarProjetoAS().validarMembros(projetoComMembros(membroProjeto(77L, "Desconhecido")));
    }

    @Test(expected = AppException.class)
    public void deveBloquearFalhaDeApiAoValidarMembro() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().falharNaBusca();

        projetoAS.validarMembros(projetoComMembros(membroProjeto(1L, "Ana")));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroSemPapel() throws Exception {
        ProjetoMembro membro = membroProjeto(1L, "Ana");
        membro.setPapel(null);

        criarProjetoAS().validarMembros(projetoComMembros(membro));
    }

    @Test(expected = AppException.class)
    public void deveBloquearMembroNaoFuncionarioPelaApi() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(1L, "GERENTE");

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
    public void deveValidarGerenteComAtribuicaoGerente() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(99L, "GERENTE");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test
    public void devePermitirGerenteSeparadoDaEquipeDeFuncionarios() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(99L, "GERENTE");

        ProjetoEntity projeto = projetoComMembros(membroProjeto(1L, "Ana"));
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        projetoAS.validarMembros(projeto);
        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test
    public void deveValidarProjetoCompletoComGerenteEEquipe() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(99L, "GERENTE");

        ProjetoEntity projeto = projetoComMembros(
            membroProjeto(1L, "Ana"),
            membroProjeto(2L, "Bruno"));
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        Set<Long> idsMembros = projetoAS.validarMembros(projeto);
        assertTrue(idsMembros.contains(Long.valueOf(1L)));
        assertTrue(idsMembros.contains(Long.valueOf(2L)));
        assertFalse(idsMembros.contains(Long.valueOf(99L)));
        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteObrigatorio() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();

        criarProjetoAS().validarGerenteResponsavel(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteSemId() throws Exception {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(null, "Gerente", PlcSimNao.S));

        criarProjetoAS().validarGerenteResponsavel(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteSemAtribuicaoGerenteNaApi() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(99L, "FUNCIONARIO");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearGerenteInativo() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().registrar(99L, "GERENTE");

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.N));

        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test(expected = AppException.class)
    public void deveBloquearFalhaDeApiAoValidarGerente() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.gateway().falharNaBusca();

        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setGerenteResponsavel(membro(99L, "Gerente", PlcSimNao.S));

        projetoAS.validarGerenteResponsavel(projeto);
    }

    @Test
    public void deveRecuperarPortfolioComMediaDeDuracao() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.registrarQuantidadePorStatus(StatusProjeto.EM_ANALISE.name(), 2L);
        projetoAS.registrarTotalOrcadoPorStatus(StatusProjeto.EM_ANALISE.name(), new BigDecimal("3000"));
        projetoAS.registrarTotalMembrosUnicos(4L);
        projetoAS.registrarProjetoEncerrado(projetoEncerrado(data(2026, 8, 1), data(2026, 8, 6)));
        projetoAS.registrarProjetoEncerrado(projetoEncerrado(data(2026, 8, 1), data(2026, 8, 4)));

        PortfolioResumoDTO resumo = projetoAS.recuperarPortfolio();

        assertEquals(Long.valueOf(2L), resumo.getQuantidadePorStatus().get(StatusProjeto.EM_ANALISE.name()));
        assertEquals(new BigDecimal("3000"), resumo.getTotalOrcadoPorStatus().get(StatusProjeto.EM_ANALISE.name()));
        assertEquals(new BigDecimal("4.00"), resumo.getMediaDuracaoEncerradosEmDias());
        assertEquals(4L, resumo.getTotalMembrosUnicosAlocados());
    }

    @Test
    public void deveRecuperarPortfolioComMediaZeroQuandoNaoHaEncerradosValidos() throws Exception {
        FakeProjetoAS projetoAS = criarProjetoAS();
        projetoAS.registrarProjetoEncerrado(projetoEncerrado(data(2026, 8, 6), data(2026, 8, 1)));

        PortfolioResumoDTO resumo = projetoAS.recuperarPortfolio();

        assertEquals(BigDecimal.ZERO, resumo.getMediaDuracaoEncerradosEmDias());
    }

    private FakeProjetoAS criarProjetoAS() {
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
        return new FakeProjetoAS(gateway);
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

    private ProjetoEntity projetoEncerrado(Date inicio, Date termino) {
        ProjetoEntity projeto = new ProjetoEntity();
        projeto.setDataInicio(inicio);
        projeto.setDataRealTermino(termino);
        projeto.setStatus(StatusProjeto.ENCERRADO);
        return projeto;
    }

    private Date data(int ano, int mes, int dia) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(ano, mes - 1, dia, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    private static class FakeProjetoAS extends ProjetoAS {
        private final Map<Long, Long> projetosAtivosPorMembro = new HashMap<Long, Long>();
        private final Map<String, Long> quantidadePorStatus = new HashMap<String, Long>();
        private final Map<String, BigDecimal> totalOrcadoPorStatus = new HashMap<String, BigDecimal>();
        private final List<ProjetoEntity> encerrados = new ArrayList<ProjetoEntity>();
        private final FakeMembroGateway gateway;
        private long totalMembrosUnicos;

        FakeProjetoAS(FakeMembroGateway gateway) {
            super(null);
            this.gateway = gateway;
            setMembroGateway(gateway);
        }

        FakeMembroGateway gateway() {
            return gateway;
        }

        void registrarProjetosAtivos(Long membroId, Long total) {
            projetosAtivosPorMembro.put(membroId, total);
        }

        void registrarQuantidadePorStatus(String status, Long quantidade) {
            quantidadePorStatus.put(status, quantidade);
        }

        void registrarTotalOrcadoPorStatus(String status, BigDecimal total) {
            totalOrcadoPorStatus.put(status, total);
        }

        void registrarProjetoEncerrado(ProjetoEntity projeto) {
            encerrados.add(projeto);
        }

        void registrarTotalMembrosUnicos(long totalMembrosUnicos) {
            this.totalMembrosUnicos = totalMembrosUnicos;
        }

        @Override
        protected long contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual) throws PlcException {
            Long total = projetosAtivosPorMembro.get(membroId);
            return total == null ? 0L : total.longValue();
        }

        @Override
        protected Map<String, Long> quantidadePorStatus() throws PlcException {
            return quantidadePorStatus;
        }

        @Override
        protected Map<String, BigDecimal> totalOrcadoPorStatus() throws PlcException {
            return totalOrcadoPorStatus;
        }

        @Override
        protected List<ProjetoEntity> recuperarProjetosEncerrados() throws PlcException {
            return encerrados;
        }

        @Override
        protected long totalMembrosUnicos() throws PlcException {
            return totalMembrosUnicos;
        }
    }

    private static class FakeMembroGateway implements MembroGateway {
        private final Map<Long, MembroRespostaDTO> membros = new HashMap<Long, MembroRespostaDTO>();
        private boolean falharNaBusca;

        void registrar(Long id, String atribuicao) {
            MembroRespostaDTO dto = new MembroRespostaDTO();
            dto.setId(id);
            dto.setNome("Membro " + id);
            dto.setAtribuicao(atribuicao);
            membros.put(id, dto);
        }

        void falharNaBusca() {
            falharNaBusca = true;
        }

        public MembroRespostaDTO buscarPorIdExterno(Long idExterno)
                throws MembroNaoEncontradoException, ServicoMembroIndisponivelException {
            if (falharNaBusca) {
                throw new ServicoMembroIndisponivelException("API indisponivel", null);
            }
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
