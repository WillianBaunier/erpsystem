-- ============================================================================
-- Controle de acesso por modulo x operacao (RBAC), gestao de usuarios,
-- revogacao de tokens e auditoria.
--
-- Banco NOVO: executado automaticamente pelo container, depois do 01_schema.sql.
-- Banco EXISTENTE: aplicar manualmente (ver "Como migrar um banco existente" no README).
--
-- Idempotente: pode ser executado mais de uma vez. Nao remove nem sobrescreve dados,
-- e nao desfaz as permissoes que o administrador ja tiver personalizado pela interface.
-- ============================================================================

SET client_encoding = 'UTF8';

BEGIN;

-- ----------------------------------------------------------------------------
-- Perfis. A tabela "permissao" sempre guardou os PERFIS (ADMINISTRADOR, VENDEDOR,
-- FINANCEIRO); o nome foi mantido para preservar os vinculos existentes em
-- usuario_permissao. Na aplicacao ela corresponde a entidade Perfil.
-- ----------------------------------------------------------------------------
ALTER TABLE permissao ALTER COLUMN nome TYPE VARCHAR(60);
ALTER TABLE permissao ADD COLUMN IF NOT EXISTS descricao VARCHAR(200);
ALTER TABLE permissao ADD COLUMN IF NOT EXISTS sistema   BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE permissao ADD COLUMN IF NOT EXISTS versao    BIGINT  NOT NULL DEFAULT 0;

-- Perfis que acompanham o sistema: nao podem ser renomeados nem excluidos
UPDATE permissao SET sistema = TRUE
 WHERE nome IN ('ADMINISTRADOR', 'VENDEDOR', 'FINANCEIRO') AND NOT sistema;
UPDATE permissao SET descricao = 'Acesso total ao sistema'
 WHERE nome = 'ADMINISTRADOR' AND descricao IS NULL;
UPDATE permissao SET descricao = 'Clientes, pedidos e relatórios de vendas e estoque'
 WHERE nome = 'VENDEDOR' AND descricao IS NULL;
UPDATE permissao SET descricao = 'Contas a pagar e a receber e relatórios financeiros'
 WHERE nome = 'FINANCEIRO' AND descricao IS NULL;

-- ----------------------------------------------------------------------------
-- Usuarios: controle de concorrencia e invalidacao de tokens
-- ----------------------------------------------------------------------------
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS versao        BIGINT  NOT NULL DEFAULT 0;
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS versao_token  INTEGER NOT NULL DEFAULT 0;
-- fica nula nos usuarios anteriores a este script, cuja data de cadastro nao e conhecida
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS data_cadastro TIMESTAMP;

-- ----------------------------------------------------------------------------
-- Produtos: versao dos dados cadastrais, que nao muda com vendas e movimentacoes de estoque
-- ----------------------------------------------------------------------------
ALTER TABLE produto ADD COLUMN IF NOT EXISTS versao_cadastro BIGINT NOT NULL DEFAULT 0;

-- ----------------------------------------------------------------------------
-- Permissoes (modulo x operacao) concedidas a perfis e diretamente a usuarios.
-- A carga inicial de VENDEDOR e FINANCEIRO (equivalente ao acesso que ja tinham)
-- so acontece quando a tabela e criada, para nao desfazer ajustes posteriores.
-- ----------------------------------------------------------------------------
DO $$
BEGIN
    IF to_regclass('perfil_operacao') IS NULL THEN
        CREATE TABLE perfil_operacao (
            permissao_id BIGINT NOT NULL REFERENCES permissao(id) ON DELETE CASCADE,
            modulo       VARCHAR(40) NOT NULL,
            operacao     VARCHAR(20) NOT NULL,
            PRIMARY KEY (permissao_id, modulo, operacao),
            CONSTRAINT ck_perfil_operacao CHECK (operacao IN ('VISUALIZAR', 'INCLUIR', 'EDITAR', 'EXCLUIR'))
        );

        INSERT INTO perfil_operacao (permissao_id, modulo, operacao)
        SELECT p.id, c.modulo, c.operacao
          FROM permissao p
          JOIN (VALUES
                ('VENDEDOR',   'CLIENTES',             'VISUALIZAR'),
                ('VENDEDOR',   'CLIENTES',             'INCLUIR'),
                ('VENDEDOR',   'CLIENTES',             'EDITAR'),
                ('VENDEDOR',   'PRODUTOS',             'VISUALIZAR'),
                ('VENDEDOR',   'PEDIDOS',              'VISUALIZAR'),
                ('VENDEDOR',   'PEDIDOS',              'INCLUIR'),
                ('VENDEDOR',   'PEDIDOS',              'EDITAR'),
                ('VENDEDOR',   'PEDIDOS',              'EXCLUIR'),
                ('VENDEDOR',   'RELATORIO_VENDAS',     'VISUALIZAR'),
                ('VENDEDOR',   'RELATORIO_ESTOQUE',    'VISUALIZAR'),
                ('FINANCEIRO', 'CLIENTES',             'VISUALIZAR'),
                ('FINANCEIRO', 'PRODUTOS',             'VISUALIZAR'),
                ('FINANCEIRO', 'PEDIDOS',              'VISUALIZAR'),
                ('FINANCEIRO', 'FINANCEIRO',           'VISUALIZAR'),
                ('FINANCEIRO', 'FINANCEIRO',           'INCLUIR'),
                ('FINANCEIRO', 'FINANCEIRO',           'EDITAR'),
                ('FINANCEIRO', 'RELATORIO_VENDAS',     'VISUALIZAR'),
                ('FINANCEIRO', 'RELATORIO_FINANCEIRO', 'VISUALIZAR')
               ) AS c (perfil, modulo, operacao) ON c.perfil = p.nome;
    END IF;
END $$;

-- ADMINISTRADOR tem sempre o catalogo completo (o perfil nao e editavel)
INSERT INTO perfil_operacao (permissao_id, modulo, operacao)
SELECT p.id, c.modulo, c.operacao
  FROM permissao p
 CROSS JOIN (VALUES
        ('DASHBOARD', 'VISUALIZAR'),
        ('CLIENTES', 'VISUALIZAR'), ('CLIENTES', 'INCLUIR'), ('CLIENTES', 'EDITAR'), ('CLIENTES', 'EXCLUIR'),
        ('PRODUTOS', 'VISUALIZAR'), ('PRODUTOS', 'INCLUIR'), ('PRODUTOS', 'EDITAR'),
        ('PEDIDOS', 'VISUALIZAR'), ('PEDIDOS', 'INCLUIR'), ('PEDIDOS', 'EDITAR'), ('PEDIDOS', 'EXCLUIR'),
        ('FINANCEIRO', 'VISUALIZAR'), ('FINANCEIRO', 'INCLUIR'), ('FINANCEIRO', 'EDITAR'),
        ('RELATORIO_VENDAS', 'VISUALIZAR'),
        ('RELATORIO_FINANCEIRO', 'VISUALIZAR'),
        ('RELATORIO_ESTOQUE', 'VISUALIZAR'),
        ('USUARIOS', 'VISUALIZAR'), ('USUARIOS', 'INCLUIR'), ('USUARIOS', 'EDITAR'), ('USUARIOS', 'EXCLUIR'),
        ('PERFIS', 'VISUALIZAR'), ('PERFIS', 'INCLUIR'), ('PERFIS', 'EDITAR'), ('PERFIS', 'EXCLUIR'),
        ('AUDITORIA', 'VISUALIZAR')
       ) AS c (modulo, operacao)
 WHERE p.nome = 'ADMINISTRADOR'
ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS usuario_operacao (
    usuario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    modulo     VARCHAR(40) NOT NULL,
    operacao   VARCHAR(20) NOT NULL,
    PRIMARY KEY (usuario_id, modulo, operacao),
    CONSTRAINT ck_usuario_operacao CHECK (operacao IN ('VISUALIZAR', 'INCLUIR', 'EDITAR', 'EXCLUIR'))
);

-- A chave primaria comeca pelo usuario; a contagem de usuarios por perfil precisa do inverso
CREATE INDEX IF NOT EXISTS idx_usuario_permissao_perfil ON usuario_permissao (permissao_id);

-- ----------------------------------------------------------------------------
-- Tokens encerrados por logout, guardados (apenas o hash) ate expirarem
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS token_revogado (
    hash       VARCHAR(64) PRIMARY KEY,
    expira_em  TIMESTAMPTZ NOT NULL
);

-- ----------------------------------------------------------------------------
-- Auditoria. usuario_id nao e chave estrangeira de proposito: o registro precisa
-- sobreviver a qualquer alteracao no cadastro de usuarios.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auditoria (
    id             BIGSERIAL PRIMARY KEY,
    data_hora      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    usuario_id     BIGINT,
    usuario_login  VARCHAR(150),
    operacao       VARCHAR(20) NOT NULL,
    modulo         VARCHAR(40) NOT NULL,
    acao           VARCHAR(120) NOT NULL,
    recurso_id     VARCHAR(40),
    recurso        VARCHAR(200),
    resultado      VARCHAR(20) NOT NULL,
    status_http    INTEGER NOT NULL,
    metodo         VARCHAR(10) NOT NULL,
    caminho        VARCHAR(300) NOT NULL,
    ip             VARCHAR(45),
    detalhes       TEXT,
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('SUCESSO', 'FALHA', 'NEGADO'))
);

CREATE INDEX IF NOT EXISTS idx_auditoria_data ON auditoria (data_hora DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_auditoria_usuario ON auditoria (usuario_id, data_hora DESC);
CREATE INDEX IF NOT EXISTS idx_auditoria_modulo ON auditoria (modulo, data_hora DESC);

-- Registros somente leitura: o banco recusa alteracao e exclusao, venham de onde vierem
CREATE OR REPLACE FUNCTION auditoria_somente_leitura() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Registros de auditoria são somente leitura (% não permitido)', TG_OP
        USING ERRCODE = 'insufficient_privilege';
END $$;

CREATE OR REPLACE TRIGGER trg_auditoria_somente_leitura
    BEFORE UPDATE OR DELETE OR TRUNCATE ON auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION auditoria_somente_leitura();

COMMIT;
