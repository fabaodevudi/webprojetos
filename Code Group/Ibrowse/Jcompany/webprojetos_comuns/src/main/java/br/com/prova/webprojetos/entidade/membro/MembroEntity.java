package br.com.prova.webprojetos.entidade.membro;

import javax.persistence.Entity;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

import org.hibernate.annotations.AccessType;

import com.powerlogic.jcompany.comuns.anotacao.PlcIoC;

@Entity
@Table(name = "MEMBRO")
@SequenceGenerator(name = "SE_MEMBRO", sequenceName = "SE_MEMBRO")
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.membro.MembroDAO")
@AccessType("field")
@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name = "MembroEntity.queryMan", query = "from MembroEntity obj"),
	@NamedQuery(name = "MembroEntity.querySel", query = "select new MembroEntity(obj.id, obj.nome, obj.email) from MembroEntity obj order by obj.nome asc"),
	@NamedQuery(name = "MembroEntity.querySelLookup", query = "select new MembroEntity(obj.id, obj.nome) from MembroEntity obj where obj.id = ? order by obj.nome asc")
})
public class MembroEntity extends Membro {

	public MembroEntity() {
	}

	public MembroEntity(Long id, String nome) {
		setId(id);
		setNome(nome);
	}

	public MembroEntity(Long id, String nome, String email) {
		setId(id);
		setNome(nome);
		setEmail(email);
	}

	@Override
	public String toString() {
		return getNome();
	}
}
