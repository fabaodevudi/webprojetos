package br.com.prova.webprojetos.entidade.postgre;

import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.dominio.tipo.PlcSimNao;
import com.powerlogic.jcompany.dominio.valida.PlcValidacaoUnificada;
import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.GenerationType;
import javax.persistence.MappedSuperclass;
import javax.persistence.GeneratedValue;


@MappedSuperclass
@PlcValidacaoUnificada
public abstract class SegUsuario extends PlcBaseVO{
	@Id @GeneratedValue(strategy=GenerationType.AUTO, generator = "")
	@Column (name = "OID_USUARIO", nullable=false, length=19)
	private Long id;

	private static final long serialVersionUID = 1L;
	
	@Column (name = "NOM_USUARIO", nullable=false, length=255)
	private String nomUsuario;
	
	@Column (name = "USR_APELIDO", nullable=false, length=255)
	private String usrApelido;
	
	@Column (name = "USR_EMAIL", nullable=false, length=255)
	private String usrEmail;
	
	@Column (name = "USR_LOGIN", nullable=false, length=255)
	private String usrLogin;
	
	@Column (name = "SEN_USUARIO", nullable=false, length=60)
	private String senUsuario;
	
	@Column (name = "NR_CPF", nullable=false, length=20)
	private String nrCpf;
	
	@Column (name = "CD_USUARIO", nullable=false, length=12)
	private	Long cdUsuario;
	
	@Column (name = "IDC_INATIVO", nullable=false, length=1)
	private PlcSimNao idcInativo;
	
	public String getNomUsuario() {
		return nomUsuario;
	}
	
	public void setNomUsuario(String nomUsuario) {
		this.nomUsuario = nomUsuario;
	}
	
	public String getUsrApelido() {
		return usrApelido;
	}
	
	public void setUsrApelido(String usrApelido) {
		this.usrApelido = usrApelido;
	}
	
	public String getUsrEmail() {
		return usrEmail;
	}
	
	public void setUsrEmail(String usrEmail) {
		this.usrEmail = usrEmail;
	}
	
	public String getUsrLogin() {
		return usrLogin;
	}
	
	public void setUsrLogin(String usrLogin) {
		this.usrLogin = usrLogin;
	}
	
	public String getSenUsuario() {
		return senUsuario;
	}
	
	public void setSenUsuario(String senUsuario) {
		this.senUsuario = senUsuario;
	}
	
	public String getNrCpf() {
		return nrCpf;
	}
	
	public void setNrCpf(String nrCpf) {
		this.nrCpf = nrCpf;
	}
	
	public Long getCdUsuario() {
		return cdUsuario;
	}
	
	public void setCdUsuario(Long cdUsuario) {
		this.cdUsuario = cdUsuario;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id=id;
	}

	public void setIdcInativo(PlcSimNao idcInativo) {
		this.idcInativo = idcInativo;
	}

	public PlcSimNao getIdcInativo() {
		return idcInativo;
	}

}
