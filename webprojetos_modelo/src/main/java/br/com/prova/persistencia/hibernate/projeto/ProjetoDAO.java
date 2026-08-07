package br.com.prova.persistencia.hibernate.projeto;

import br.com.prova.persistencia.hibernate.AppBaseDAO;
import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import com.powerlogic.jcompany.comuns.PlcException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Query;

public class ProjetoDAO extends AppBaseDAO {
	private static final long serialVersionUID = 1L;

	public long contaProjetosAtivosPorMembro(Long membroId, Long projetoIdAtual) throws PlcException {
		StringBuilder hql = new StringBuilder();
		hql.append("select count(distinct pm.projeto.id) ");
		hql.append("from ProjetoMembroEntity pm ");
		hql.append("where pm.membro.id = :idMembro ");
		hql.append("and pm.projeto.status <> :encerrado ");
		hql.append("and pm.projeto.status <> :cancelado ");
		if (projetoIdAtual != null) {
			hql.append("and pm.projeto.id <> :projetoIdAtual ");
		}

		Query query = getSession().createQuery(hql.toString())
				.setParameter("idMembro", membroId)
				.setParameter("encerrado", StatusProjeto.ENCERRADO)
				.setParameter("cancelado", StatusProjeto.CANCELADO);
		if (projetoIdAtual != null) {
			query.setParameter("projetoIdAtual", projetoIdAtual);
		}

		Long count = (Long) query.uniqueResult();
		return count != null ? count.longValue() : 0L;
	}

	@SuppressWarnings("unchecked")
	public Map<String, Long> quantidadePorStatus() throws PlcException {
		List<Object[]> resultados = getSession().createQuery(
			"select p.status, count(p.id) from ProjetoEntity p group by p.status"
		).list();
		
		Map<String, Long> mapa = new HashMap<String, Long>();
		for (Object[] linha : resultados) {
			StatusProjeto status = (StatusProjeto) linha[0];
			Long contagem = (Long) linha[1];
			mapa.put(status.name(), contagem);
		}
		return mapa;
	}

	@SuppressWarnings("unchecked")
	public Map<String, BigDecimal> totalOrcadoPorStatus() throws PlcException {
		List<Object[]> resultados = getSession().createQuery(
			"select p.status, sum(p.orcamentoTotal) from ProjetoEntity p where p.orcamentoTotal is not null group by p.status"
		).list();
		
		Map<String, BigDecimal> mapa = new HashMap<String, BigDecimal>();
		for (Object[] linha : resultados) {
			StatusProjeto status = (StatusProjeto) linha[0];
			BigDecimal soma = (BigDecimal) linha[1];
			mapa.put(status.name(), soma);
		}
		return mapa;
	}

	@SuppressWarnings("unchecked")
	public List<ProjetoEntity> recuperarEncerrados() throws PlcException {
		return getSession().getNamedQuery("ProjetoEntity.recuperaEncerrados")
				.setParameter("status", StatusProjeto.ENCERRADO)
				.list();
	}

	public long totalMembrosUnicos() throws PlcException {
		Long count = (Long) getSession().getNamedQuery("ProjetoMembroEntity.contaMembrosUnicos")
				.uniqueResult();
		return count != null ? count.longValue() : 0L;
	}
}
