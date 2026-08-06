package br.com.prova.webprojetos.comuns.helper;

import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Logger;

import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcException;

public class AppVOHelper {
	
	private static AppVOHelper INSTANCE = new AppVOHelper();

    private AppVOHelper() {
    }

    /**
     * @since jCompany 2.5.3
     *      
     */
    public static AppVOHelper getInstance() {
        return INSTANCE;
    }

    protected static Logger log = Logger.getLogger(AppVOHelper.class);



    /**
     * @since jCompany 3.0
     * Recebe um Vo e uma contendo uma lista de VOs anteriormente existentes e,
     * baseados em seu OID, verifica se  operao de I-nclusao, A-lteracao ou
     * E-xclusa.
     *
     * @param voAtual
     *            Vo a ser verificado
     * @param listAnt
     *            Lista de VOs anteriores ou null se for incluso
     * @return A operao I,A ou E e o vo Anterior correspondente se encontrado
     *         na coleo.
     */
    @SuppressWarnings("unchecked")
	public Object[] verificaOperacaoChaveMesmaClasse(PlcBaseVO voAtual,
            List listAnt) throws PlcException {
        log.debug("######## Entrou em verificaOperacaoOID");

        String oper = "";
        boolean existeEmListaAnterior = false;
        PlcBaseVO voAntAux = null;
        PlcBaseVO voAnt = null;

        if (voAtual == null)
        	throw new PlcException("#Erro interno. O VO est nulo no momento da gravao");
        
        if ("S".equals(voAtual.getIndExcPlc())
                && voAtual.isIdentificado()) {
            log.debug("Decidiu excluir 1");
            oper = "E";
            voAnt = voAntAux;
        }

        if (listAnt != null && listAnt.size() > 0 && voAtual.isIdentificado()) {
            log.debug("Entrou para verificar se existe em lista anterior");
            Iterator i = listAnt.iterator();
            do {
                voAntAux = (PlcBaseVO) i.next();
                if (voAtual.equalsChaveNatural(voAntAux)) {
                    existeEmListaAnterior = true;
                    break;
                }
            } while (i.hasNext());
        }

        if (existeEmListaAnterior && oper.equals("E")) {
            // Exclusao
            voAnt = voAntAux;
        } else if (existeEmListaAnterior) {
            // Alteracao
            log.debug("Decidiu alterar 1");
            if (voAtual.equals(voAntAux)) {
            	oper = "";
            }else {
            	oper = "A";
            }
            voAnt = voAntAux;
        } else {
            if (oper.equals("E")) {
                // Marcou exclusao mas no h registro recuperado
                oper = "";
            } else {
                // Se chegou aqui  inclusao
                oper = "I";
            }
        }

        return new Object[] { oper, voAnt };
    }


}
