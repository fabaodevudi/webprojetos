-- MIGRACAO: Registros legados com risco NAO_AVALIADO
-- O enum RiscoProjeto nao aceita mais NAO_AVALIADO. Em vez de apagar dados,
-- recalcula o risco com a mesma regra usada pela CalculadoraRiscoProjeto.
UPDATE DB_CONTABILIDADE.PROJETO
   SET TP_RISCO =
       CASE
           WHEN VR_ORCAMENTO_TOTAL > 500000
                OR DT_PREVISAO_TERMINO > ADD_MONTHS(DT_INICIO, 6)
               THEN 'ALTO'
           WHEN VR_ORCAMENTO_TOTAL > 100000
                OR DT_PREVISAO_TERMINO > ADD_MONTHS(DT_INICIO, 3)
               THEN 'MEDIO'
           ELSE 'BAIXO'
       END,
       DT_ULT_ALTER = SYSDATE,
       DS_USU_ALTER = 'migracao'
 WHERE TP_RISCO = 'NAO_AVALIADO';

COMMIT;
