package br.com.prova.webprojetos.entidade.membro;

import javax.persistence.Entity;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import org.hibernate.annotations.AccessType;

import com.powerlogic.jcompany.comuns.anotacao.PlcIoC;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;

@Entity
@Table(name = "MEMBRO", uniqueConstraints = {@UniqueConstraint(name="uk_membro_id_externo", columnNames={"ID_EXTERNO"})})
@SequenceGenerator(name = "SE_MEMBRO", sequenceName = "se_membro")
@PlcIoC(nomeClasseDAO = "br.com.prova.persistencia.hibernate.membro.MembroDAO")
@AccessType("field")
@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name = "MembroEntity.queryMan", query = "from MembroEntity obj"),
	@NamedQuery(name = "MembroEntity.querySel", query = "select new MembroEntity(obj.id, obj.nome, obj.email, obj.atribuicao) from MembroEntity obj where obj.ativo = 'S' order by obj.nome asc"),
	@NamedQuery(name = "MembroEntity.querySelLookup", query = "select new MembroEntity(obj.id, obj.nome) from MembroEntity obj where obj.id = ? order by obj.nome asc"),
	@NamedQuery(name = "MembroEntity.recuperaFuncionariosAtivos", query = "from MembroEntity obj where obj.ativo = 'S' and obj.atribuicao = 'FUNCIONARIO'")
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

	public MembroEntity(Long id, String nome, String email, AtribuicaoMembro atribuicao) {
		this(id, nome, email);
		setAtribuicao(atribuicao);
	}

	@Override
	public String toString() {
		return getNome();
	}
}
