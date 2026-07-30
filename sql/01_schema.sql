-- ============================================================================
-- Schema do ERP Simplificado
-- Executado automaticamente pelo container PostgreSQL na primeira subida
-- (montado em /docker-entrypoint-initdb.d/ - ver docker-compose.yml).
-- ============================================================================

CREATE TABLE IF NOT EXISTS cliente (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(150) NOT NULL,
    cpf_cnpj        VARCHAR(14) NOT NULL,
    telefone        VARCHAR(20),
    email           VARCHAR(150) NOT NULL,
    endereco        VARCHAR(200),
    cidade          VARCHAR(100),
    estado          VARCHAR(2),
    cep             VARCHAR(9),
    status          VARCHAR(20) NOT NULL DEFAULT 'ATIVO',
    data_cadastro   TIMESTAMP NOT NULL DEFAULT NOW(),
    versao          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_cliente_cpf_cnpj UNIQUE (cpf_cnpj)
);

CREATE TABLE IF NOT EXISTS cliente_historico (
    id                      BIGSERIAL PRIMARY KEY,
    cliente_id              BIGINT NOT NULL,
    operacao                VARCHAR(20) NOT NULL,
    usuario_responsavel     VARCHAR(150),
    data_hora               TIMESTAMP NOT NULL DEFAULT NOW(),
    detalhes                TEXT
);

CREATE TABLE IF NOT EXISTS produto (
    id              BIGSERIAL PRIMARY KEY,
    codigo          VARCHAR(50) NOT NULL,
    descricao       VARCHAR(200) NOT NULL,
    categoria       VARCHAR(100),
    preco           NUMERIC(12,2) NOT NULL,
    quantidade      INTEGER NOT NULL DEFAULT 0,
    estoque_minimo  INTEGER NOT NULL DEFAULT 0,
    fornecedor      VARCHAR(150),
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    imagem_path     VARCHAR(300),
    versao          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_produto_codigo UNIQUE (codigo),
    CONSTRAINT ck_produto_preco_positivo CHECK (preco > 0)
);

CREATE TABLE IF NOT EXISTS pedido (
    numero          BIGSERIAL PRIMARY KEY,
    cliente_id      BIGINT NOT NULL REFERENCES cliente(id),
    data            TIMESTAMP NOT NULL DEFAULT NOW(),
    status          VARCHAR(20) NOT NULL DEFAULT 'ABERTO',
    valor_total     NUMERIC(12,2) NOT NULL DEFAULT 0,
    versao          BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS item_pedido (
    id              BIGSERIAL PRIMARY KEY,
    pedido_numero   BIGINT NOT NULL REFERENCES pedido(numero) ON DELETE CASCADE,
    produto_id      BIGINT NOT NULL REFERENCES produto(id),
    quantidade      INTEGER NOT NULL,
    valor_unitario  NUMERIC(12,2) NOT NULL,
    desconto        NUMERIC(12,2) NOT NULL DEFAULT 0,
    subtotal        NUMERIC(12,2) NOT NULL
);

CREATE TABLE IF NOT EXISTS financeiro (
    id              BIGSERIAL PRIMARY KEY,
    tipo            VARCHAR(20) NOT NULL,
    cliente_id      BIGINT REFERENCES cliente(id),
    pedido_numero   BIGINT REFERENCES pedido(numero),
    fornecedor      VARCHAR(150),
    valor           NUMERIC(12,2) NOT NULL,
    vencimento      DATE NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    data_lancamento TIMESTAMP NOT NULL DEFAULT NOW(),
    data_pagamento  TIMESTAMP,
    versao          BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS usuario (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(150) NOT NULL,
    login           VARCHAR(150) NOT NULL,
    senha_hash      VARCHAR(200) NOT NULL,
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_usuario_login UNIQUE (login)
);

CREATE TABLE IF NOT EXISTS permissao (
    id      BIGSERIAL PRIMARY KEY,
    nome    VARCHAR(30) NOT NULL,
    CONSTRAINT uk_permissao_nome UNIQUE (nome)
);

CREATE TABLE IF NOT EXISTS usuario_permissao (
    usuario_id      BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    permissao_id    BIGINT NOT NULL REFERENCES permissao(id) ON DELETE CASCADE,
    PRIMARY KEY (usuario_id, permissao_id)
);

-- Indices de apoio a consultas e relatorios
CREATE INDEX IF NOT EXISTS idx_cliente_nome ON cliente (nome);
CREATE INDEX IF NOT EXISTS idx_cliente_historico_cliente ON cliente_historico (cliente_id);
CREATE INDEX IF NOT EXISTS idx_produto_categoria ON produto (categoria);
CREATE INDEX IF NOT EXISTS idx_pedido_cliente ON pedido (cliente_id);
CREATE INDEX IF NOT EXISTS idx_pedido_status_data ON pedido (status, data);
CREATE INDEX IF NOT EXISTS idx_item_pedido_pedido ON item_pedido (pedido_numero);
CREATE INDEX IF NOT EXISTS idx_item_pedido_produto ON item_pedido (produto_id);
CREATE INDEX IF NOT EXISTS idx_financeiro_tipo_status ON financeiro (tipo, status);
CREATE INDEX IF NOT EXISTS idx_financeiro_pagamento ON financeiro (data_pagamento);

-- ============================================================================
-- Dados iniciais (seed): perfis e usuarios de demonstracao
-- Senhas (texto puro apenas aqui, para uso em ambiente de teste/demo):
--   admin      / admin123       -> perfil ADMINISTRADOR
--   vendedor   / vendedor123    -> perfil VENDEDOR
--   financeiro / financeiro123  -> perfil FINANCEIRO
-- Os hashes abaixo foram gerados com o mesmo algoritmo de
-- br.com.erp.api.util.PasswordUtil (PBKDF2WithHmacSHA256, 120000 iteracoes).
-- TROQUE ESSAS SENHAS antes de usar em producao.
-- ============================================================================

INSERT INTO permissao (nome) VALUES ('ADMINISTRADOR') ON CONFLICT (nome) DO NOTHING;
INSERT INTO permissao (nome) VALUES ('VENDEDOR') ON CONFLICT (nome) DO NOTHING;
INSERT INTO permissao (nome) VALUES ('FINANCEIRO') ON CONFLICT (nome) DO NOTHING;

INSERT INTO usuario (nome, login, senha_hash, ativo)
VALUES ('Administrador', 'admin', '120000:66trzTw24morNzZsT/i3Zw==:nW5slUXY9Y4aDlQaRL0L7wwhfS0AGQD6gMn/IBB1DxU=', TRUE)
ON CONFLICT (login) DO NOTHING;

INSERT INTO usuario (nome, login, senha_hash, ativo)
VALUES ('Vendedor Demo', 'vendedor', '120000:qt1+X4PljW+lPaN33cmYpg==:i3Vf6aDZyXbaEQWhWQawHxiJoBpl1pVe6Tx/eu5o3MM=', TRUE)
ON CONFLICT (login) DO NOTHING;

INSERT INTO usuario (nome, login, senha_hash, ativo)
VALUES ('Financeiro Demo', 'financeiro', '120000:1sK4FFBxEs4cME2wbYbBZA==:scqpIcKVjwgO2PLSEgap7X3Drl39siPwCd7cynGvVaE=', TRUE)
ON CONFLICT (login) DO NOTHING;

INSERT INTO usuario_permissao (usuario_id, permissao_id)
SELECT u.id, p.id FROM usuario u, permissao p WHERE u.login = 'admin' AND p.nome = 'ADMINISTRADOR'
ON CONFLICT DO NOTHING;

INSERT INTO usuario_permissao (usuario_id, permissao_id)
SELECT u.id, p.id FROM usuario u, permissao p WHERE u.login = 'vendedor' AND p.nome = 'VENDEDOR'
ON CONFLICT DO NOTHING;

INSERT INTO usuario_permissao (usuario_id, permissao_id)
SELECT u.id, p.id FROM usuario u, permissao p WHERE u.login = 'financeiro' AND p.nome = 'FINANCEIRO'
ON CONFLICT DO NOTHING;
