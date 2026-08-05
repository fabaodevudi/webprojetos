package br.com.prova.webprojetos.entidade.projeto;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.MappedSuperclass;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.validation.Valid;

import br.com.prova.webprojetos.entidade.AppBaseEntity;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import org.hibernate.annotations.ForeignKey;

import com.powerlogic.jcompany.dominio.valida.PlcValidacaoUnificada;

@MappedSuperclass
@PlcValidacaoUnificada
public abstract class ProjetoMembro extends AppBaseEntity {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO, generator = "SE_PROJETO_MEMBRO")
	@Column(name = "OID_PROJETO_MEMBRO", nullable = false, length = 9)
	private Long id;

	@Valid
	@ManyToOne(targetEntity = ProjetoEntity.class, fetch = FetchType.LAZY)
	@JoinColumn(name = "OID_PROJETO", referencedColumnName = "OID_PROJETO", nullable = false, updatable = false)
	private Projeto projeto;

	@Valid
	@ManyToOne(targetEntity = MembroEntity.class, fetch = FetchType.LAZY)
	@JoinColumn(name = "OID_MEMBRO", referencedColumnName = "OID_MEMBRO", nullable = true)
	@ForeignKey(name="none")
	private MembroEntity membro;

	private transient Long membroId;

	private transient String membroNome;

	@Enumerated(EnumType.STRING)
	@Column(name = "TP_PAPEL", nullable = false, length = 30)
	private PapelMembroProjeto papel;

	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "DT_ENTRADA", nullable = true, length = 11)
	private Date dataEntrada;



	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Projeto getProjeto() {
		return projeto;
	}

	public void setProjeto(Projeto projeto) {
		this.projeto = projeto;
	}

	public MembroEntity getMembro() {
		return membro;
	}

	public void setMembro(MembroEntity membro) {
		this.membro = membro;
		this.membroId = membro == null ? null : membro.getId();
		this.membroNome = membro == null ? null : membro.getNome();
	}

	public Long getMembroId() {
		if (membroId == null && membro != null) {
			return membro.getId();
		}
		return membroId;
	}

	public void setMembroId(Long membroId) {
		this.membroId = membroId;
		if (membroId == null) {
			this.membro = null;
			return;
		}
		if (this.membro == null || !membroId.equals(this.membro.getId())) {
			MembroEntity membroSelecionado = new MembroEntity();
			membroSelecionado.setId(membroId);
			this.membro = membroSelecionado;
		}
	}

	public String getMembroNome() {
		if (membroNome == null && membro != null) {
			return membro.getNome();
		}
		return membroNome;
	}

	public void setMembroNome(String membroNome) {
		this.membroNome = membroNome;
		if (this.membro != null) {
			this.membro.setNome(membroNome);
		}
	}

	public PapelMembroProjeto getPapel() {
		return papel;
	}

	public void setPapel(PapelMembroProjeto papel) {
		this.papel = papel;
	}

	public Date getDataEntrada() {
		return dataEntrada;
	}

	public void setDataEntrada(Date dataEntrada) {
		this.dataEntrada = dataEntrada;
	}


}
