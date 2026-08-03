package br.com.prova.webprojetos.controle;

import br.com.prova.webprojetos.entidade.projeto.ProjetoEntity;
import com.powerlogic.jcompany.controle.PlcBaseControle;
import com.powerlogic.jcompany.controle.anotacoes.SPlcControle;
import com.powerlogic.jcompany.controle.anotacoes.QPlcControleNome;
import com.powerlogic.jcompany.config.agregacao.PlcConfigAgregacao;
import com.powerlogic.jcompany.config.agregacao.PlcConfigDetalhe;
import br.com.prova.webprojetos.entidade.projeto.ProjetoMembro;

@SPlcControle
@QPlcControleNome("projeto")
@PlcConfigAgregacao(
    entidade = ProjetoEntity.class,
    detalhes = { @PlcConfigDetalhe(clazz = ProjetoMembro.class, collectionName = "membros", numLinhasNovas = 1) }
)
public class ProjetoControle extends PlcBaseControle {

}
