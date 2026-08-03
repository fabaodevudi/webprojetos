package br.com.prova.webprojetos.controle;

import javax.inject.Inject;

import br.com.prova.webprojetos.facade.IAppFacade;
import com.powerlogic.jcompany.controle.PlcBaseControle;
import com.powerlogic.jcompany.controle.anotacoes.SPlcControle;
import com.powerlogic.jcompany.controle.anotacoes.QPlcControleNome;

@SPlcControle
@QPlcControleNome("portfolio")
public class PortfolioControle extends PlcBaseControle {

    @Inject
    private IAppFacade appFacade;

    public void setAppFacade(IAppFacade appFacade) {
        this.appFacade = appFacade;
    }

    @Override
    public Object recuperaColecao() throws Exception {
        return appFacade.recuperarPortfolio();
    }
}
