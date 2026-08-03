// jCompany 3.0 : Arquivo Javascript específico da aplicação.
// É inserido e disponibilizado em todas as páginas

function geraRelatorio(var avalia){
	avaliar = avalia
	var linkRelatorioGeracao = document.getElementById('corpo:formulario:relatorioGeracao').value;
	document.getElementById('corpo:formulario:relatorioGeracao').value = '';
	if (linkRelatorioGeracao!='') {
		janela(linkRelatorioGeracao,"1024","728","","","","0","0");
	}
}