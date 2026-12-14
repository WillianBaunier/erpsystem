# ERP para Pequenas Empresas

API REST em **Java 17 + Jakarta EE 8** (namespace `javax.*`, compatível com **WildFly 26**),
cobrindo o ciclo completo de vendas: clientes, produtos, pedidos e financeiro. Acompanha uma
**interface web administrativa** (React + TypeScript, pasta `frontend/`) com dashboard, usuários,
perfis e permissões, auditoria e todos os módulos da API.

> Sem Spring Framework. Stack: JAX-RS (RESTEasy), CDI (Weld), JPA/Hibernate, Bean Validation,
> tudo provido pelo próprio WildFly 26.

## Como executar

```bash
cp .env.example .env
# edite o .env com senhas/segredos reais

docker compose up --build
```

A interface web fica em `http://localhost/` e a API em `http://localhost/api/...`. Documentação OpenAPI (SmallRye, embutido no WildFly):
`http://localhost/openapi`.

### Usuários de demonstração (criados pelo `sql/01_schema.sql`)

| Login | Senha | Perfil |
|---|---|---|
| `admin` | `admin123` | ADMINISTRADOR |
| `vendedor` | `vendedor123` | VENDEDOR |
| `financeiro` | `financeiro123` | FINANCEIRO |

**Troque essas senhas antes de qualquer uso real** (menu do usuário > Minha conta).

### Atualizar um banco que já existe

O Postgres só executa a pasta `sql/` na primeira subida. Em um banco com dados, faça um backup e
aplique o script novo **antes** de publicar a nova versão (o Hibernate valida o esquema ao subir):

```bash
docker compose exec postgres-erp sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' > backup.sql
docker compose exec postgres-erp sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/02_controle_acesso_auditoria.sql'
docker compose up --build -d
```

O script roda em uma transação e pode ser repetido: não apaga dados nem desfaz perfis já
personalizados. Usuários existentes mantêm perfis e senhas, e precisam entrar de novo. A data de
cadastro deles aparece como "não registrada", porque não era gravada.

### Variáveis de ambiente novas (todas opcionais)

| Variável | Padrão | Uso |
|---|---|---|
| `TZ` | `America/Sao_Paulo` | Fuso das datas gravadas e dos totais por dia. Antes o contêiner usava UTC: datas sem fuso já gravadas não são convertidas. |
| `PROXIES_CONFIAVEIS` | redes privadas (no compose) | Redes das quais o `X-Real-IP` é aceito. Sem ela, vale o IP da conexão. |
| `AUDITORIA_INTERVALO_CONSULTAS_SEGUNDOS` | `300` | Intervalo em que consultas repetidas geram um só registro; `0` registra todas. |

## Interface web

`frontend/` é uma SPA em React 18 + TypeScript + Vite, servida pelo Nginx na mesma origem da API.
As versões são fixas e compatíveis com Node 18.17+. O `docker compose` já faz o build.

```bash
cd frontend
npm ci
npm test          # testes (Vitest)
npm run build     # checagem de tipos + build em dist/
npm run dev       # http://localhost:5173, com /api encaminhado a http://localhost
                  # (outro endereço: ERP_API=http://127.0.0.1:8080 npm run dev)
```

```
frontend/src/
├── api/          (cliente HTTP único, tipos e recursos da API)
├── auth/         (sessão, rotas protegidas, aviso de expiração)
├── components/   (botões, campos, tabelas, diálogos, gráficos, matriz de permissões)
├── layout/       (menu conforme permissões, cabeçalho, rodapé)
├── pages/        (uma por tela)
├── styles/       (CSS próprio, sem bibliotecas nem fontes externas)
└── utils/        (formatação, datas, números, formulários)
```

O token fica em `sessionStorage` (some ao fechar a aba). Cinco minutos antes do fim da sessão a tela
oferece renová-la com a senha, sem perder o que está aberto. Esconder menus e botões é só
conveniência: quem autoriza é sempre a API.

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
  `Financeiro` (contas a receber/pagar unificadas), `Usuario`, `Perfil` (tabela `permissao`),
  `Permissao` (módulo x operação), `RegistroAuditoria`.
- **repository**: acesso a dados via JPQL, com paginação e filtros.
- **service**: regras de negócio (CPF único, cliente inativo não pode comprar, estoque, ciclo do pedido).
- **controller**: endpoints REST, com `@RequerPermissao(modulo, operacao)` e `@Auditar`.
- **security/filter**: `JwtUtil` (emissão/validação de token), `AutenticacaoFilter` (401),
  `AutorizacaoFilter` (403; endpoint sem anotação é negado), `AuditoriaFilter`, `CorsFilter`, `SecurityHeadersFilter`, `LogFilter`.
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

**Segurança**: login com JWT (HS256, implementação própria sem dependência externa) e controle de
acesso por perfis editáveis (ver abaixo).

**Diferenciais implementados**: auditoria (histórico de cliente), logs de acesso, paginação e
filtros em todos os módulos, upload de imagem de produto (binário bruto, sem dependência extra
de multipart), exportação de relatórios em PDF/Excel.

## Controle de acesso (RBAC)

Um usuário tem um ou mais **perfis**, e cada perfil reúne permissões `MODULO:OPERACAO`. Também é
possível conceder **permissões diretas** a um usuário. As permissões são lidas do banco a cada
requisição: uma mudança vale na hora, sem novo login.

Perfis iniciais (V = visualizar, I = incluir, E = editar, X = excluir; `-` = a operação não existe):

| Módulo | Operações | ADMINISTRADOR | VENDEDOR | FINANCEIRO |
|---|---|---|---|---|
| `DASHBOARD` | V | V | | |
| `CLIENTES` | V I E X | V I E X | V I E | V |
| `PRODUTOS` | V I E - | V I E | V | V |
| `PEDIDOS` | V I E X | V I E X | V I E X | V |
| `FINANCEIRO` | V I E - | V I E | | V I E |
| `RELATORIO_VENDAS` | V | V | V | V |
| `RELATORIO_FINANCEIRO` | V | V | | V |
| `RELATORIO_ESTOQUE` | V | V | V | |
| `USUARIOS` | V I E X | V I E X | | |
| `PERFIS` | V I E X | V I E X | | |
| `AUDITORIA` | V | V | | |

Correspondências: estoque e imagem = `PRODUTOS:EDITAR`; itens e finalização = `PEDIDOS:EDITAR`;
cancelamento = `PEDIDOS:EXCLUIR`; baixa = `FINANCEIRO:EDITAR`; histórico do cliente =
`AUDITORIA:VISUALIZAR`; desativar usuário = `USUARIOS:EXCLUIR`.

Proteções: ninguém concede permissão que não possui, nem altera (ou redefine a senha de) quem tem
mais permissões; ninguém muda os próprios perfis nem desativa a si mesmo; o sistema nunca fica sem
um administrador ativo; `ADMINISTRADOR` tem sempre acesso total. Trocar ou redefinir a senha,
desativar o usuário e sair invalidam os tokens anteriores. Senhas novas: de 8 a 128 caracteres, com
letra e número, sem conter o login e fora da lista de senhas comuns.

### Endpoints da administração

| Método e caminho | Permissão |
|---|---|
| `POST /api/auth/login` | pública |
| `GET /api/auth/me`, `POST /api/auth/logout`, `POST /api/auth/senha` | qualquer usuário autenticado |
| `GET /api/usuarios`, `GET /api/usuarios/{id}` | `USUARIOS:VISUALIZAR` |
| `POST /api/usuarios` | `USUARIOS:INCLUIR` |
| `PUT /api/usuarios/{id}`, `POST /api/usuarios/{id}/reativar`, `POST /api/usuarios/{id}/senha` | `USUARIOS:EDITAR` |
| `DELETE /api/usuarios/{id}` (desativa) | `USUARIOS:EXCLUIR` |
| `GET /api/perfis`, `GET /api/perfis/catalogo` | `PERFIS:VISUALIZAR` ou `USUARIOS` (visualizar, incluir ou editar) |
| `GET /api/perfis/{id}` | `PERFIS:VISUALIZAR` |
| `POST /api/perfis` | `PERFIS:INCLUIR` |
| `PUT /api/perfis/{id}` | `PERFIS:EDITAR` |
| `DELETE /api/perfis/{id}` (somente sem usuários) | `PERFIS:EXCLUIR` |
| `GET /api/dashboard` | `DASHBOARD:VISUALIZAR` |
| `GET /api/auditoria`, `GET /api/auditoria/{id}`, `GET /api/auditoria/indicadores` | `AUDITORIA:VISUALIZAR` |

`GET /api/clientes` e `GET /api/produtos` aceitam também o parâmetro opcional `busca`. A resposta do
login ganhou `id`, `login` e `permissoes`, sem mudar os campos que já existiam.

## Auditoria

Cada operação é registrada no servidor com usuário, data e hora, operação, módulo, recurso,
resultado (sucesso, falha ou acesso negado), IP e detalhes, sem senhas nem tokens. A gravação ocorre
em transação separada: operações desfeitas também aparecem, como falha, e um erro ao auditar não
interrompe a operação (fica no log do servidor).

- Alterações, exportações, login, logout e acessos negados a usuários identificados são gravados um
  a um. **Consultas repetidas** do mesmo usuário ao mesmo recurso contam uma vez a cada 5 minutos, e
  acessos sem sessão são agrupados por IP, para o volume não crescer sem controle.
- Consultas ao dashboard, à própria auditoria, à sessão, ao catálogo e às imagens não são
  registradas, para o painel não inflar os próprios números.
- Os registros são **somente leitura**: não há endpoint de escrita e um trigger recusa `UPDATE`,
  `DELETE` e `TRUNCATE`. O dono do banco ainda consegue remover o trigger; para uma garantia maior,
  rode a aplicação com um usuário de banco que não seja dono da tabela.
- Não há expurgo automático. Defina uma política de retenção conforme o volume.
- O IP vem da conexão com o Nginx. Com outro proxy à frente dele, configure `set_real_ip_from` no
  Nginx. No Docker Desktop, o IP visto pode ser o do gateway do Docker.

## Testes

`src/test/java` contém testes JUnit 5 + Mockito cobrindo as regras críticas:
- `ClienteServiceTest`: CPF duplicado, exclusão lógica, cliente inativo.
- `ProdutoServiceTest`: estoque insuficiente, entrada/saída, estoque baixo.
- `PedidoServiceTest`: cliente inativo, item sem estoque, ciclo completo de finalização.
- `PasswordUtilTest`: hashing e verificação de senha.
- `AutorizacaoFilterTest`, `MigracaoPermissoesTest`: negação por padrão e matriz dos perfis iniciais.
- `UsuarioServiceTest`, `PerfilServiceTest`: escalada de privilégio, último administrador, senhas.
- `AuditoriaServiceTest`, `ConsolidadorRegistrosTest`, `EnderecoClienteTest`: registro, agrupamento e IP.

Rodar localmente: `mvn test` (API) e `npm test` em `frontend/` (interface: cliente HTTP, sessão,
rotas protegidas, permissões, formulários, valores e datas).

## Estrutura de pastas

```
src/main/java/br/com/erp/api/
├── config/       (AppSettings, ApplicationConfig)
├── audit/        (@Auditar, contexto, agrupamento de consultas, IP do cliente)
├── controller/   (Auth, Cliente, Produto, Pedido, Financeiro, Relatorio, Usuario, Perfil, Auditoria, Dashboard)
├── dto/
├── entity/
├── repository/
├── service/
├── security/     (JwtUtil, JwtSecurityContext, Modulo, Operacao, RequerPermissao, Alcance)
├── filter/       (Autenticacao, Autorizacao, Auditoria, Cors, SecurityHeaders, Log)
├── exception/
├── util/         (PasswordUtil, ExportadorRelatorioUtil)
└── mapper/
```

## Observações importantes

- O prazo de vencimento da conta a receber gerada ao finalizar um pedido é configurável
  (`FINANCEIRO_PRAZO_RECEBIMENTO_DIAS`, padrão 30 dias).
- Upload de imagem: `POST /api/produtos/{id}/imagem` com o binário da imagem
  no corpo (`Content-Type: image/png` etc.), sem multipart, para evitar dependência extra.
  Apenas PNG, JPEG e WEBP (identificados pelo conteúdo do arquivo). A imagem é obtida em
  `GET /api/produtos/{id}/imagem` e um novo envio substitui a anterior.
- Lançamentos pendentes com vencimento passado aparecem como `ATRASADO` (também no filtro
  `?status=ATRASADO`) e podem ser pagos normalmente.
- A edição de produto não altera a quantidade: use a entrada ou a saída de estoque. No
  `PUT /api/produtos/{id}`, `quantidade` é opcional; se enviada e diferente da atual, a resposta é 422.
- Clientes e produtos trazem `versao` nas respostas. Envie-a de volta no `PUT` para não sobrescrever
  a alteração de outra pessoa: se o cadastro mudou nesse meio tempo, a resposta é 409. Sem `versao`, a
  conferência não é feita, como antes. No produto, ela muda com a edição do cadastro, mas não com
  vendas, movimentações de estoque ou troca de imagem (coluna `versao_cadastro`, criada pelo script 02).
- As exportações em PDF e Excel trazem o rodapé "Made by Willian".
- Este projeto foi construído de forma incremental ao longo da conversa; alguns componentes
  (Dockerfile, scripts SQL, docs) foram finalizados nesta entrega. Recomenda-se rodar
  `mvn -U clean compile` localmente antes do primeiro deploy para validar o ambiente.
