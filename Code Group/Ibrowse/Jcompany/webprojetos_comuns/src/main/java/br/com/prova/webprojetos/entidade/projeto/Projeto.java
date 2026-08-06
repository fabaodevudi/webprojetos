package br.com.prova.webprojetos.entidade.projeto;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import javax.persistence.CascadeType;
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
import javax.persistence.OneToMany;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.validation.Valid;

import br.com.prova.webprojetos.entidade.AppBaseEntity;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import org.hibernate.annotations.ForeignKey;

import com.powerlogic.jcompany.dominio.valida.PlcValidacaoUnificada;

@MappedSuperclass
@PlcValidacaoUnificada
public abstract class Projeto extends AppBaseEntity {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO, generator = "SE_PROJETO")
	@Column(name = "OID_PROJETO", nullable = false, length = 9)
	private Long id;

	@NotNull
	@Size(max = 120)
	@Column(name = "NM_PROJETO", nullable = false, length = 120)
	private String nome;

	@NotNull
	@Size(max = 4000)
	@Column(name = "DS_PROJETO", nullable = false, length = 4000)
	private String descricao;

	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "DT_INICIO", nullable = true, length = 11)
	private Date dataInicio;

	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "DT_PREVISAO_TERMINO", nullable = true, length = 11)
	private Date previsaoTermino;

	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "DT_REAL_TERMINO", nullable = true, length = 11)
	private Date dataRealTermino;

	@Column(name = "VR_ORCAMENTO_TOTAL", nullable = true, length = 15, precision = 15, scale = 2)
	private BigDecimal orcamentoTotal;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "TP_STATUS", nullable = false, length = 30)
	private StatusProjeto status = StatusProjeto.EM_ANALISE;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(name = "TP_RISCO", nullable = false, length = 30)
	private RiscoProjeto risco;

	@Valid
	@ManyToOne(targetEntity = MembroEntity.class, fetch = FetchType.LAZY)
	@JoinColumn(name = "OID_GERENTE", referencedColumnName = "OID_MEMBRO", nullable = true)
	@ForeignKey(name="none")
	private MembroEntity gerenteResponsavel;

	@javax.persistence.Transient
	private Long gerenteResponsavelId;

	@javax.persistence.Transient
	private String gerenteResponsavelNome;

	@Valid
	@OneToMany(targetEntity = ProjetoMembroEntity.class, fetch = FetchType.LAZY, cascade = CascadeType.ALL, mappedBy = "projeto")
	private List<ProjetoMembro> membros;

	@javax.persistence.PostLoad
	public void aposCarregar() {
		if (this.gerenteResponsavel != null) {
			try {
				this.gerenteResponsavelNome = this.gerenteResponsavel.getNome();
				this.gerenteResponsavelId = this.gerenteResponsavel.getId();
			} catch (Exception e) {
				// Ignore lazy loading exceptions
			}
		}
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public Date getDataInicio() {
		return dataInicio;
	}

	public void setDataInicio(Date dataInicio) {
		this.dataInicio = dataInicio;
	}

	public Date getPrevisaoTermino() {
		return previsaoTermino;
	}

	public void setPrevisaoTermino(Date previsaoTermino) {
		this.previsaoTermino = previsaoTermino;
	}

	public Date getDataRealTermino() {
		return dataRealTermino;
	}

	public void setDataRealTermino(Date dataRealTermino) {
		this.dataRealTermino = dataRealTermino;
	}

	public BigDecimal getOrcamentoTotal() {
		return orcamentoTotal;
	}

	public void setOrcamentoTotal(BigDecimal orcamentoTotal) {
		this.orcamentoTotal = orcamentoTotal;
	}

	public StatusProjeto getStatus() {
		return status;
	}

	public void setStatus(StatusProjeto status) {
		this.status = status;
	}

	public RiscoProjeto getRisco() {
		return risco;
	}

	public void setRisco(RiscoProjeto risco) {
		this.risco = risco;
	}

	public MembroEntity getGerenteResponsavel() {
		return gerenteResponsavel;
	}

	public void setGerenteResponsavel(MembroEntity gerenteResponsavel) {
		this.gerenteResponsavel = gerenteResponsavel;
		this.gerenteResponsavelId = gerenteResponsavel == null ? null : gerenteResponsavel.getId();
		this.gerenteResponsavelNome = gerenteResponsavel == null ? null : gerenteResponsavel.getNome();
	}

	public Long getGerenteResponsavelId() {
		if (gerenteResponsavelId == null && gerenteResponsavel != null) {
			return gerenteResponsavel.getId();
		}
		return gerenteResponsavelId;
	}

	public void setGerenteResponsavelId(Long gerenteResponsavelId) {
		this.gerenteResponsavelId = gerenteResponsavelId;
		if (gerenteResponsavelId == null) {
			this.gerenteResponsavel = null;
			return;
		}
		if (this.gerenteResponsavel == null || !gerenteResponsavelId.equals(this.gerenteResponsavel.getId())) {
			MembroEntity gerente = new MembroEntity();
			gerente.setId(gerenteResponsavelId);
			this.gerenteResponsavel = gerente;
		}
	}

	public String getGerenteResponsavelNome() {
		if (gerenteResponsavelNome == null && gerenteResponsavel != null) {
			return gerenteResponsavel.getNome();
		}
		return gerenteResponsavelNome;
	}

	public void setGerenteResponsavelNome(String gerenteResponsavelNome) {
		this.gerenteResponsavelNome = gerenteResponsavelNome;
		if (this.gerenteResponsavel != null) {
			this.gerenteResponsavel.setNome(gerenteResponsavelNome);
		}
	}

	public List<ProjetoMembro> getMembros() {
		return membros;
	}

	public void setMembros(List<ProjetoMembro> membros) {
		this.membros = membros;
	}
}
