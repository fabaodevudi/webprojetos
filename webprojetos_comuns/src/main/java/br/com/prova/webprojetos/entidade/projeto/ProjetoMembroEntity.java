package br.com.prova.webprojetos.entidade.projeto;

import javax.persistence.Entity;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import org.hibernate.annotations.AccessType;

import com.powerlogic.jcompany.comuns.anotacao.PlcBusinessKey;
import com.powerlogic.jcompany.comuns.anotacao.PlcIoC;

@Entity
@Table(name = "PROJETO_MEMBRO", uniqueConstraints = {@UniqueConstraint(name = "uk_projeto_membro", columnNames = { "OID_PROJETO", "OID_MEMBRO" })})
@SequenceGenerator(name = "SE_PROJETO_MEMBRO", sequenceName = "SE_PROJETO_MEMBRO")
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
@PlcBusinessKey(props = {"membroId"})
@AccessType("field")
@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name = "ProjetoMembroEntity.queryMan", query = "from ProjetoMembroEntity obj"),
	@NamedQuery(name = "ProjetoMembroEntity.contaProjetosAtivosPorMembro", query = "select count(distinct pm.projeto.id) from ProjetoMembroEntity pm where pm.membro.id = :idMembro and pm.projeto.status <> 'ENCERRADO' and pm.projeto.status <> 'CANCELADO'"),
	@NamedQuery(name = "ProjetoMembroEntity.contaMembrosUnicos", query = "select count(distinct pm.membro.id) from ProjetoMembroEntity pm")
})
public class ProjetoMembroEntity extends ProjetoMembro {

	public ProjetoMembroEntity() {
	}

	public ProjetoMembroEntity(Long id) {
		setId(id);
	}
}
