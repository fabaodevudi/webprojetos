package br.com.prova.webprojetos.entidade.projeto;

public enum AtribuicaoMembro {
	GERENTE("Gerente"),
	ANALISTA("Analista"),
	DESENVOLVEDOR("Desenvolvedor"),
	TESTER("Tester"),
	STAKEHOLDER("Stakeholder");

	private final String descricao;

	AtribuicaoMembro(String descricao) {
		this.descricao = descricao;
	}

	public String getDescricao() {
		return descricao;
	}
}
