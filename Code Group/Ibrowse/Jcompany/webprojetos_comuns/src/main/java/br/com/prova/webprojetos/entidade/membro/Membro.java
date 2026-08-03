package br.com.prova.webprojetos.entidade.membro;

import javax.persistence.Column;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.MappedSuperclass;

import br.com.prova.webprojetos.entidade.AppBaseEntity;
import br.com.prova.webprojetos.entidade.projeto.AtribuicaoMembro;

import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;
import com.powerlogic.jcompany.dominio.valida.PlcValidacaoUnificada;

@MappedSuperclass
@PlcValidacaoUnificada
public abstract class Membro extends AppBaseEntity {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO, generator = "SE_MEMBRO")
	@Column(name = "OID_MEMBRO", nullable = false, length = 9)
	private Long id;

	@Column(name = "NM_MEMBRO", nullable = false, length = 120)
	private String nome;

	@Column(name = "DS_EMAIL", nullable = true, length = 160)
	private String email;

	@Column(name = "ID_EXTERNO", nullable = true)
	private Long idExterno;

	@Enumerated(EnumType.STRING)
	@Column(name = "TP_ATRIBUICAO", nullable = false, length = 30)
	private AtribuicaoMembro atribuicao = AtribuicaoMembro.ANALISTA;

	@Enumerated(EnumType.STRING)
	@Column(name = "ID_ATIVO", nullable = false, length = 1)
	private PlcSimNao ativo = PlcSimNao.S;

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

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Long getIdExterno() {
		return idExterno;
	}

	public void setIdExterno(Long idExterno) {
		this.idExterno = idExterno;
	}

	public AtribuicaoMembro getAtribuicao() {
		return atribuicao;
	}

	public void setAtribuicao(AtribuicaoMembro atribuicao) {
		this.atribuicao = atribuicao;
	}

	public PlcSimNao getAtivo() {
		return ativo;
	}

	public void setAtivo(PlcSimNao ativo) {
		this.ativo = ativo;
	}
}
