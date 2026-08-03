package br.com.prova.webprojetos.entidade.postgre;


import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import org.hibernate.annotations.AccessType;
import javax.persistence.Entity;
/**
 * Classe Concreta gerada a partir do assistente
 */
@Entity
@Table(name="SEG_USUARIO", schema="POSTGRE")
@AccessType("field")


@SuppressWarnings("serial")
@NamedQueries({
	@NamedQuery(name="SegUsuarioEntity.querySel", query="select new SegUsuarioEntity(obj.id, obj.cdUsuario, obj.nomUsuario, obj.senUsuario, obj.usrEmail) from SegUsuarioEntity obj where obj.idcInativo = 'N' order by obj.nomUsuario asc"),
	@NamedQuery(name="SegUsuarioEntity.querySelLookup", query="select new SegUsuarioEntity (obj.id, obj.nomUsuario) from SegUsuarioEntity obj where obj.id = ? order by obj.id asc")
})
public class SegUsuarioEntity extends SegUsuario {
 	
    /*
     * Construtor padro
     */
    public SegUsuarioEntity() {
    }
	public SegUsuarioEntity(Long id, String nomUsuario) {
		this.setId(id);
		this.setNomUsuario(nomUsuario);
	}
	@Override
	public String toString() {
		return getNomUsuario();
	}

	public SegUsuarioEntity(Long id, Long cdUsuario, String nomUsuario, String senUsuario, String usrEmail) {
		setId(id);
		setCdUsuario(cdUsuario);
		setNomUsuario(nomUsuario);
		setSenUsuario(senUsuario);
		setUsrEmail(usrEmail);
	}
}
