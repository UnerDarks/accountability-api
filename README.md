# Accountability System

Sistema completo de prestação de contas desenvolvido pela **Domani Tech**. Permite que usuários criem, submetam e acompanhem prestações de contas com suporte a OCR automático de documentos fiscais (notas fiscais e recibos), processamento de relatórios Excel, revisão por múltiplos aprovadores e workflow configurável de aprovação.

---

## Sumário

- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Módulos](#módulos)
- [Pré-requisitos](#pré-requisitos)
- [Variáveis de Ambiente](#variáveis-de-ambiente)
- [Executando Localmente](#executando-localmente)
- [Executando com Docker](#executando-com-docker)
- [API Reference](#api-reference)
- [Modelo de Segurança](#modelo-de-segurança)
- [Testes](#testes)

---

## Tecnologias

| Categoria | Tecnologia |
|-----------|-----------|
| Runtime | Java 21 |
| Framework | Spring Boot 4.0.3 |
| Persistência | Spring Data JPA + PostgreSQL |
| Segurança | Spring Security + JWT (JJWT 0.13) |
| Mensageria | RabbitMQ (Spring AMQP) |
| Storage | Google Cloud Storage |
| OCR | Google Document AI |
| Cache | Caffeine (in-memory) |
| Processamento Excel | Apache POI 5.2.5 |
| Mapeamento | MapStruct 1.5.5 (mapeadores estáticos) |
| TOTP / 2FA | dev.samstevens.totp 1.7.1 |
| Build | Maven 4.x |

---

## Arquitetura

```
┌──────────────────────────────────────────────────────────┐
│                      HTTP Clients                         │
└────────────────────────┬─────────────────────────────────┘
                         │ REST / JSON
┌────────────────────────▼─────────────────────────────────┐
│               Spring MVC (Controllers)                    │
│  AuthTokenFilter → JWT validation + Blacklist check       │
│  @PreAuthorize  → Method-level permission enforcement     │
└────────────────────────┬─────────────────────────────────┘
                         │
┌────────────────────────▼─────────────────────────────────┐
│                   Services (Business Logic)               │
│  Transactional │ Event-driven │ Audit hooks               │
└──────┬──────────────┬──────────────────┬─────────────────┘
       │              │                  │
┌──────▼──────┐ ┌─────▼──────┐  ┌───────▼──────────┐
│  PostgreSQL  │ │  RabbitMQ  │  │  Google Cloud     │
│  (via JPA)  │ │  Consumers │  │  Storage + Doc AI │
└─────────────┘ └────────────┘  └──────────────────┘
```

### Fluxo de autenticação

```
POST /auth/sign-in
  → AuthenticationManager (valida credenciais)
  → JwtUtil.generateAccessToken()   [TTL: 15 min]
  → JwtUtil.generateRefreshToken()  [TTL: 7 dias]

POST /auth/logout
  → Blacklist do access token (SHA-256 hash no banco)
  → Blacklist do refresh token
  → AuthTokenFilter rejeita tokens blacklistados em todas as requests

POST /auth/refresh
  → Valida refresh token + checa blacklist
  → Emite novo access token
```

---

## Módulos

O sistema é organizado em **13 módulos de negócio** dentro de `com.domanitech.accountability.modules`:

| Módulo | Responsabilidade |
|--------|-----------------|
| `accountabilities` | Core de prestações de contas: CRUD, submissão, documentos, histórico, reconciliação, pontuação de risco, configurações |
| `audit` | Log de auditoria de todas as ações críticas do sistema |
| `category` | Categorias de despesa compartilhadas entre módulos |
| `dashboard` | Métricas e resumos para a tela inicial |
| `expense` | Despesas individuais com anexos, pastas e detalhes de nota fiscal/recibo |
| `help` | Base de conhecimento e artigos de ajuda |
| `identity` | Autenticação JWT, usuários, roles, permissões, acesso por solicitação, TOTP/2FA |
| `notification` | Notificações in-app e e-mail (SMTP via Gmail) |
| `ocr` | Parser de resultados do Google Document AI para invoices e recibos |
| `project` | Projetos aos quais prestações de contas podem ser vinculadas |
| `reviews` | Ciclo de revisão: aprovação de accountabilities e despesas, flags, notas, verificação de documentos |
| `support` | Tickets de suporte com mensagens internas |
| `workflow` | Definição e execução de workflows de aprovação em múltiplas etapas |

### Infraestrutura

| Pacote | Responsabilidade |
|--------|-----------------|
| `infrastructure.messaging` | Producers e Consumers RabbitMQ para processamento assíncrono de anexos, documentos e relatórios |
| `infrastructure.storage` | Abstração de armazenamento com implementação Google Cloud Storage |
| `infrastructure.worker` | Processamento de Excel (Apache POI) e integração com Google Document AI |

---

## Pré-requisitos

- **Java 21+**
- **Maven 4.x** (ou use o wrapper `./mvnw`)
- **PostgreSQL 15+** — banco de dados principal
- **RabbitMQ 3.x+** — processamento assíncrono de documentos
- **Conta Google Cloud** com os serviços habilitados:
  - Cloud Storage (bucket configurado)
  - Document AI (processors de Invoice e Receipt criados)
  - Arquivo `service-account.json` com permissões adequadas em `src/main/resources/gcp/`

---

## Variáveis de Ambiente

Todas as variáveis têm valores padrão para desenvolvimento local. Em produção, **sempre** forneça os valores reais via variáveis de ambiente ou secrets manager.

### Banco de dados

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/accountability` | URL JDBC do PostgreSQL |
| `DATABASE_USERNAME` | `domani` | Usuário do banco |
| `DATABASE_PASSWORD` | `Admin123` | Senha do banco |

### JWT

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `JWT_ACCESS_SECRET` | `my-access-secret-key-very-secure` | Chave HMAC-SHA256 do access token (min. 32 bytes) |
| `JWT_REFRESH_SECRET` | `my-refresh-secret-key-very-secure` | Chave HMAC-SHA256 do refresh token |
| `JWT_ADMIN_SECRET` | `my-admin-secret-key-very-secure-32chars` | Chave do admin token |

> **TTLs:** Access token = 15 min | Refresh token = 7 dias | Admin token = 8 horas

### E-mail

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `MAIL_USERNAME` | `gsoaresribeiro40@gmail.com` | Remetente SMTP |
| `MAIL_PASSWORD` | — | App password do Gmail |
| `FRONTEND_URL` | `http://localhost:3000` | URL base usada nos links dos e-mails |

### RabbitMQ

Configurado diretamente em `application-dev.yaml`. Em produção, externalizar `spring.rabbitmq.*`.

### Google Cloud

Configurado em `application-dev.yaml` sob a chave `google.cloud.*`. O arquivo `service-account.json` deve estar em `src/main/resources/gcp/`.

### CORS

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Origins permitidas pelo CORS |

---

## Executando Localmente

### 1. Clone e configure

```bash
git clone <repo-url>
cd accountability
```

Copie e preencha as variáveis de ambiente:

```bash
cp .env.example .env  # se disponível
```

### 2. Suba as dependências de infra

```bash
docker-compose up -d postgres rabbitmq
```

### 3. Execute a aplicação

```bash
./mvnw spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

> **Nota:** Na primeira execução, o `DataInitializer` cria automaticamente as permissões base, roles padrão (`ADMIN`, `USER`, `REVIEWER`) e o usuário administrador inicial.

---

## Executando com Docker

```bash
# Build da imagem
docker build -t accountability-system .

# Sobe toda a stack
docker-compose up -d
```

O `docker-compose.yml` inclui PostgreSQL, RabbitMQ e a aplicação.

---

## API Reference

A base URL é `/`. Todos os endpoints (exceto os listados como públicos) exigem o header:

```
Authorization: Bearer <access_token>
```

As permissões são verificadas via `@PreAuthorize("hasAuthority('<PERMISSION>')")`. Cada rota exige uma authority específica (ex.: `EXPENSE:CATEGORY:CREATE`).

---

### Autenticação — `/auth`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `POST` | `/auth/sign-in` | Público | Login com e-mail e senha. Retorna `accessToken` + `refreshToken` |
| `POST` | `/auth/sign-up` | Público | Cadastro de novo usuário |
| `POST` | `/auth/refresh` | Público | Gera novo access token a partir do refresh token |
| `POST` | `/auth/setup-password` | Público | Define senha no primeiro acesso (via link de e-mail) |
| `POST` | `/auth/logout` | `AUTH:SESSION:LOGOUT` | Invalida ambos os tokens (access + refresh) |
| `GET` | `/auth/me` | `AUTH:PROFILE:READ` | Retorna o e-mail do usuário autenticado |

#### Admin Auth — `/admin/auth`

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `POST` | `/admin/auth/sign-in` | Login administrativo com token de curta duração |

---

### Usuários — `/users`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/users` | `USER:READ` | Lista todos os usuários |
| `GET` | `/users/names` | `USER:READ` | Lista id + nome de todos os usuários |
| `GET` | `/users/{id}` | `USER:READ` | Busca usuário por ID |
| `POST` | `/users` | `USER:CREATE` | Cria usuário (admin) |
| `PUT` | `/users/{id}` | `USER:UPDATE` | Atualiza usuário (admin) |
| `DELETE` | `/users/{id}` | `USER:DELETE` | Remove usuário |
| `GET` | `/users/me` | Autenticado | Perfil do usuário atual |
| `PUT` | `/users/me` | Autenticado | Atualiza username e telefone |
| `PUT` | `/users/me/password` | Autenticado | Troca de senha |
| `GET` | `/users/{id}/roles` | `USER:READ` | Roles de um usuário |
| `POST` | `/users/{id}/roles` | `USER:ROLE:ASSIGN` | Atribui role a um usuário |
| `DELETE` | `/users/{id}/roles/{roleId}` | `USER:ROLE:REMOVE` | Remove role de um usuário |

---

### Roles e Permissões

**Roles — `/roles`**

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/roles` | `ROLE:READ` | Lista roles |
| `GET` | `/roles/{id}` | `ROLE:READ` | Busca role |
| `POST` | `/roles` | `ROLE:CREATE` | Cria role |
| `DELETE` | `/roles/{id}` | `ROLE:DELETE` | Remove role |
| `GET` | `/roles/{id}/permissions` | `ROLE:READ` | Permissões de uma role |
| `POST` | `/roles/{id}/permissions` | `ROLE:PERMISSION:ASSIGN` | Atribui permissão a uma role |
| `DELETE` | `/roles/{roleId}/permissions/{permissionId}` | `ROLE:PERMISSION:REMOVE` | Remove permissão de uma role |

**Permissões — `/permissions`**

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/permissions` | `PERMISSION:READ` | Lista permissões |
| `POST` | `/permissions` | `PERMISSION:CREATE` | Cria permissão |
| `DELETE` | `/permissions/{id}` | `PERMISSION:DELETE` | Remove permissão |

---

### Solicitações de Acesso — `/request-access`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `POST` | `/request-access` | Público | Solicita acesso ao sistema |
| `GET` | `/request-access` | `ACCESS:READ` | Lista solicitações pendentes |
| `POST` | `/request-access/{id}/approve` | `ACCESS:APPROVE` | Aprova solicitação e cria usuário |
| `POST` | `/request-access/{id}/reject` | `ACCESS:REJECT` | Rejeita solicitação |

---

### Categorias — `/categories`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/categories` | `EXPENSE:CATEGORY:READ` | Lista categorias ativas |
| `GET` | `/categories/{id}` | `EXPENSE:CATEGORY:READ` | Busca categoria |
| `POST` | `/categories` | `EXPENSE:CATEGORY:CREATE` | Cria categoria |
| `PUT` | `/categories/{id}` | `EXPENSE:CATEGORY:UPDATE` | Atualiza categoria |
| `DELETE` | `/categories/{id}` | `EXPENSE:CATEGORY:DELETE` | Soft-delete de categoria |

---

### Projetos — `/projects`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/projects` | `PROJECT:READ` | Lista projetos |
| `GET` | `/projects/{id}` | `PROJECT:READ` | Busca projeto |
| `POST` | `/projects` | `PROJECT:CREATE` | Cria projeto |
| `PUT` | `/projects/{id}` | `PROJECT:UPDATE` | Atualiza projeto |
| `DELETE` | `/projects/{id}` | `PROJECT:DELETE` | Remove projeto |

---

### Prestações de Contas — `/accountabilities`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/accountabilities` | `ACCOUNTABILITY:READ` | Lista todas as prestações |
| `GET` | `/accountabilities/{id}` | `ACCOUNTABILITY:READ` | Busca prestação por ID |
| `POST` | `/accountabilities` | `ACCOUNTABILITY:CREATE` | Cria prestação de contas |
| `PUT` | `/accountabilities/{id}` | `ACCOUNTABILITY:UPDATE` | Atualiza prestação |
| `DELETE` | `/accountabilities/{id}` | `ACCOUNTABILITY:DELETE` | Soft-delete (status → CANCELLED) |
| `POST` | `/accountabilities/{id}/submit` | `ACCOUNTABILITY:SUBMIT` | Submete para revisão |
| `POST` | `/accountabilities/{id}/report` | `ACCOUNTABILITY:REPORT` | Upload de relatório Excel |

**Documentos de Accountability — `/accountabilities/{id}/documents`**

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `GET` | `/accountabilities/{id}/documents` | Lista documentos |
| `POST` | `/accountabilities/{id}/documents` | Upload de documento (OCR automático) |
| `DELETE` | `/accountabilities/{id}/documents/{docId}` | Remove documento |
| `GET` | `/accountabilities/{id}/documents/{docId}/preview` | URL de preview do documento |
| `GET` | `/accountabilities/{id}/documents/{docId}/flags` | Flags do documento |
| `POST` | `/accountabilities/{id}/documents/{docId}/flags` | Adiciona flag |

**Pastas de Documentos — `/accountabilities/{id}/folders`**

Organização hierárquica de documentos em pastas dentro de uma prestação.

**Links de Documentos — `/accountabilities/{id}/document-links`**

Vinculação de links externos como documentos.

**Histórico — `/accountabilities/{id}/historic`**

Linha do tempo de todas as transições de status.

**Comentários — `/accountabilities/{id}/comments`**

Thread de comentários por prestação.

**Reconciliação — `/accountabilities/{id}/reconciliation`**

Cruzamento automático entre documentos OCR e itens do relatório Excel.

**Risk Score — `/accountabilities/{id}/risk-score`**

Pontuação de risco calculada com base em inconsistências e flags detectadas.

**Configurações — `/accountabilities/{id}/settings`**

Configurações de validação, notificação e documentos por prestação.

**Organização Automática — `/accountabilities/{id}/organize`**

Reorganiza documentos automaticamente por estratégia (por tipo, por data, etc.).

---

### Despesas — `/accountabilities/{id}/expenses`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `…/expenses` | `EXPENSE:READ` | Lista despesas da prestação |
| `GET` | `…/expenses/{expenseId}` | `EXPENSE:READ` | Busca despesa |
| `POST` | `…/expenses` | `EXPENSE:CREATE` | Cria despesa |
| `PUT` | `…/expenses/{expenseId}` | `EXPENSE:UPDATE` | Atualiza categoria/descrição |
| `DELETE` | `…/expenses/{expenseId}` | `EXPENSE:DELETE` | Remove despesa |

**Anexos — `/expenses/{expenseId}/attachments`**

Upload e gestão de recibos, notas fiscais, extratos e relatórios Excel vinculados a despesas. O upload dispara processamento assíncrono via RabbitMQ (OCR ou parsing Excel).

**Pastas de Despesas — `/expenses/folders`**

---

### Revisões — `/reviews`

| Módulo | Endpoint base | Descrição |
|--------|--------------|-----------|
| Dashboard de revisão | `/reviews/{accountabilityId}` | Progresso geral da revisão |
| Revisão de accountability | `/reviews/accountability/{id}` | Aprovação/rejeição da prestação |
| Revisão de despesa | `/reviews/expense/{id}` | Aprovação/rejeição de despesa individual |
| Ações de revisão | `/reviews/actions/{id}` | Log de ações tomadas |
| Flags de despesa | `/reviews/flags` | Criação e gestão de flags |
| Notas de revisão | `/reviews/notes` | Notas internas do revisor |
| Verificação de doc. | `/reviews/verification` | Confirmação manual de documentos |

---

### Workflow — `/workflows`

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `GET/POST` | `/workflows` | CRUD de definições de workflow |
| `POST` | `/workflows/{id}/steps` | Adiciona etapa ao workflow |
| `POST` | `/workflows/{id}/rules` | Adiciona regra de ativação |
| `POST` | `/workflows/{id}/start` | Inicia instância de aprovação |
| `POST` | `/workflows/instances/{id}/approve` | Aprova etapa atual |
| `POST` | `/workflows/instances/{id}/reject` | Rejeita etapa atual |

---

### Dashboard — `/dashboard`

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `GET` | `/dashboard` | Métricas do usuário: totais por status, valor total, itens recentes |

---

### Auditoria — `/audit`

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `GET` | `/audit` | Busca paginada com filtros por ação, tipo de entidade, texto e intervalo de datas |

---

### Notificações — `/notifications`

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| `GET` | `/notifications` | Lista notificações do usuário |
| `PUT` | `/notifications/{id}/read` | Marca como lida |

---

### Ajuda — `/help/articles`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `GET` | `/help/articles/published` | Público | Lista artigos publicados |
| `GET` | `/help/articles` | `HELP:READ` | Lista todos os artigos |
| `POST` | `/help/articles` | `HELP:CREATE` | Cria artigo |
| `PUT` | `/help/articles/{id}` | `HELP:UPDATE` | Atualiza artigo |
| `DELETE` | `/help/articles/{id}` | `HELP:DELETE` | Remove artigo |

---

### Suporte — `/support`

| Método | Endpoint | Auth | Descrição |
|--------|----------|------|-----------|
| `POST` | `/support/tickets` | Autenticado | Abre ticket |
| `GET` | `/support/tickets` | Autenticado | Lista tickets do usuário |
| `GET` | `/support/tickets/{id}` | Autenticado | Busca ticket |
| `POST` | `/support/tickets/{id}/messages` | Autenticado | Envia mensagem no ticket |
| `GET` | `/support/admin/tickets` | `SUPPORT:ADMIN` | Lista todos os tickets (admin) |
| `PUT` | `/support/admin/tickets/{id}/status` | `SUPPORT:ADMIN` | Atualiza status do ticket |

---

## Modelo de Segurança

### JWT + Blacklist

- **Access token** (15 min): validado em toda requisição pelo `AuthTokenFilter`. Após logout, é adicionado à blacklist (hash SHA-256 no banco). O filtro rejeita tokens blacklistados.
- **Refresh token** (7 dias): usado apenas no endpoint `/auth/refresh`. Também blacklistado no logout.
- **Admin token** (8 h): token separado com claim `type=admin`, usado pelo `AdminAuthController`.

### Permissões granulares

O sistema usa **RBAC granular**: cada role possui um conjunto de permissões no formato `DOMINIO:RECURSO:ACAO` (ex.: `EXPENSE:CATEGORY:CREATE`). As rotas são protegidas com `@PreAuthorize("hasAuthority('...')")`.

### Roles padrão

| Role | Descrição |
|------|-----------|
| `ADMIN` | Acesso total ao sistema |
| `USER` | Usuário padrão — cria e submete prestações |
| `REVIEWER` | Realiza revisões e aprovações |

### TOTP / 2FA

O sistema suporta autenticação de dois fatores via TOTP (Google Authenticator / Authy) através do `TotpService`.

---

## Testes

```bash
# Executa todos os testes unitários
./mvnw test

# Executa uma classe específica
./mvnw test -Dtest=CategoryServiceTest
```

### Cobertura atual

| Classe de Teste | Testes | Cobertura |
|----------------|--------|-----------|
| `JwtUtilTest` | 16 | Geração, validação e extração de tokens (access, refresh, admin) |
| `CategoryMapperTest` | 7 | toEntity, toResponse, updateEntity |
| `CategoryServiceTest` | 12 | CRUD completo + casos de conflito e not found |
| `AuthServiceTest` | 15 | Login, setup de senha, refresh, logout (ambos os tokens) |
| `UserServiceTest` | 17 | CRUD, troca de senha, roles, perfil |
| `AccountabilityServiceTest` | 13 | CRUD, submissão, projeto vinculado, histórico |
| `GlobalExceptionHandlerTest` | 8 | Status HTTP para cada tipo de exceção |
| **Total** | **88** | |

---

## Processamento Assíncrono

O upload de anexos aciona um pipeline assíncrono via RabbitMQ:

```
Upload de arquivo
  → AttachmentService salva metadados + publica AttachmentUploadedEvent
  → AttachmentProducer envia para fila OCR_QUEUE
  → AttachmentConsumer processa:
      ├─ RECEIPT  → Google Document AI → ReceiptDetailsEntity
      ├─ INVOICE  → Google Document AI → InvoiceDetailsEntity
      ├─ EXCEL_REPORT → Apache POI → AccountabilityReportDetailsEntity
      │               → DocumentMatchingService re-reconcilia
      └─ BANK_STATEMENT → marcado como VALIDATED
```

---

## Estrutura de Pacotes

```
com.domanitech.accountability
├── config/
│   ├── DataInitializer.java          # Seed de dados: permissões, roles, admin
│   ├── cache/CacheConfig.java        # Configuração Caffeine
│   └── security/
│       ├── CorsConfig.java
│       ├── PasswordConfig.java       # BCryptPasswordEncoder
│       └── WebSecurityConfig.java    # SecurityFilterChain + JWT filter
├── infrastructure/
│   ├── messaging/                    # RabbitMQ producers, consumers e events
│   ├── storage/                      # Google Cloud Storage service
│   └── worker/                       # Excel (POI) + Document AI processing
├── modules/
│   ├── accountabilities/             # Core module
│   ├── audit/
│   ├── category/
│   ├── dashboard/
│   ├── expense/
│   ├── help/
│   ├── identity/                     # Auth, users, roles, permissions, access
│   ├── notification/
│   ├── ocr/
│   ├── project/
│   ├── reviews/
│   ├── support/
│   └── workflow/
└── shared/
    ├── base/AbstractBaseEntity.java  # id (UUID), createdAt, updatedAt, deletedAt
    └── exception/                    # BusinessException hierarchy + GlobalExceptionHandler
```
