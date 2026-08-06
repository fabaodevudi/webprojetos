package br.com.prova.webprojetos.comuns;

public class ArgumentoNulo {
	
	//Constante da java.sql.types
	private int type;
	
	public ArgumentoNulo(int type){
		setType(type);
	}
	public void setType(int type) {
		this.type = type;
	}

	public int getType() {
		return type;
	}
	
}