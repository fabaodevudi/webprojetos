package br.com.prova.persistencia.hibernate;

import org.hibernate.Query;
import org.hibernate.Session;

import br.com.prova.webprojetos.entidade.postgre.SegUsuarioEntity;

import com.powerlogic.jcompany.comuns.PlcException;

public class SegUsuarioDAO extends AppBaseDAO {
	
	public SegUsuarioEntity recuperaSegUsuarioPorLogin(String login) throws PlcException{
		try {
			final Session session = getSession();

			StringBuilder sql = new StringBuilder();
			sql.append("select new SegUsuarioEntity(obj.id, ")
			   .append("                            obj.nomUsuario) ")
			   .append("       				   from SegUsuarioEntity obj ")
			   .append("							where obj.usrLogin 	 = :login ")
			   .append("							  and obj.idcInativo = 'N' ");
			
			final Query query = session.createQuery(sql.toString());
			query.setParameter("login", login);

			SegUsuarioEntity segUsuario = (SegUsuarioEntity) query.uniqueResult();
			
			return segUsuario;

			
		} catch (final Exception e) {
			throw new PlcException("jcompany.erro.generico", new Object[] {
					"recuperaSegUsuarioPorLogin", e }, e, log);
		}
	}

}
