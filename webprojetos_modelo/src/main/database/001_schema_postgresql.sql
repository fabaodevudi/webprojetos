-- ============================================================
-- DDL PostgreSQL - webprojetos
-- ============================================================

-- Sequences
CREATE SEQUENCE SE_MEMBRO         START 1 INCREMENT 1;
CREATE SEQUENCE SE_PROJETO        START 1 INCREMENT 1;
CREATE SEQUENCE SE_PROJETO_MEMBRO START 1 INCREMENT 1;

-- ============================================================
-- MEMBRO (espelho local da API externa)
-- ============================================================
CREATE TABLE MEMBRO (
    OID_MEMBRO    BIGINT       PRIMARY KEY DEFAULT nextval('SE_MEMBRO'),
    NM_MEMBRO     VARCHAR(120) NOT NULL,
    DS_EMAIL      VARCHAR(160),
    TP_ATRIBUICAO VARCHAR(30)  NOT NULL,
    ID_ATIVO      VARCHAR(1)   NOT NULL DEFAULT 'S',
    ID_EXTERNO    BIGINT,
    VS_VERSAO     INTEGER      NOT NULL DEFAULT 0,
    DT_ULT_ALTER  TIMESTAMP    NOT NULL DEFAULT NOW(),
    DS_USU_ALTER  VARCHAR(150) NOT NULL DEFAULT '',
    CONSTRAINT ck_membro_tipo_vinculo
        CHECK (TP_ATRIBUICAO IN ('FUNCIONARIO', 'TERCEIRIZADO', 'ANALISTA', 'DESENVOLVEDOR', 'GERENTE'))
);

CREATE UNIQUE INDEX uk_membro_id_externo ON MEMBRO (ID_EXTERNO) WHERE ID_EXTERNO IS NOT NULL;

-- ============================================================
-- PROJETO
-- ============================================================

CREATE TABLE PROJETO (
    OID_PROJETO          BIGINT        PRIMARY KEY DEFAULT nextval('SE_PROJETO'),
    NM_PROJETO           VARCHAR(120)  NOT NULL,
    DS_PROJETO           VARCHAR(4000) NOT NULL,
    TP_STATUS            VARCHAR(30)   NOT NULL DEFAULT 'EM_ANALISE',
    TP_RISCO             VARCHAR(30)   NOT NULL,
    DT_INICIO            TIMESTAMP     NOT NULL,
    DT_PREVISAO_TERMINO  TIMESTAMP     NOT NULL,
    DT_REAL_TERMINO      TIMESTAMP,
    VR_ORCAMENTO_TOTAL   NUMERIC(15,2) NOT NULL,
    OID_GERENTE          BIGINT        NOT NULL REFERENCES MEMBRO(OID_MEMBRO),
    VS_VERSAO            INTEGER       NOT NULL DEFAULT 0,
    DT_ULT_ALTER         TIMESTAMP     NOT NULL DEFAULT NOW(),
    DS_USU_ALTER         VARCHAR(150)  NOT NULL DEFAULT '',
    CONSTRAINT UK_PROJETO_NOME UNIQUE (NM_PROJETO),
    CONSTRAINT ck_projeto_orcamento_positivo
        CHECK (VR_ORCAMENTO_TOTAL > 0),
    CONSTRAINT ck_projeto_datas
        CHECK (DT_PREVISAO_TERMINO >= DT_INICIO),
    CONSTRAINT ck_projeto_status
        CHECK (TP_STATUS IN ('EM_ANALISE','ANALISE_REALIZADA','ANALISE_APROVADA',
                          'INICIADO','PLANEJADO','EM_ANDAMENTO','ENCERRADO','CANCELADO')),
    CONSTRAINT ck_projeto_risco
        CHECK (TP_RISCO IN ('BAIXO','MEDIO','ALTO'))
);

CREATE INDEX ix_projeto_gerente ON PROJETO (OID_GERENTE);

-- ============================================================
-- PROJETO_MEMBRO
-- ============================================================
CREATE TABLE PROJETO_MEMBRO (
    OID_PROJETO_MEMBRO BIGINT      PRIMARY KEY DEFAULT nextval('SE_PROJETO_MEMBRO'),
    OID_PROJETO        BIGINT      NOT NULL REFERENCES PROJETO(OID_PROJETO),
    OID_MEMBRO         BIGINT      NOT NULL REFERENCES MEMBRO(OID_MEMBRO),
    TP_PAPEL           VARCHAR(20) NOT NULL,
    DT_ENTRADA         TIMESTAMP,
    VS_VERSAO          INTEGER     NOT NULL DEFAULT 0,
    CONSTRAINT ck_pm_papel
        CHECK (TP_PAPEL IN ('GERENTE','ANALISTA','DESENVOLVEDOR','TESTER','STAKEHOLDER')),
    CONSTRAINT uk_projeto_membro UNIQUE (OID_PROJETO, OID_MEMBRO)
);

CREATE INDEX ix_projeto_membro_projeto ON PROJETO_MEMBRO (OID_PROJETO);
CREATE INDEX ix_projeto_membro_membro  ON PROJETO_MEMBRO (OID_MEMBRO);
