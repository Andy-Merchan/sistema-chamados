# Sistema de Chamados IFRN (v2)

API REST para registrar e acompanhar chamados de suporte do IFRN, desenvolvida para a disciplina **Desenvolvimento de Sistemas Corporativos**.

Com esta API, o **solicitante** abre um chamado informando o problema, o local e a categoria; o chamado vai para o **setor** responsável (ex.: COTIC para TI, Manutenção para infraestrutura), onde um **técnico** o assume, registra o andamento e o encerra. Um **administrador** mantém o cadastro de setores, categorias e técnicos e visualiza todos os chamados.

Na **versão 2**, a API passa a usar **DTOs convertidos exclusivamente via MapStruct** e **Spring Security com JWT** (autenticação stateless, senhas em BCrypt, controle de acesso por perfil e verificação de dono do recurso).

## Tecnologias

- Java 21 e Spring Boot 4.1 (Maven)
- Spring Web MVC, Spring Data JPA, Bean Validation e **Spring Security**
- **JWT (JJWT 0.12)** com assinatura HMAC-SHA256
- **MapStruct 1.6** (+ `lombok-mapstruct-binding`) para conversão DTO ↔ Entidade
- PostgreSQL 17 e Flyway (migrations)
- Lombok
- springdoc-openapi (documentação OpenAPI e Swagger UI com autenticação Bearer)
- Docker e Docker Compose

## Como executar

Pré-requisito: apenas o [Docker](https://www.docker.com/products/docker-desktop/) instalado e em execução.

```bash
git clone https://github.com/Andy-Merchan/sistema-chamados.git
cd sistema-chamados
docker compose up --build
```

A API fica disponível em **http://localhost:8080**. Na primeira execução, o Flyway aplica as migrations (`V1` a `V4`) e o seed `AdminSeedConfig` cria automaticamente o usuário `ADMIN`.

| Comando | O que faz |
|---------|-----------|
| `docker compose up -d` | sobe os contêineres em segundo plano |
| `docker compose logs -f api` | acompanha os logs da API |
| `docker compose down` | para os contêineres (os dados continuam no volume) |
| `docker compose down -v` | para e **apaga** o volume (banco volta ao estado inicial) |

**Variáveis de ambiente (banco e JWT):** o `docker-compose.yml` lê `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` e `JWT_EXPIRATION` de um arquivo `.env` opcional na raiz do projeto (não versionado). Sem esse arquivo, usa valores padrão de desenvolvimento, então nenhum passo manual é necessário. Nenhum segredo fica fixo no código-fonte.

### Credenciais iniciais (seed e migrations)

| Perfil | Email | Senha | Setor | Origem |
|--------|-------|-------|-------|--------|
| **ADMIN** | `admin@ifrn.edu.br` | `admin123` | — | `AdminSeedConfig` (`CommandLineRunner`) |
| **SOLICITANTE** | `andy.merchan@escolar.ifrn.edu.br` (id 1) | `123456` | — | Migrations `V2`/`V3`/`V4` |
| **SOLICITANTE** | `erick.orrala@escolar.ifrn.edu.br` (id 2) | `123456` | — | Migrations `V2`/`V3`/`V4` |
| **TECNICO** | `david.parraga@ifrn.edu.br` (id 3) | `123456` | COTIC (id 1) | Migrations `V2`/`V3`/`V4` |
| **TECNICO** | `valeria.cedeno@ifrn.edu.br` (id 7) | `123456` | COTIC (id 1) | Migrations `V3`/`V4` |
| **TECNICO** | `pamela.merchan@ifrn.edu.br` (id 4) | `123456` | MANUT (id 2) | Migrations `V2`/`V3`/`V4` |
| **TECNICO** | `joaquin.mendoza@ifrn.edu.br` (id 8) | `123456` | MANUT (id 2) | Migrations `V3`/`V4` |

*(Também existem os solicitantes `lucia.benitez@escolar.ifrn.edu.br` e `mateo.zambrano@ifrn.edu.br`, ambos com senha `123456`.)*

## Arquitetura

O código fica no pacote `br.edu.ifrn.sistemachamados`, separado em camadas:

| Pacote | Responsabilidade |
|--------|------------------|
| `controller` | recebe a requisição HTTP, injeta o `@AuthenticationPrincipal`, chama o Service e devolve a resposta |
| `service` | concentra as regras de negócio, valida dono/setor e lança exceções próprias |
| `mapper` | interfaces **MapStruct** (`@Mapper(componentModel = "spring")`), uma por entidade, eliminando conversões manuais |
| `security` | `SecurityConfig` (stateless, sem CSRF), `JwtService`, `JwtAuthenticationFilter`, `UsuarioDetailsService` e handlers JSON de `401`/`403` |
| `config` | `PasswordEncoderConfig` (BCrypt), `AdminSeedConfig` (`CommandLineRunner`) e `OpenApiConfig` (Bearer JWT no Swagger) |
| `repository` | interfaces que estendem `JpaRepository` e `JpaSpecificationExecutor` |
| `model` | entidades JPA (`Setor`, `Categoria`, `Usuario` implementando `UserDetails`, `Chamado`, `Interacao`) e enums |
| `dto` | Java `record` de entrada (`*Request`, `*Filtro`) e saída (`*Response`); a senha nunca aparece nas respostas |
| `exception` | `RegraNegocioException`, `RecursoNaoEncontradoException` e `@RestControllerAdvice` (`GlobalExceptionHandler`) |

A injeção de dependências é feita **por construtor**, e os enums são gravados como texto (`@Enumerated(EnumType.STRING)`).

### Modelo

| Entidade | Relacionamentos |
|----------|-----------------|
| Setor | tem várias categorias e vários técnicos |
| Categoria | pertence a um setor |
| Usuario | `ADMIN`, `SOLICITANTE` ou `TECNICO`; implementa `UserDetails` com `senha` (BCrypt) e `ativo`; o técnico pertence a um setor |
| Chamado | tem um solicitante, uma categoria e, opcionalmente, um técnico |
| Interacao | pertence a um chamado e tem um autor |

- **Prioridade:** `BAIXA`, `MEDIA`, `ALTA`
- **Status:** `ABERTO`, `EM_ATENDIMENTO`, `RESOLVIDO`, `CANCELADO`

### Ciclo de vida do chamado

```
ABERTO ──assumir──> EM_ATENDIMENTO ──resolver──> RESOLVIDO
   │
   └──cancelar──> CANCELADO
```

### Segurança e autorização (v2)

- **Stateless com JWT:** toda rota protegida exige `Authorization: Bearer <token>`. O token contém `sub` (email), `perfil` e `exp`.
- **Usuário autenticado no lugar de IDs no corpo:** nas rotas de chamado e interação, o solicitante, técnico ou autor é obtido do token JWT (`@AuthenticationPrincipal`), nunca de um ID enviado pelo cliente.
- **Regras por URL + `@PreAuthorize`:** o `SecurityFilterChain` controla o acesso por rota/perfil, e `@PreAuthorize` protege `PATCH /usuarios/{id}/desativar` e `GET /usuarios/{id}/chamados`.
- **Dono do recurso e setor:**
  - `SOLICITANTE` só lista, consulta, cancela e interage nos **próprios chamados** (`403` caso tente acessar chamado de outro).
  - `TECNICO` só lista, consulta, assume e resolve chamados do **seu setor** (`403` para outro setor ou chamado atribuído a outro técnico).
  - `ADMIN` gerencia setores, categorias e técnicos (incluindo desativação) e lista todos os chamados.

## Endpoints

| Método e rota | Descrição | Perfil exigido | Sucesso |
|---------------|-----------|----------------|---------|
| `POST /auth/registrar` | registra novo solicitante (`SOLICITANTE`) | Público | 201 |
| `POST /auth/login` | autentica por email e senha e devolve o JWT | Público | 200 |
| `POST /setores` | cria setor (sigla única) | `ADMIN` | 201 |
| `GET /setores` | lista setores · filtro: `nome` | Autenticado | 200 |
| `GET /setores/{id}` | busca setor | Autenticado | 200 |
| `GET /setores/{id}/categorias` | categorias de um setor | Autenticado | 200 |
| `PUT /setores/{id}` | atualiza setor | `ADMIN` | 200 |
| `DELETE /setores/{id}` | exclui setor (regra 8) | `ADMIN` | 204 |
| `POST /categorias` | cria categoria | `ADMIN` | 201 |
| `GET /categorias` | lista categorias · filtros: `nome`, `setorId` | Autenticado | 200 |
| `GET /categorias/{id}` | busca categoria | Autenticado | 200 |
| `PUT /categorias/{id}` | atualiza categoria | `ADMIN` | 200 |
| `DELETE /categorias/{id}` | exclui categoria (regra 8) | `ADMIN` | 204 |
| `POST /usuarios` | cria usuário/técnico (email único) | `ADMIN` | 201 |
| `GET /usuarios` | lista usuários · filtros: `nome`, `tipo`, `setorId` | `ADMIN` | 200 |
| `GET /usuarios/{id}` | busca usuário | `ADMIN` | 200 |
| `PUT /usuarios/{id}` | atualiza usuário/técnico (`senha` opcional) | `ADMIN` | 200 |
| `PATCH /usuarios/{id}/desativar` | desativa técnico/usuário (`ativo = false`) | `ADMIN` (`@PreAuthorize`) | 200 |
| `GET /usuarios/{id}/chamados` | chamados de um solicitante/técnico · filtro: `status` | `ADMIN` ou dono (`@PreAuthorize`) | 200 |
| `POST /chamados` | abre chamado (solicitante vem do JWT) | `SOLICITANTE` | 201 |
| `GET /chamados` | lista chamados com filtros (escopo automático por perfil) | Autenticado | 200 |
| `GET /chamados/{id}` | detalha chamado com interações (verifica dono/setor) | Autenticado | 200 |
| `PATCH /chamados/{id}/assumir` | técnico assume chamado do seu setor | `TECNICO` | 200 |
| `PATCH /chamados/{id}/resolver` | técnico atribuído resolve informando a solução | `TECNICO` | 200 |
| `PATCH /chamados/{id}/cancelar` | solicitante cancela o próprio chamado `ABERTO` | `SOLICITANTE` | 200 |
| `POST /chamados/{id}/interacoes` | registra interação no chamado | `SOLICITANTE` ou `TECNICO` | 201 |

### Coleção de requisições e Swagger UI

- **[`chamados.http`](chamados.http):** cobre o fluxo completo da v2 (`registrar → login → ações de ADMIN → abrir chamado → assumir → interação → encerrar`) e todos os casos de erro (`400`, `401`, `403`, `404`, `409`).
- **Swagger UI:** http://localhost:8080/swagger-ui.html — clique em **Authorize** e informe apenas o token JWT obtido em `POST /auth/login`.
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

## Exemplos de requisição

### 1. Login e obtenção do token JWT

```http
POST /auth/login
Content-Type: application/json

{
  "email": "andy.merchan@escolar.ifrn.edu.br",
  "senha": "123456"
}
```

Resposta `200 OK`:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiraEm": "2026-12-16T01:30:00Z"
}
```

### 2. Abrir um chamado autenticado (sem enviar `solicitanteId`)

```http
POST /chamados
Authorization: Bearer <TOKEN_SOLICITANTE>
Content-Type: application/json

{
  "titulo": "Wi-Fi do laboratório 3 sem conexão",
  "descricao": "Nenhum computador do laboratório consegue acessar a internet desde a manhã",
  "local": "Bloco B - Laboratório 3",
  "categoriaId": 1
}
```

### 3. Assumir, interagir e resolver (como técnico do setor)

```http
PATCH /chamados/1/assumir
Authorization: Bearer <TOKEN_TECNICO>
```

```http
POST /chamados/1/interacoes
Authorization: Bearer <TOKEN_TECNICO>
Content-Type: application/json

{
  "texto": "Verificando o switch do laboratório"
}
```

```http
PATCH /chamados/1/resolver
Authorization: Bearer <TOKEN_TECNICO>
Content-Type: application/json

{
  "solucao": "Switch do laboratório substituído e conexão restabelecida"
}
```

### Paginação e filtros

Todas as listagens são paginadas com `Pageable` (`page`, `size` e `sort`, padrão **10**, máximo **50**). Os filtros são opcionais e combináveis; datas no formato ISO são inclusivas.

### Erros

Todo erro devolve o mesmo JSON (`timestamp`, `status`, `mensagem`, `caminho`):

| Código | Quando |
|--------|--------|
| **400** | dados inválidos: campo obrigatório vazio, email mal formatado, enum ou data inválidos |
| **401** | token ausente, inválido, expirado, credenciais inválidas ou usuário desativado |
| **403** | autenticado, mas sem perfil exigido, tentando acessar chamado de outro usuário ou chamado de outro setor |
| **404** | recurso inexistente |
| **409** | violação de regra de negócio (transição de status inválida, exclusão com vínculos) ou email/sigla duplicados |

## Flyway e migrations

O esquema do banco é versionado **somente** pelas migrations em `src/main/resources/db/migration`, com `spring.jpa.hibernate.ddl-auto=validate`:

| Migration | Conteúdo |
|-----------|----------|
| `V1__criar_tabelas.sql` | tabelas, chaves estrangeiras, restrições e índices |
| `V2__inserir_dados_iniciais.sql` | setores, categorias e usuários iniciais |
| `V3__atualizar_usuarios.sql` | atualiza usuários da V2 e adiciona mais quatro para testes |
| `V4__adicionar_seguranca_usuarios.sql` | adiciona `senha` (BCrypt), `ativo` e libera o perfil `ADMIN` |

### Como o Flyway registra as versões (`flyway_schema_history`)

Ao iniciar, o Flyway cria a tabela `flyway_schema_history` e grava cada migration aplicada com versão, descrição, script, **checksum**, data e status. Nas inicializações seguintes, executa apenas as versões ainda pendentes.

### O que acontece se o checksum de uma migration aplicada mudar

Se uma migration já aplicada for editada, o checksum calculado deixa de coincidir com o salvo em `flyway_schema_history`, fazendo a validação falhar (*checksum mismatch*) e **impedindo a aplicação de subir**. Por isso, migrations aplicadas nunca são editadas: qualquer alteração entra em uma nova versão (como `V3` e `V4`).

### Por que não usar `ddl-auto=update` em produção

- **Sem histórico nem revisão:** alterações no esquema não ficam versionadas em scripts SQL revisáveis.
- **Incompleto:** apenas cria tabelas/colunas; não remove, renomeia nem migra dados.
- **Arriscado:** renomear um campo pode criar uma coluna vazia e abandonar dados antigos.
- **Imprevisível:** mudanças de esquema em produção precisam ser determinísticas e reproduzíveis, o que o Flyway garante.
