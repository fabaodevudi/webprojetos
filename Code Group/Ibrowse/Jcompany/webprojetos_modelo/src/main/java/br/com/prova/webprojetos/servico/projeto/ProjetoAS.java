package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.inject.Inject;

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.modelo.PlcBaseAS;
import com.powerlogic.jcompany.modelo.anotacoes.QPlcDefault;
import com.powerlogic.jcompany.modelo.util.PlcIocModeloUtil;

import br.com.prova.persistencia.hibernate.projeto.ProjetoDAO;
import br.com.prova.webprojetos.comuns.AppException;
import br.com.prova.webprojetos.dto.PortfolioResumoDTO;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;

public class ProjetoAS extends PlcBaseAS {

    private ProjetoDAO projetoDAO;
    private final CalculadoraRiscoProjeto calculadoraRisco;

    @Inject
    public ProjetoAS(@QPlcDefault PlcIocModeloUtil ioc) {
        this.projetoDAO = (ProjetoDAO) ioc.getObjetoPersistencia(ProjetoDAO.class);
        this.calculadoraRisco = new CalculadoraRiscoProjeto();
    }

    public ProjetoAS(ProjetoDAO projetoDAO, CalculadoraRiscoProjeto calculadoraRisco) {
        this.projetoDAO       = projetoDAO;
        this.calculadoraRisco = calculadoraRisco;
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
        if (s == StatusProjeto.INICIADO || s == StatusProjeto.ENCERRADO) { // Atualizado para máquina de estados reduzida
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
            if (pm.getPapel() == null) {
                throw new AppException("webprojetos.projeto.membro.papel.obrigatorio");
            }
            if (membro.getAtribuicao() != AtribuicaoMembro.FUNCIONARIO) {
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
            long projetosDoMembro = projetoDAO.contaProjetosAtivosPorMembro(
                membro.getId(), projetoId);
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

    public void validarGerenteResponsavel(ProjetoEntity projeto,
                                           Set<Long> idsMembroAtivos) throws PlcException {
        MembroEntity gerente = projeto.getGerenteResponsavel();
        if (gerente == null) {
            throw new AppException("webprojetos.projeto.gerente.obrigatorio");
        }
        if (gerente.getAtribuicao() != AtribuicaoMembro.FUNCIONARIO) {
            throw new AppException("webprojetos.projeto.gerente.somente.funcionario");
        }
        if (gerente.getAtivo() != PlcSimNao.S) {
            throw new AppException("#O gerente responsável deve estar ativo.");
        }
        if (gerente.getId() == null || !idsMembroAtivos.contains(gerente.getId())) {
            throw new AppException("webprojetos.projeto.gerente.fora.equipe");
        }
    }

    public PortfolioResumoDTO recuperarPortfolio() throws PlcException {
        Map<String, Long>       quant     = projetoDAO.quantidadePorStatus();
        Map<String, BigDecimal> orc       = projetoDAO.totalOrcadoPorStatus();
        List<ProjetoEntity>     encerrados = projetoDAO.recuperarEncerrados();
        BigDecimal              media     = calcularMediaEmDias(encerrados);
        long                    membros   = projetoDAO.totalMembrosUnicos();
        return new PortfolioResumoDTO(quant, orc, media, membros);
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

    private long calcularDiasEntre(java.util.Date inicio, java.util.Date fim) {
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
