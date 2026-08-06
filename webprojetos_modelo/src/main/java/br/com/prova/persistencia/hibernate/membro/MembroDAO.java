package br.com.prova.persistencia.hibernate.membro;

import br.com.prova.persistencia.hibernate.AppBaseDAO;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import com.powerlogic.jcompany.comuns.PlcException;

public class MembroDAO extends AppBaseDAO {
	private static final long serialVersionUID = 1L;

	public MembroEntity buscarPorIdExterno(Long idExterno) throws PlcException {
		return (MembroEntity) getSession().createQuery(
			"from MembroEntity m where m.idExterno = :id"
		).setParameter("id", idExterno).uniqueResult();
	}

	public void salvaOuAtualiza(MembroEntity local) throws PlcException {
		getSession().saveOrUpdate(local);
	}
}
