package br.com.prova.webprojetos.entidade.projeto;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

import org.hibernate.annotations.AccessType;

import com.powerlogic.jcompany.comuns.anotacao.PlcIoC;

@Entity
@Table(name = "PROJETO")
@SequenceGenerator(name = "SE_PROJETO", sequenceName = "SE_PROJETO")
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.projeto.ProjetoDAO")
@AccessType("field")
@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name = "ProjetoEntity.queryMan", query = "from ProjetoEntity obj"),
	@NamedQuery(name = "ProjetoEntity.querySel", query = "select new ProjetoEntity(obj.id, obj.nome, obj.dataInicio, obj.status, obj.risco) from ProjetoEntity obj order by obj.nome asc"),
	@NamedQuery(name = "ProjetoEntity.querySelLookup", query = "select new ProjetoEntity(obj.id, obj.nome) from ProjetoEntity obj where obj.id = ? order by obj.nome asc")
})
public class ProjetoEntity extends Projeto {

	public ProjetoEntity() {
	}

	public ProjetoEntity(Long id, String nome) {
		setId(id);
		setNome(nome);
	}

	public ProjetoEntity(Long id, String nome, Date dataInicio, StatusProjeto status, RiscoProjeto risco) {
		setId(id);
		setNome(nome);
		setDataInicio(dataInicio);
		setStatus(status);
		setRisco(risco);
	}

	@Override
	public String toString() {
		return getNome();
	}
}
