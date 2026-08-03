package br.com.prova.webprojetos.servico.projeto;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;

/**
 * Objeto de valor imutável para cálculo de risco.
 * Date é mutável: cópias defensivas no construtor e nos getters garantem imutabilidade real.
 */
public final class DadosRiscoProjeto {

    private final BigDecimal orcamentoTotal;
    private final Date dataInicio;
    private final Date previsaoTermino;

    public DadosRiscoProjeto(BigDecimal orcamentoTotal, Date dataInicio, Date previsaoTermino) {
        this.orcamentoTotal  = orcamentoTotal;
        this.dataInicio      = copiar(dataInicio);
        this.previsaoTermino = copiar(previsaoTermino);
    }

    public BigDecimal getOrcamentoTotal()  { return orcamentoTotal; }
    public Date       getDataInicio()      { return copiar(dataInicio); }
    public Date       getPrevisaoTermino() { return copiar(previsaoTermino); }

    /**
     * Retorna true se a previsão de término ultrapassa a data de início
     * acrescida de limiteMeses meses.
     *
     * Implementação: Calendar.add(MONTH, limiteMeses) + after().
     * Garante exatidão nos limites: 31/01 + 3 meses = 30/04 (não 01/05).
     *
     * Exemplo: início=31/01, fim=01/05, limite=3 → 31/01+3m=30/04 → 01/05.after(30/04)=true → ultrapassou.
     * Exemplo: início=31/01, fim=01/04, limite=3 → 31/01+3m=30/04 → 01/04.after(30/04)=false → não ultrapassou.
     */
    public boolean prazoUltrapassaMeses(int limiteMeses) {
        Calendar dataLimite = Calendar.getInstance();
        dataLimite.setTime(dataInicio);
        normalizar(dataLimite);
        dataLimite.add(Calendar.MONTH, limiteMeses);

        Calendar previsaoTerminoCal = Calendar.getInstance();
        previsaoTerminoCal.setTime(previsaoTermino);
        normalizar(previsaoTerminoCal);

        return previsaoTerminoCal.after(dataLimite);
    }

    private static void normalizar(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private static Date copiar(Date data) {
        return data == null ? null : new Date(data.getTime());
    }
}
