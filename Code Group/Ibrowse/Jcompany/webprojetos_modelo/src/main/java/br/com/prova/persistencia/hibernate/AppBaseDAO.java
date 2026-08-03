package br.com.prova.persistencia.hibernate;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Hibernate;
import org.hibernate.Query;
import org.hibernate.Session;
import org.hibernate.transform.Transformers;

import br.com.prova.webprojetos.comuns.ArgumentoNulo;
// Import removed

import com.powerlogic.jcompany.comuns.PlcException;
import com.powerlogic.jcompany.persistencia.hibernate.PlcBaseHibernateDAO;

public class AppBaseDAO extends PlcBaseHibernateDAO {
	/**
	 * Executa a Stored Procedure passada como parmetro.
	 * 
	 * @param spNome
	 *            Nome da Stored Procedure
	 * @param argsEntrada
	 *            Map com os argumentos de entrada
	 * @param argsSaida
	 *            Map com os argumentos de saida
	 * @param argsAdicionais
	 *            Comandos adicionais a serem executados antes de chamar a
	 *            procedure
	 * @return
	 * @throws PlcException
	 */
	@SuppressWarnings("unchecked")
	public Map<Integer, Object> executaStoredProcedureSetAdicional(String spNome, Map<Integer, Object> argsEntrada, Map<Integer, Class> argsSaida, String... argsAdicionais) throws PlcException {
		Object[][] argsIn = null;
		if (argsEntrada != null && argsEntrada.size() > 0) {
			int i = 0;
			argsIn = new Object[argsEntrada.size()][2];
			for (Integer idx : argsEntrada.keySet()) {
				argsIn[i][0] = idx;
				argsIn[i++][1] = argsEntrada.get(idx);
			}
		} else {
			argsIn = new Object[][] {};
		}
		Object[][] argsOut = null;
		if (argsSaida != null && argsSaida.size() > 0) {
			int i = 0;
			argsOut = new Object[argsSaida.size()][2];
			for (Integer idx : argsSaida.keySet()) {
				argsOut[i][0] = idx;
				argsOut[i++][1] = argsSaida.get(idx);
			}
		} else {
			argsOut = new Object[][] {};
		}
		return executaStoredProcedureSetAdicional(spNome, argsIn, argsOut, argsAdicionais);
	}
	
	/**
     * Executa a Stored Procedure.
     * 
     * @author Oscar.Rocha/igor.souza
     * 
     * @param spNome Nome da Stored Procedure
     * @param argsEntrada Array com os argumentos de entrada
     * @param argsSaida Array com os argumentos de saida
     * @param argsAdicionais Comandos adicionais a serem executados antes de chamar a procedure
     * @return
     * @throws PlcException
     */
    @SuppressWarnings({ "unchecked", "deprecation" })
    private Map<Integer, Object>
    executaStoredProcedureSetAdicional(String spNome, Object[][] argsEntrada, Object[][] argsSaida, String... argsAdicionais) throws PlcException {
        try {
            Session sess = getSession();

            String params = "";
            int totalArgumentos = argsEntrada.length + argsSaida.length;
            for (int i = 0; i < (totalArgumentos); i++) {
                if (params.equals(""))
                    params += "?";
                else
                    params += ",?";
            }

            // Executa os argumentos adicionais antes de chamar a Stored Procedure
            if (argsAdicionais != null || argsAdicionais.length > 0) {
                Statement stmt = sess.connection().createStatement();
                for (String string : argsAdicionais) {
                    stmt.execute(string);
                }
                stmt.close();
                sess.flush();
            }

            CallableStatement cs = sess.connection().prepareCall("{call " + spNome + "(" + params + ")}");

            //Setando os Valores e Tipo de Argumentos de Entrada
            for (int i=0; i<argsEntrada.length; i++) {
                setObjectType(cs, ((Integer)argsEntrada[i][0]).intValue(), argsEntrada[i][1]);
            }
            //Setando os Valores e Tipo de Argumentos de Saida
            for (int i=0; i<argsSaida.length; i++) {
                registerOutputType(cs, ((Integer)argsSaida[i][0]).intValue(), (Class) argsSaida[i][1]);
            }

            //Log no console
            System.out.println("\n\n**********");
            System.out.println(" Stored Procedure "+ spNome + " chamada ");
            System.out.println("**********\n");

            cs.executeUpdate();

            //Log no console
            System.out.println("**********");
            System.out.println(" Stored Procedure "+ spNome +" executada ");
            System.out.println("**********\n\n");

            Map<Integer, Object> retorno = new HashMap<Integer, Object>();
            for (int i = 0; i < argsSaida.length; i++) {
                retorno.put(((Integer)argsSaida[i][0]), cs.getObject(((Integer)argsSaida[i][0]).intValue()));
            }
            return retorno;

        } catch (Exception e) {
            throw new PlcException("msg.erro.executa.storedprocedure", new Object[] { spNome, e.getMessage() }, e, null);
        }
    }
    
    protected void setObjectType(PreparedStatement st, int idx, Object arg) throws Exception {
		if (arg instanceof java.util.Date) {
			java.sql.Timestamp dt = new java.sql.Timestamp(((java.util.Date) arg).getTime());
			st.setTimestamp(idx, dt);
		} else if (arg instanceof Long) {
			st.setLong(idx, ((Long) arg).longValue());
		} else if (arg instanceof Integer) {
			st.setInt(idx, ((Integer) arg).intValue());
		} else if (arg instanceof ArgumentoNulo) {
			st.setNull(idx, ((ArgumentoNulo) arg).getType());
		} else {
			st.setObject(idx, arg);
		}
	}
	
	@SuppressWarnings("unchecked")
	protected void registerOutputType(CallableStatement st, int idx, Class arg) throws Exception {
		if (arg.isAssignableFrom(Date.class)) {
			st.registerOutParameter(idx, Types.DATE);
		} else if (arg.isAssignableFrom(Long.class) || arg.isAssignableFrom(Integer.class)) {
			st.registerOutParameter(idx, Types.BIGINT);
		} else if (arg.isAssignableFrom(BigDecimal.class) || arg.isAssignableFrom(Double.class)) {
			st.registerOutParameter(idx, Types.NUMERIC);
		} else {
			st.registerOutParameter(idx, Types.VARCHAR);
		}
	}
	
	/**
	 * Busca da data atual no banco de dados.
	 * @return Date, data atual.
	 * @throws PlcException Excecao que  disparada caso ocorra algum erro
	 */
	public Date fDataServidor() throws PlcException {
		try{
			SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
			
			Session session = getSession();
			String hql = "select to_char(sysdate,'dd/MM/yyyy HH24:mi:ss') from dual ";
			Query qry = session.createSQLQuery(hql);
			
			String dataAtual = (String) qry.uniqueResult();
			
			return format.parse(dataAtual);						
		}catch(Exception e){
			throw new PlcException("jcompany.erro.generico", new Object[]{"fDataServidor",e},e,log);
		}
	}
	

}

