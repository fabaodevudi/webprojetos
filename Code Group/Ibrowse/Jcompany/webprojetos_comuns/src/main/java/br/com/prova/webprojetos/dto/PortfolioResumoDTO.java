package br.com.prova.webprojetos.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * DTO imutável do relatório de portfólio.
 * mediaDuracaoEncerradosEmDias: unidade DIAS (documentada no README e OpenAPI).
 * Mapas protegidos por Collections.unmodifiableMap.
 */
public final class PortfolioResumoDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Long>       quantidadePorStatus;
    private final Map<String, BigDecimal> totalOrcadoPorStatus;
    private final BigDecimal              mediaDuracaoEncerradosEmDias;
    private final long                    totalMembrosUnicosAlocados;

    public PortfolioResumoDTO(Map<String, Long> quantidadePorStatus,
                               Map<String, BigDecimal> totalOrcadoPorStatus,
                               BigDecimal mediaDuracaoEncerradosEmDias,
                               long totalMembrosUnicosAlocados) {
        this.quantidadePorStatus          = Collections.unmodifiableMap(
            new HashMap<String, Long>(quantidadePorStatus));
        this.totalOrcadoPorStatus         = Collections.unmodifiableMap(
            new HashMap<String, BigDecimal>(totalOrcadoPorStatus));
        this.mediaDuracaoEncerradosEmDias = mediaDuracaoEncerradosEmDias;
        this.totalMembrosUnicosAlocados   = totalMembrosUnicosAlocados;
    }

    public Map<String, Long>       getQuantidadePorStatus()          { return quantidadePorStatus; }
    public Map<String, BigDecimal> getTotalOrcadoPorStatus()         { return totalOrcadoPorStatus; }
    public BigDecimal              getMediaDuracaoEncerradosEmDias() { return mediaDuracaoEncerradosEmDias; }
    public long                    getTotalMembrosUnicosAlocados()   { return totalMembrosUnicosAlocados; }
}
