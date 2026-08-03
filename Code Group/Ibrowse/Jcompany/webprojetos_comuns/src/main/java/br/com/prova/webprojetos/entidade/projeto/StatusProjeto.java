package br.com.prova.webprojetos.entidade.projeto;

public enum StatusProjeto {
    EM_ANALISE("Em Análise"),
    ANALISE_REALIZADA("Análise Realizada"),
    ANALISE_APROVADA("Análise Aprovada"),
    INICIADO("Iniciado"),
    PLANEJADO("Planejado"),
    EM_ANDAMENTO("Em Andamento"),
    ENCERRADO("Encerrado"),
    CANCELADO("Cancelado");

    private final String descricao;
    StatusProjeto(String descricao) { this.descricao = descricao; }
    public String getDescricao() { return this.descricao; }

    /**
     * @return true se a transição para novoStatus for permitida partindo do status atual.
     */
    public boolean podeMudarPara(StatusProjeto novoStatus) {
        if (novoStatus == null) return false;
        
        // Pode mudar para o mesmo status (noop)
        if (this == novoStatus) return true;
        
        // Estados terminais não podem mudar
        if (this == ENCERRADO || this == CANCELADO) return false;
        
        // Qualquer estado não terminal pode ser cancelado
        if (novoStatus == CANCELADO) return true;
        
        switch (this) {
            case EM_ANALISE:
                return novoStatus == ANALISE_REALIZADA;
            case ANALISE_REALIZADA:
                return novoStatus == ANALISE_APROVADA;
            case ANALISE_APROVADA:
                return novoStatus == INICIADO;
            case INICIADO:
                return novoStatus == PLANEJADO;
            case PLANEJADO:
                return novoStatus == EM_ANDAMENTO;
            case EM_ANDAMENTO:
                return novoStatus == ENCERRADO;
            default:
                return false;
        }
    }
}
