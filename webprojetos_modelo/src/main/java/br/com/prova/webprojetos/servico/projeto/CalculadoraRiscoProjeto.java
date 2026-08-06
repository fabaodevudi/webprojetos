package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import br.com.prova.webprojetos.entidade.projeto.RiscoProjeto;

/**
 * Calcula o risco de um projeto com base em orçamento e prazo.
 * Sem dependência de JPA, JSF ou jCompany — instanciável diretamente nos testes.
 *
 * Regras:
 *   ALTO:  orcamento > 500k OU prazo > 6 meses (avaliado primeiro)
 *   MEDIO: orcamento > 100k OU prazo > 3 meses
 *   BAIXO: demais casos
 */
public final class CalculadoraRiscoProjeto {

    private static final BigDecimal LIMITE_ORCAMENTO_BAIXO = new BigDecimal("100000");
    private static final BigDecimal LIMITE_ORCAMENTO_MEDIO = new BigDecimal("500000");
    private static final int        LIMITE_MESES_BAIXO     = 3;
    private static final int        LIMITE_MESES_MEDIO     = 6;

    public RiscoProjeto calcular(DadosRiscoProjeto dados) {
        validar(dados);
        if (ehAltoRisco(dados))  return RiscoProjeto.ALTO;
        if (ehMedioRisco(dados)) return RiscoProjeto.MEDIO;
        return RiscoProjeto.BAIXO;
    }

    private boolean ehAltoRisco(DadosRiscoProjeto dados) {
        return dados.getOrcamentoTotal().compareTo(LIMITE_ORCAMENTO_MEDIO) > 0
            || dados.prazoUltrapassaMeses(LIMITE_MESES_MEDIO);
    }

    private boolean ehMedioRisco(DadosRiscoProjeto dados) {
        return dados.getOrcamentoTotal().compareTo(LIMITE_ORCAMENTO_BAIXO) > 0
            || dados.prazoUltrapassaMeses(LIMITE_MESES_BAIXO);
    }

    private void validar(DadosRiscoProjeto dados) {
        if (dados == null || dados.getOrcamentoTotal() == null
                || dados.getDataInicio() == null || dados.getPrevisaoTermino() == null) {
            throw new IllegalArgumentException(
                "Orçamento, data de início e previsão de término são obrigatórios.");
        }
        if (dados.getOrcamentoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O orçamento total deve ser positivo.");
        }
        if (dados.getPrevisaoTermino().before(dados.getDataInicio())) {
            throw new IllegalArgumentException(
                "A previsão de término não pode ser anterior à data de início.");
        }
    }
}
