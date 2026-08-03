package br.com.prova.webprojetos.entidade.projeto;

import javax.persistence.Entity;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

import org.hibernate.annotations.AccessType;

import com.powerlogic.jcompany.comuns.anotacao.PlcIoC;

@Entity
@Table(name = "PROJETO_MEMBRO")
@SequenceGenerator(name = "SE_PROJETO_MEMBRO", sequenceName = "SE_PROJETO_MEMBRO")
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
@AccessType("field")
@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name = "ProjetoMembroEntity.queryMan", query = "from ProjetoMembroEntity obj"),
	@NamedQuery(name = "ProjetoMembroEntity.querySelLookup", query = "select new ProjetoMembroEntity(obj.id) from ProjetoMembroEntity obj where obj.id = ? order by obj.id asc")
})
public class ProjetoMembroEntity extends ProjetoMembro {

	public ProjetoMembroEntity() {
	}

	public ProjetoMembroEntity(Long id) {
		setId(id);
	}
}
