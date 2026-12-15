# Especificação da API - Serviço de Utilizadores (users-service)

Este documento descreve os *endpoints* do microsserviço de Utilizadores (contas, autenticação, perfis e seguidores).
Reflete o comportamento **atual do código**; onde existe uma diferença em relação ao que o enunciado pede, está assinalada com ⚠️.

* **Porta (docker-compose):** `8081` → no emulador Android usar `http://10.0.2.2:8081`
* **Formato:** JSON (exceto `POST /users/me/avatar`, que é `multipart/form-data`)
* **Datas:** ISO-8601 (ex.: `2026-12-03T10:30:00Z`; `birthDate` é só data: `2005-05-20`)
* **Swagger (só neste serviço):** `http://localhost:8081/swagger-ui/index.html` (o botão *Authorize* aceita o JWT)
* **Stack:** Spring Boot + Spring Security (OAuth2 Resource Server), Java 21, PostgreSQL próprio (`users_db`)

---

## 0. Autenticação e regras de acesso

Este é o **único serviço que emite tokens**. Os serviços de Bebidas e Interações só os validam, localmente, com o mesmo segredo `JWT_SECRET_KEY`.

**Cabeçalho (quando existe sessão):**
`Authorization: Bearer <token_jwt>`

**Token emitido no login:**

| Campo | Valor |
|---|---|
| Algoritmo | HS256, chave = `JWT_SECRET_KEY` em bytes UTF-8 (não Base64) |
| `iss` | `self` |
| `iat` / `exp` | agora / agora + 24 h |
| `sub` | `username` |
| `userId` | id do utilizador (número) |
| `isAdult` | `true` se `birthDate` indica 18 anos ou mais **no momento do login** |

> `isAdult` fica "congelado" no token: se o utilizador fizer 18 anos, só o passa a ver depois de um novo login.

**Quem pode fazer o quê (estado atual do código):**

| Endpoint | Visitante (sem token) | Utilizador com sessão | Notas |
|---|---|---|---|
| `POST /auth/register` | SIM | SIM | Público |
| `POST /auth/login` | SIM | SIM | Público |
| `GET /users?search=` | NÃO → `401` ⚠️ | SIM | Ver nota abaixo |
| `GET /users/{id}` | NÃO → `401` ⚠️ | SIM | Ver nota abaixo |
| `GET /users/{id}/followers` | NÃO → `401` ⚠️ | SIM | Ver nota abaixo |
| `GET /users/{id}/following` | NÃO → `401` ⚠️ | SIM | Ver nota abaixo |
| `GET /users/me` | NÃO → `401` | SIM | |
| `PUT /users/me` | NÃO → `401` | SIM | |
| `POST /users/me/avatar` | NÃO → `401` | SIM | |
| `POST` / `DELETE /users/{id}/follow` | NÃO → `401` | SIM | |
| `GET /uploads/**` (avatares) | SIM | SIM | Ficheiros estáticos públicos |
| Swagger (`/swagger-ui/**`, `/v3/api-docs/**`) | SIM | SIM | Público |

⚠️ **Pesquisa e perfis para visitantes.** O enunciado exige que *todos* os utilizadores possam ver e pesquisar utilizadores registados. O controlador já está preparado para visitantes (em `GET /users/{id}` o `Jwt` pode ser `null`), mas o `WebSecurityConfig` usa `anyRequest().authenticated()`, por isso estes `GET` devolvem `401` sem token. A correção está descrita na secção 5 do `REPORT.md` (permitir esses `GET` por ordem, com `/users/me` antes de `/users/*`).

**Token inválido ou expirado:** qualquer pedido com `Authorization` inválido recebe `401`.

---

## Formato de erro

```json
{
  "code": "409 Conflict",
  "message": "Usuário 'joao_silva' já existe."
}
```

> Atenção: este serviço usa `code` (texto) + `message`, enquanto o serviço de Bebidas usa `status` (número) + `message`. A app Android só lê `message`.

---

## Modelos de dados

### AuthResponse
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userID": 1,
  "username": "joao_silva"
}
```
No registo, `token` vem `null` (a app faz login automaticamente a seguir). Repara no nome do campo: **`userID`** (com `ID` maiúsculo), tal como está no *record* Java e no modelo Android.

### UserProfileResponse
```json
{
  "id": 1,
  "username": "joao_silva",
  "birthDate": "2005-05-20",
  "description": "Explorador de novos sabores de café e cocktails.",
  "profilePictureUrl": "/uploads/avatars/3f9c1b2e-7a41-4c8e-9d52-0b6e1a7c4f10.jpg",
  "createdAt": "2026-11-15T10:30:00Z",
  "followersCount": 42,
  "followingCount": 15,
  "isFollowing": false
}
```
`isFollowing` indica se **quem faz o pedido** segue este utilizador (sempre `false` para o próprio e para visitantes). `profilePictureUrl` é um caminho relativo (pode ser `null`); a app junta `http://10.0.2.2:8081` + caminho.

### UserSummaryResponse (listas e pesquisa)
```json
{ "id": 5, "username": "joao_pedro22", "avatarUrl": null }
```

### Página (seguidores / a seguir)
Resposta padrão `Page` do Spring Data. Os campos que a app usa:
```json
{
  "content": [ { "id": 2, "username": "maria_drinks", "avatarUrl": "/uploads/avatars/..." } ],
  "last": true,
  "number": 0,
  "totalElements": 1,
  "totalPages": 1
}
```

---

## 1. Autenticação e registo

### 1.1. Registar novo utilizador
* **URL:** `POST /auth/register`
* **Descrição:** Cria uma conta. A `birthDate` é obrigatória porque é dela que sai `isAdult`. A password é guardada com **BCrypt**.
* **Corpo do pedido:**
  ```json
  {
    "username": "joao_silva",
    "password": "PasswordForte123",
    "birthDate": "2005-05-20",
    "description": "Explorador de novos sabores de café e cocktails."
  }
  ```
  `description` é opcional. Não existem regras de complexidade de password (apenas não vazia).

#### Respostas
* **201 Created:** cabeçalho `Location: /users/{id}` e corpo `AuthResponse` (com `token: null`).
* **409 Conflict:** o `username` já existe.
* **400 Bad Request:** campo em falta ou em branco, ou `birthDate` mal formatada.

### 1.2. Login
* **URL:** `POST /auth/login`
* **Descrição:** Autentica e devolve o JWT.
* **Corpo do pedido:**
  ```json
  { "username": "joao_silva", "password": "PasswordForte123" }
  ```

#### Respostas
* **200 OK:** `AuthResponse` com o `token`.
* **401 Unauthorized:** credenciais incorretas (o serviço não revela se foi o utilizador ou a password).

---

## 2. Perfil

### 2.1. Ver o próprio perfil
* **URL:** `GET /users/me`
* **Autenticação:** obrigatória.
* **200 OK:** `UserProfileResponse` · **401** sem token.

### 2.2. Ver o perfil de outro utilizador
* **URL:** `GET /users/{id}`
* **Autenticação:** exigida pelo código atual ⚠️ (ver secção 0).
* **200 OK:** `UserProfileResponse` (com `isFollowing` calculado para quem pede) · **404** se não existir.

### 2.3. Atualizar a própria descrição
* **URL:** `PUT /users/me`
* **Autenticação:** obrigatória.
* **Corpo:** `{ "description": "Nova descrição." }` (máx. 256 no DTO)
* **200 OK:** `UserProfileResponse`, mas com `followersCount`, `followingCount` a `0` e `isFollowing` a `false`: esta resposta **não** recalcula os contadores. A app ignora-os e só atualiza a descrição localmente.
* **400:** descrição demasiado longa.

> ⚠️ A coluna `description` é criada pelo Hibernate com 255 caracteres, mas o DTO e a app aceitam 256. Um texto de exatamente 256 caracteres chega à base de dados e falha com `500`. Solução simples: baixar os limites para 255.

### 2.4. Pesquisar utilizadores
* **URL:** `GET /users?search={termo}`
* **Autenticação:** exigida pelo código atual ⚠️ (ver secção 0).
* **Descrição:** `username` que *contém* o termo, sem distinguir maiúsculas, **máximo 50** resultados. Termo vazio devolve `[]`.
* **200 OK:** lista de `UserSummaryResponse`.

### 2.5. Atualizar a foto de perfil
* **URL:** `POST /users/me/avatar`
* **Autenticação:** obrigatória.
* **Formato:** `multipart/form-data`, campo `file` (imagem).
* **Efeitos:** o ficheiro fica em `uploads/avatars/<uuid>.<ext>` dentro do contentor e é servido em `GET /uploads/avatars/<uuid>.<ext>`.
* **200 OK:** `{ "message": "Foto de perfil atualizada com sucesso.", "profilePictureUrl": "/uploads/avatars/<uuid>.jpg" }`
* **400 Bad Request:** ficheiro vazio ou `Content-Type` que não começa por `image/`.
* **Limites:** não há configuração própria, por isso vale o limite por omissão do Spring (**1 MB**). A app reduz o avatar para 800 px e JPEG 85 antes de enviar.

---

## 3. Rede social (seguir / seguidores)

### 3.1. Seguir
* **URL:** `POST /users/{id}/follow`
* **Autenticação:** obrigatória (o seguidor é o dono do token).
* **204 No Content:** sucesso.
* **400:** tentar seguir-se a si próprio.
* **404:** o utilizador alvo não existe.
* **409:** já segues este utilizador.

### 3.2. Deixar de seguir
* **URL:** `DELETE /users/{id}/follow`
* **204 No Content:** sucesso.
* **409:** não estavas a seguir este utilizador.

### 3.3. Seguidores de um utilizador
* **URL:** `GET /users/{id}/followers?page=0&size=20`
* **Autenticação:** exigida pelo código atual ⚠️.
* **200 OK:** Página de `UserSummaryResponse` (tamanho por omissão 20) · **404** se o utilizador não existe.

### 3.4. Quem um utilizador segue
* **URL:** `GET /users/{id}/following?page=0&size=20`
* **200 OK:** Página de `UserSummaryResponse` · **404** se o utilizador não existe.
* Este endpoint alimenta três funcionalidades da app: o *chip* "Seguidos" do feed, a lista de pessoas com quem se pode partilhar e o *Worker* de notificações.

---

## 4. Notas de implementação

* **Modelo:** `users` (`id`, `username` único, `password` BCrypt, `birthDate`, `description`, `profilePictureUrl`, `createdAt`) e `follows` (`follower_id`, `following_id`, `createdAt`, par único).
* **Base de dados:** PostgreSQL própria (`users_db`), contentor separado; `ddl-auto=update`.
* **Variáveis de ambiente:** `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET_KEY` (o segredo tem de ser **idêntico** nos três serviços e ter pelo menos 32 caracteres).
* **Avatares:** guardados em `uploads/avatars` no sistema de ficheiros do contentor. ⚠️ O `docker-compose.yml` não monta nenhum volume para esta pasta, por isso as fotos perdem-se se o contentor for recriado (`docker compose down` + `up`).
* **Dependências para outros serviços:** nenhuma. Os serviços de Bebidas e Interações guardam `userId`/`username` e só validam o token.
* **Consumidores:** app Android (login, registo, perfil, pesquisa, seguir, seguidores, feed "Seguidos", partilhas, notificações).
