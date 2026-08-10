package br.com.prova.persistencia.hibernate.projeto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.hibernate.Query;
import org.hibernate.Session;
import org.junit.Test;

import br.com.prova.webprojetos.entidade.projeto.StatusProjeto;
import com.powerlogic.jcompany.comuns.PlcException;

public class ProjetoDAOTest {

    @Test
    public void deveContarProjetosAtivosExcluindoEncerradosCanceladosEProjetoAtual() throws Exception {
        CapturaConsulta captura = new CapturaConsulta(Long.valueOf(2L));
        ProjetoDAO dao = new ProjetoDAOFake(captura.session());

        long total = dao.contaProjetosAtivosPorMembro(Long.valueOf(10L), Long.valueOf(99L));

        assertEquals(2L, total);
        assertTrue(captura.hql.contains("count(distinct pm.projeto.id)"));
        assertTrue(captura.hql.contains("pm.membro.id = :idMembro"));
        assertTrue(captura.hql.contains("pm.projeto.status <> :encerrado"));
        assertTrue(captura.hql.contains("pm.projeto.status <> :cancelado"));
        assertTrue(captura.hql.contains("pm.projeto.id <> :projetoIdAtual"));
        assertEquals(Long.valueOf(10L), captura.parametros.get("idMembro"));
        assertSame(StatusProjeto.ENCERRADO, captura.parametros.get("encerrado"));
        assertSame(StatusProjeto.CANCELADO, captura.parametros.get("cancelado"));
        assertEquals(Long.valueOf(99L), captura.parametros.get("projetoIdAtual"));
    }

    @Test
    public void naoDeveAdicionarFiltroDeProjetoAtualQuandoIdNaoForInformado() throws Exception {
        CapturaConsulta captura = new CapturaConsulta(null);
        ProjetoDAO dao = new ProjetoDAOFake(captura.session());

        long total = dao.contaProjetosAtivosPorMembro(Long.valueOf(10L), null);

        assertEquals(0L, total);
        assertFalse(captura.hql.contains("pm.projeto.id <> :projetoIdAtual"));
        assertFalse(captura.parametros.containsKey("projetoIdAtual"));
    }

    private static class ProjetoDAOFake extends ProjetoDAO {
        private static final long serialVersionUID = 1L;
        private final Session session;

        ProjetoDAOFake(Session session) {
            this.session = session;
        }

        @Override
        protected Session getSession() throws PlcException {
            return session;
        }
    }

    private static class CapturaConsulta {
        private final Map<String, Object> parametros = new HashMap<String, Object>();
        private final Long resultado;
        private String hql;

        CapturaConsulta(Long resultado) {
            this.resultado = resultado;
        }

        Session session() {
            return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class[] { Session.class },
                new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if ("createQuery".equals(method.getName())) {
                            hql = (String) args[0];
                            return query();
                        }
                        return valorPadrao(method.getReturnType());
                    }
                });
        }

        Query query() {
            return (Query) Proxy.newProxyInstance(
                Query.class.getClassLoader(),
                new Class[] { Query.class },
                new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if ("setParameter".equals(method.getName()) && args.length >= 2 && args[0] instanceof String) {
                            parametros.put((String) args[0], args[1]);
                            return proxy;
                        }
                        if ("uniqueResult".equals(method.getName())) {
                            return resultado;
                        }
                        return valorPadrao(method.getReturnType());
                    }
                });
        }
    }

    private static Object valorPadrao(Class<?> tipo) {
        if (!tipo.isPrimitive()) return null;
        if (Boolean.TYPE.equals(tipo)) return Boolean.FALSE;
        if (Character.TYPE.equals(tipo)) return Character.valueOf('\0');
        if (Byte.TYPE.equals(tipo)) return Byte.valueOf((byte) 0);
        if (Short.TYPE.equals(tipo)) return Short.valueOf((short) 0);
        if (Integer.TYPE.equals(tipo)) return Integer.valueOf(0);
        if (Long.TYPE.equals(tipo)) return Long.valueOf(0L);
        if (Float.TYPE.equals(tipo)) return Float.valueOf(0F);
        if (Double.TYPE.equals(tipo)) return Double.valueOf(0D);
        return null;
    }
}
