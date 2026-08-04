package br.com.prova.webprojetos.servico.projeto;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;

import org.junit.Before;
import org.junit.Test;

import br.com.prova.webprojetos.entidade.projeto.RiscoProjeto;

public class CalculadoraRiscoProjetoTest {

    private CalculadoraRiscoProjeto calculadora;

    @Before
    public void setup() {
        calculadora = new CalculadoraRiscoProjeto();
    }

    private Date criarData(int ano, int mes, int dia) {
        Calendar cal = Calendar.getInstance();
        cal.set(ano, mes - 1, dia, 0, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    @Test
    public void testRiscoBaixo_DentroDosLimites() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("100000.00"),
            criarData(2023, 1, 31),
            criarData(2023, 4, 30) // Exatos 3 meses ou menos dependendo do Calendar.add
        );
        assertEquals(RiscoProjeto.BAIXO, calculadora.calcular(dados));
    }

    @Test
    public void testRiscoMedio_PrazoUltrapassa3Meses() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("50000.00"),
            criarData(2023, 1, 31),
            criarData(2023, 5, 1)
        );
        assertEquals(RiscoProjeto.MEDIO, calculadora.calcular(dados));
    }

    @Test
    public void testRiscoMedio_OrcamentoAcima100k() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("100001.00"),
            criarData(2023, 1, 1),
            criarData(2023, 1, 31)
        );
        assertEquals(RiscoProjeto.MEDIO, calculadora.calcular(dados));
    }

    @Test
    public void testRiscoAlto_OrcamentoAcima500k() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("500001.00"),
            criarData(2023, 1, 1),
            criarData(2023, 1, 31)
        );
        assertEquals(RiscoProjeto.ALTO, calculadora.calcular(dados));
    }

    @Test
    public void testRiscoAlto_PrazoUltrapassa6Meses() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("50000.00"),
            criarData(2023, 1, 31),
            criarData(2023, 8, 1)
        );
        assertEquals(RiscoProjeto.ALTO, calculadora.calcular(dados));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testOrcamentoZero() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            BigDecimal.ZERO,
            criarData(2023, 1, 1),
            criarData(2023, 2, 1)
        );
        calculadora.calcular(dados);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testPrevisaoAnteriorAoInicio() {
        DadosRiscoProjeto dados = new DadosRiscoProjeto(
            new BigDecimal("50000.00"),
            criarData(2023, 2, 1),
            criarData(2023, 1, 1)
        );
        calculadora.calcular(dados);
    }
}
