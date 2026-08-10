package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseAS;

import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.dto.MembroRespostaDTO;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import br.com.prova.webprojetos.gateway.MembroGateway;
import br.com.prova.webprojetos.gateway.MembroNaoEncontradoException;
import br.com.prova.webprojetos.gateway.MembroRestGateway;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

public class ProjetoAS extends PlcBaseAS {

    private ProjetoDAO projetoDAO;
    private final CalculadoraRiscoProjeto calculadoraRisco;
    private MembroGateway membroGateway;

    public ProjetoAS(ProjetoDAO projetoDAO, CalculadoraRiscoProjeto calculadoraRisco) {
        this.projetoDAO       = projetoDAO;
        this.calculadoraRisco = calculadoraRisco;
        this.membroGateway    = new MembroRestGateway();
    }

    public ProjetoAS(ProjetoDAO projetoDAO) {
        this.projetoDAO       = projetoDAO;
        this.calculadoraRisco = new CalculadoraRiscoProjeto();
        this.membroGateway    = new MembroRestGateway();
    }

    public void setMembroGateway(MembroGateway membroGateway) {
        this.membroGateway = membroGateway;
    }

    public void calcularEAtualizarRisco(ProjetoEntity projeto) {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            projeto.getOrcamentoTotal(), projeto.getDataInicio(), projeto.getPrevisaoTermino());
        projeto.setRisco(calculadoraRisco.calcular(dados));
    }

    public void validarStatusInicial(ProjetoEntity projeto, boolean inclusao) throws PlcException {
        if (inclusao && projeto.getStatus() != StatusProjeto.EM_ANALISE) {
            throw new AppException("webprojetos.projeto.status.inicial");
        }
    }

    public void validarTransicaoStatus(StatusProjeto atual, StatusProjeto novo) throws PlcException {
        if (atual == null || novo == null) {
            throw new AppException("#Status atual e novo são obrigatórios.");
        }
        if (!atual.podeMudarPara(novo)) {
            throw new AppException("webprojetos.projeto.status.transicao.invalida",
                new Object[]{ atual.getDescricao(), novo.getDescricao() });
        }
    }

    public void validarExclusao(ProjetoEntity projeto) throws PlcException {
        StatusProjeto s = projeto.getStatus();
        if (s == StatusProjeto.INICIADO || s == StatusProjeto.EM_ANDAMENTO || s == StatusProjeto.ENCERRADO) {
            throw new AppException("webprojetos.projeto.exclusao.bloqueada",
                new Object[]{ s.getDescricao() });
        }
    }

    public void validarDadosBasicos(ProjetoEntity projeto) throws PlcException {
        if (projeto.getOrcamentoTotal() != null
                && projeto.getOrcamentoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException("webprojetos.projeto.orcamento.invalido");
        }
        if (projeto.getDataInicio() != null && projeto.getPrevisaoTermino() != null
                && projeto.getPrevisaoTermino().before(projeto.getDataInicio())) {
            throw new AppException("webprojetos.projeto.data.previsao.invalida");
        }
        if (projeto.getStatus() == StatusProjeto.ENCERRADO
                && projeto.getDataRealTermino() == null) {
            throw new AppException("webprojetos.projeto.data.real.obrigatoria");
        }
        if (projeto.getDataRealTermino() != null && projeto.getDataInicio() != null
                && projeto.getDataRealTermino().before(projeto.getDataInicio())) {
            throw new AppException("webprojetos.projeto.data.real.invalida");
        }
    }

    public Set<Long> validarMembros(ProjetoEntity projeto) throws PlcException {
        List<ProjetoMembro> membros = projeto.getMembros();
        if (membros == null || membros.isEmpty()) {
            throw new AppException("webprojetos.projeto.membro.limite.projeto",
                new Object[]{ Integer.valueOf(0) });
        }

        int       membrosAtivos = 0;
        Set<Long> idsVistos     = new HashSet<Long>();

        for (int i = 0; i < membros.size(); i++) {
            ProjetoMembro pm = membros.get(i);
            if ("S".equals(pm.getIndExcPlc())) continue;

            MembroEntity membro = pm.getMembro();
            if (membro == null) {
                throw new AppException("webprojetos.projeto.membro.obrigatorio");
            }
            if (membro.getId() == null) {
                throw new AppException("#O membro deve estar previamente cadastrado.");
            }
            // Puxa o membro da API REST para evitar NullPointer e EntityNotFoundException, pois ele não está no banco local
            MembroRespostaDTO dto = null;
            try {
                dto = membroGateway.buscarPorIdExterno(membro.getId());
            } catch (MembroNaoEncontradoException e) {
                throw new AppException("#Membro não encontrado na API REST.");
            } catch (Exception e) {
                throw new AppException("#Falha ao comunicar com a API REST para validar membro.");
            }
            if (dto == null) {
                 throw new AppException("#Membro não encontrado na API REST.");
            }

            if (pm.getPapel() == null) {
                throw new AppException("webprojetos.projeto.membro.papel.obrigatorio");
            }
            if (!isAtribuicaoFuncionario(dto.getAtribuicao())) {
                throw new AppException("webprojetos.projeto.membro.somente.funcionario");
            }
            if (membro.getAtivo() != PlcSimNao.S) {
                throw new AppException("#Somente membros ativos podem ser associados.");
            }
            if (!idsVistos.add(membro.getId())) {
                throw new AppException("webprojetos.projeto.membro.duplicado",
                    new Object[]{ membro.getNome() });
            }

            Long projetoId = projeto.getId() != null ? projeto.getId() : Long.valueOf(-1L);
            long projetosDoMembro = contaProjetosAtivosPorMembro(membro.getId(), projetoId);
            if (projetosDoMembro >= 3) {
                throw new AppException("webprojetos.projeto.membro.limite.membro",
                    new Object[]{ membro.getNome(), Long.valueOf(projetosDoMembro) });
            }
            membrosAtivos++;
        }

        if (membrosAtivos < 1 || membrosAtivos > 10) {
            throw new AppException("webprojetos.projeto.membro.limite.projeto",
                new Object[]{ Integer.valueOf(membrosAtivos) });
        }
        return idsVistos;
    }

    protected long contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual) throws PlcException {
        return projetoDAO.contaProjetosAtivosPorMembro(membroId, projetoIdAtual);
    }

    public void validarGerenteResponsavel(ProjetoEntity projeto) throws PlcException {
        MembroEntity gerente = projeto.getGerenteResponsavel();
        if (gerente == null) {
            throw new AppException("webprojetos.projeto.gerente.obrigatorio");
        }
        if (gerente.getId() == null) {
            throw new AppException("#O gerente responsável deve estar previamente cadastrado.");
        }
        MembroRespostaDTO dto = null;
        try {
            dto = membroGateway.buscarPorIdExterno(gerente.getId());
        } catch (MembroNaoEncontradoException e) {
            throw new AppException("#Gerente não encontrado na API REST.");
        } catch (Exception e) {
            throw new AppException("#Falha ao comunicar com a API REST para validar gerente.");
        }
        if (dto == null) {
             throw new AppException("#Gerente não encontrado na API REST.");
        }

        if (!"GERENTE".equals(dto.getAtribuicao())) {
            throw new AppException("#O gerente responsável deve ter o papel de GERENTE na API.");
        }
        if (gerente.getAtivo() != PlcSimNao.S) {
            throw new AppException("#Somente gerentes ativos podem ser associados.");
        }
    }

    boolean isAtribuicaoFuncionario(String atribuicao) {
        return "FUNCIONARIO".equals(atribuicao);
    }

    public PortfolioResumoDTO recuperarPortfolio() throws PlcException {
        Map<String, Long>       quant      = quantidadePorStatus();
        Map<String, BigDecimal> orc        = totalOrcadoPorStatus();
        List<ProjetoEntity>     encerrados = recuperarProjetosEncerrados();
        BigDecimal              media     = calcularMediaEmDias(encerrados);
        long                    membros   = totalMembrosUnicos();
        return new PortfolioResumoDTO(quant, orc, media, membros);
    }

    protected Map<String, Long> quantidadePorStatus() throws PlcException {
        return projetoDAO.quantidadePorStatus();
    }

    protected Map<String, BigDecimal> totalOrcadoPorStatus() throws PlcException {
        return projetoDAO.totalOrcadoPorStatus();
    }

    protected List<ProjetoEntity> recuperarProjetosEncerrados() throws PlcException {
        return projetoDAO.recuperarEncerrados();
    }

    protected long totalMembrosUnicos() throws PlcException {
        return projetoDAO.totalMembrosUnicos();
    }

    private BigDecimal calcularMediaEmDias(List<ProjetoEntity> encerrados) {
        if (encerrados == null || encerrados.isEmpty()) return BigDecimal.ZERO;

        long totalDias      = 0L;
        int  projetosValidos = 0;

        Iterator<ProjetoEntity> it = encerrados.iterator();
        while (it.hasNext()) {
            ProjetoEntity p = it.next();
            if (p.getDataInicio() != null && p.getDataRealTermino() != null
                    && !p.getDataRealTermino().before(p.getDataInicio())) {
                totalDias += calcularDiasEntre(p.getDataInicio(), p.getDataRealTermino());
                projetosValidos++;
            }
        }

        if (projetosValidos == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(totalDias)
               .divide(BigDecimal.valueOf(projetosValidos), 2, BigDecimal.ROUND_HALF_UP);
    }

    private long calcularDiasEntre(Date inicio, Date fim) {
        Calendar cursor = Calendar.getInstance();
        cursor.setTime(inicio);
        normalizar(cursor);

        Calendar limite = Calendar.getInstance();
        limite.setTime(fim);
        normalizar(limite);

        long dias = 0L;
        while (cursor.before(limite)) {
            cursor.add(Calendar.DAY_OF_MONTH, 1);
            dias++;
        }
        return dias;
    }

    private void normalizar(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }
}
