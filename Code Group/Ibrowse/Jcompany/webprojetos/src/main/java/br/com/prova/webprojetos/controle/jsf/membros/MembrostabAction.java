package br.com.prova.webprojetos.controle.jsf.membros;

import java.util.ArrayList;
import java.util.List;

import br.com.prova.webprojetos.controle.jsf.AppAction;
import br.com.prova.webprojetos.entidade.membro.MembroEntity;
import com.powerlogic.jcompany.comuns.PlcBaseVO;
import com.powerlogic.jcompany.comuns.PlcException;

public class MembrostabAction extends AppAction {
    private static final long serialVersionUID = 1L;

    @Override
    public String abre() throws PlcException {
        return pesquisa();
    }

    @Override
    public String novo() throws PlcException {
        adicionaLinhaEmBranco();

        return "mesmaPagina";
    }

    public String adicionaLinha() throws PlcException {
        adicionaLinhaEmBranco();

        return "mesmaPagina";
    }

    @Override
    protected String pesquisaApos() throws PlcException {
        sincronizaItensAnteriores();

        return super.pesquisaApos();
    }

    @Override
    protected String novoApos() throws PlcException {
        adicionaLinhaEmBranco();

        return super.novoApos();
    }

    @Override
    protected String tabularNovoApos() throws PlcException {
        adicionaLinhaEmBranco();

        return super.tabularNovoApos();
    }

    private void adicionaLinhaEmBranco() throws PlcException {
        List<PlcBaseVO> itens = logicaItensPlc.getItensPlc();

        if (itens == null) {
            itens = new ArrayList<PlcBaseVO>();
            logicaItensPlc.setItensPlc(itens);
        }

        sincronizaItensAnteriores();
        itens.add(new MembroEntity());
    }

    @SuppressWarnings("unchecked")
    private void sincronizaItensAnteriores() throws PlcException {
        List<PlcBaseVO> itens = logicaItensPlc.getItensPlc();

        if (itens == null || logicaItensAnteriorPlc == null) {
            return;
        }

        try {
            logicaItensAnteriorPlc.setItensPlc((List<PlcBaseVO>) voHelperPlc.clone(itens));
        } catch (Exception e) {
            throw new PlcException("Falha ao sincronizar estado anterior do cadastro tabular de membros.", e);
        }
    }
}
