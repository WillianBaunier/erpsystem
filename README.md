# ERP para Pequenas Empresas

API REST em **Java 17 + Jakarta EE 8** (namespace `javax.*`, compatível com **WildFly 26**),
cobrindo o ciclo completo de vendas: clientes, produtos, pedidos e financeiro.

> Sem Spring Framework. Stack: JAX-RS (RESTEasy), CDI (Weld), JPA/Hibernate, Bean Validation,
> tudo provido pelo próprio WildFly 26.

## Como executar

```bash
cp .env.example .env
# edite o .env com senhas/segredos reais

docker compose up --build
```

A API fica em `http://localhost/api/...`. Documentação OpenAPI (SmallRye, embutido no WildFly):
`http://localhost/openapi`.

### Usuários de demonstração (criados pelo `sql/01_schema.sql`)

| Login | Senha | Perfil |
|---|---|---|
| `admin` | `admin123` | ADMINISTRADOR |
| `vendedor` | `vendedor123` | VENDEDOR |
| `financeiro` | `financeiro123` | FINANCEIRO |

**Troque essas senhas antes de qualquer uso real.**

### Login

```bash
curl -X POST http://localhost/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","senha":"admin123"}'
```

Retorna um token JWT (`Bearer`) a ser enviado em `Authorization: Bearer <token>` nas demais chamadas.

## Arquitetura em camadas

```
controller (Resource)  ->  service  ->  repository (DAO)  ->  PostgreSQL
        |                     |               |
       dto                 mapper          entity
```

- **entity**: `Cliente`, `HistoricoAlteracaoCliente` (auditoria), `Produto`, `Pedido`, `ItemPedido`,
  `Financeiro` (contas a receber/pagar unificadas), `Usuario`, `Permissao`.
- **repository**: acesso a dados via JPQL, com paginação e filtros.
- **service**: regras de negócio (CPF único, cliente inativo não pode comprar, estoque, ciclo do pedido).
- **controller**: endpoints REST, com `@RolesAllowed` por perfil.
- **security/filter**: `JwtUtil` (emissão/validação de token), `AutenticacaoFilter` (401),
  `AutorizacaoFilter` (403, checa `@RolesAllowed`), `CorsFilter`, `SecurityHeadersFilter`, `LogFilter`.
- **exception**: mappers dedicados (400/401/403/404/409/422/500), nunca stacktrace ao cliente.

## Módulos e regras implementadas

**Clientes**: cadastro, alteração, exclusão lógica (`status=INATIVO`), consulta por ID/nome
(paginado), listagem paginada, histórico de alterações (auditoria em `cliente_historico`).
CPF/CNPJ único, e-mail validado (Bean Validation), cliente inativo não pode fazer pedidos.

**Produtos**: cadastro, edição, consulta, entrada/saída manual de estoque, baixa automática por
venda (ao finalizar pedido). Preço > 0 (Bean Validation), aviso de estoque baixo (`estoqueBaixo`
no DTO), impedimento de venda sem estoque suficiente.

**Pedidos**: criar (cliente deve estar ativo), adicionar/remover itens (só com pedido `ABERTO`),
cancelar (só `ABERTO`), finalizar (baixa de estoque → geração do lançamento financeiro → status
`FINALIZADO`), consulta paginada.

**Financeiro**: contas a receber (geradas automaticamente ao finalizar pedido) e contas a pagar
(cadastro manual), baixa/pagamento (`POST /financeiro/{id}/pagar`). O fluxo de caixa é obtido por
agregação sobre a própria tabela `financeiro` filtrando por `status = PAGO`, sem tabela adicional.

**Relatórios**: produtos vendidos, top clientes, faturamento, fluxo de caixa, produtos sem
estoque — todos como JSON, com exportação em **Excel** e **PDF** para os principais (diferenciais,
via Apache POI e Apache PDFBox).

**Segurança**: login com JWT (HS256, implementação própria sem dependência externa), perfis
`ADMINISTRADOR`, `VENDEDOR`, `FINANCEIRO` aplicados via `@RolesAllowed` em cada endpoint.

**Diferenciais implementados**: auditoria (histórico de cliente), logs de acesso, paginação e
filtros em todos os módulos, upload de imagem de produto (binário bruto, sem dependência extra
de multipart), exportação de relatórios em PDF/Excel.

## Testes

`src/test/java` contém testes JUnit 5 + Mockito cobrindo as regras críticas:
- `ClienteServiceTest`: CPF duplicado, exclusão lógica, cliente inativo.
- `ProdutoServiceTest`: estoque insuficiente, entrada/saída, estoque baixo.
- `PedidoServiceTest`: cliente inativo, item sem estoque, ciclo completo de finalização.
- `PasswordUtilTest`: hashing e verificação de senha.

Rodar localmente: `mvn test`.

## Estrutura de pastas

```
src/main/java/br/com/erp/api/
├── config/       (AppSettings, ApplicationConfig)
├── controller/   (Auth, Cliente, Produto, Pedido, Financeiro, Relatorio)
├── dto/
├── entity/
├── repository/
├── service/
├── security/     (JwtUtil, JwtSecurityContext)
├── filter/       (Autenticacao, Autorizacao, Cors, SecurityHeaders, Log)
├── exception/
├── util/         (PasswordUtil, ExportadorRelatorioUtil)
└── mapper/
```

## Observações importantes

- O prazo de vencimento da conta a receber gerada ao finalizar um pedido é configurável
  (`FINANCEIRO_PRAZO_RECEBIMENTO_DIAS`, padrão 30 dias).
- Upload de imagem: `POST /api/produtos/{id}/imagem?nomeArquivo=foto.png` com o binário da imagem
  no corpo (`Content-Type: image/png` etc.), sem multipart, para evitar dependência extra.
- Este projeto foi construído de forma incremental ao longo da conversa; alguns componentes
  (Dockerfile, scripts SQL, docs) foram finalizados nesta entrega. Recomenda-se rodar
  `mvn -U clean compile` localmente antes do primeiro deploy para validar o ambiente.
