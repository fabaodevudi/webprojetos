-- ============================================================
-- DDL PostgreSQL - webprojetos
-- ============================================================

-- Sequences
CREATE SEQUENCE IF NOT EXISTS se_membro          START 1 INCREMENT 1;
CREATE SEQUENCE IF NOT EXISTS se_projeto         START 1 INCREMENT 1;
CREATE SEQUENCE IF NOT EXISTS se_projeto_membro  START 1 INCREMENT 1;
CREATE SEQUENCE IF NOT EXISTS hibernate_sequence START 1 INCREMENT 1;

-- ============================================================
-- SEG_USUARIO (estrutura minima esperada pelo jCompany Security)
-- ============================================================
CREATE TABLE IF NOT EXISTS SEG_USUARIO (
    OID_USUARIO BIGINT       PRIMARY KEY,
    NOM_USUARIO VARCHAR(255) NOT NULL,
    USR_APELIDO VARCHAR(255) NOT NULL,
    USR_EMAIL   VARCHAR(255) NOT NULL,
    USR_LOGIN   VARCHAR(255) NOT NULL,
    SEN_USUARIO VARCHAR(60)  NOT NULL,
    NR_CPF      VARCHAR(20)  NOT NULL,
    CD_USUARIO  BIGINT       NOT NULL,
    IDC_INATIVO INTEGER      NOT NULL
);

-- ============================================================
-- MEMBRO (espelho local da API externa)
-- ============================================================
CREATE TABLE IF NOT EXISTS MEMBRO (
    OID_MEMBRO    BIGINT       PRIMARY KEY DEFAULT nextval('se_membro'),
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_membro_id_externo ON MEMBRO (ID_EXTERNO) WHERE ID_EXTERNO IS NOT NULL;

-- ============================================================
-- PROJETO
-- ============================================================

CREATE TABLE IF NOT EXISTS PROJETO (
    OID_PROJETO          BIGINT        PRIMARY KEY DEFAULT nextval('se_projeto'),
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

CREATE INDEX IF NOT EXISTS ix_projeto_gerente ON PROJETO (OID_GERENTE);

-- ============================================================
-- PROJETO_MEMBRO
-- ============================================================
CREATE TABLE IF NOT EXISTS PROJETO_MEMBRO (
    OID_PROJETO_MEMBRO BIGINT      PRIMARY KEY DEFAULT nextval('se_projeto_membro'),
    OID_PROJETO        BIGINT      NOT NULL REFERENCES PROJETO(OID_PROJETO),
    OID_MEMBRO         BIGINT      NOT NULL REFERENCES MEMBRO(OID_MEMBRO),
    TP_PAPEL           VARCHAR(20) NOT NULL,
    DT_ENTRADA         TIMESTAMP,
    VS_VERSAO          INTEGER     NOT NULL DEFAULT 0,
    CONSTRAINT ck_pm_papel
        CHECK (TP_PAPEL IN ('GERENTE','ANALISTA','DESENVOLVEDOR','TESTER','STAKEHOLDER')),
    CONSTRAINT uk_projeto_membro UNIQUE (OID_PROJETO, OID_MEMBRO)
);

CREATE INDEX IF NOT EXISTS ix_projeto_membro_projeto ON PROJETO_MEMBRO (OID_PROJETO);
CREATE INDEX IF NOT EXISTS ix_projeto_membro_membro  ON PROJETO_MEMBRO (OID_MEMBRO);
