-- MUDANÇA: Registros legados com RISCO NAO_AVALIADO
-- Deleta registros puramente técnicos
DELETE FROM PROJETO WHERE TP_RISCO = 'NAO_AVALIADO';
