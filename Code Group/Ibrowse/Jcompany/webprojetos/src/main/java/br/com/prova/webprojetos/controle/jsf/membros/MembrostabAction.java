package br.com.prova.webprojetos.controle.jsf.membros;

import br.com.prova.webprojetos.controle.jsf.AppAction;
import com.powerlogic.jcompany.comuns.PlcException;

public class MembrostabAction extends AppAction {
    private static final long serialVersionUID = 1L;

    @Override
    public String grava() throws PlcException {
        // Intercepta a gravação da grade tabular para a API no futuro.
        // Retorna null para não fazer o ciclo normal do Hibernate.
        return null;
    }
}
