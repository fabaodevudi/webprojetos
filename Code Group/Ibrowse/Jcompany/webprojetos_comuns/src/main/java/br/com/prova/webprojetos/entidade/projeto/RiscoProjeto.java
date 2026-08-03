package br.com.prova.webprojetos.entidade.projeto;

public enum RiscoProjeto {
	NAO_AVALIADO("Nao avaliado"),
	BAIXO("Baixo"),
	MEDIO("Medio"),
	ALTO("Alto"),
	CRITICO("Critico");

	private final String descricao;

	RiscoProjeto(String descricao) {
		this.descricao = descricao;
	}

	public String getDescricao() {
		return descricao;
	}
}
