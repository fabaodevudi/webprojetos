package br.com.prova.webprojetos.entidade.projeto;

public enum StatusProjeto {
	EM_ANALISE("Em analise"),
	PLANEJADO("Planejado"),
	EM_ANDAMENTO("Em andamento"),
	SUSPENSO("Suspenso"),
	CONCLUIDO("Concluido"),
	CANCELADO("Cancelado");

	private final String descricao;

	StatusProjeto(String descricao) {
		this.descricao = descricao;
	}

	public String getDescricao() {
		return descricao;
	}
}
