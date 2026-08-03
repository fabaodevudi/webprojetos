package br.com.prova.webprojetos.entidade.projeto;

public enum StatusProjeto {
    EM_ANALISE,
    INICIADO,
    ENCERRADO;

    public boolean podeIrPara(StatusProjeto novoStatus) {
        if (this == EM_ANALISE && novoStatus == INICIADO) return true;
        if (this == INICIADO && novoStatus == ENCERRADO) return true;
        return false;
    }
}
