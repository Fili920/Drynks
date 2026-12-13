# Especificação da API - Serviço de Interações (interactions-service)

Este documento descreve os *endpoints* do microsserviço de Interações (comentários, avaliações, listas de favoritos, partilhas e estatísticas).

* **Porta (docker-compose):** `8083` → no emulador Android usar `http://10.0.2.2:8083`
* **Formato:** JSON
* **Datas:** ISO-8601 em UTC (ex.: `2026-12-03T10:30:00Z`)

---

## 0. Autenticação e regras de acesso

O serviço **valida o JWT localmente** (assinatura HS256 com o segredo partilhado `JWT_SECRET_KEY`), sem chamar o serviço de Utilizadores.

**Cabeçalho (quando existe sessão):**
`Authorization: Bearer <token_jwt>`

**Claims do token usados por este serviço:**

| Claim   | Tipo   | Uso                                      |
|---------|--------|------------------------------------------|
| `sub`   | string | `username` gravado nos comentários       |
| `userId`| number | identificador do utilizador autenticado  |

O token tem de ser assinado com **HS256**, usando o segredo `JWT_SECRET_KEY` como bytes UTF-8 (não Base64).

**Quem pode fazer o quê:**

| Endpoint                         | Visitante (sem token) | Utilizador com sessão | Notas |
|----------------------------------|-----------------------|------------------------|-------|
| `GET /drinks/{id}/comments`      | SIM                   | SIM                    | Público |
| `POST /drinks/{id}/comments`     | NÃO → `401`           | SIM                    | |
| `PUT /drinks/{id}/rating`        | NÃO → `401`           | SIM                    | 1 avaliação por utilizador/bebida |
| `GET /lists`                     | NÃO → `401`           | SIM                    | Só as listas do utilizador autenticado |
| `POST /lists`                    | NÃO → `401`           | SIM                    | |
| `POST /lists/{id}/items`         | NÃO → `401`           | SIM                    | Lista tem de pertencer ao utilizador |
| `DELETE /lists/{id}/items/{drinkId}` | NÃO → `401`       | SIM                    | |
| `POST /shares`                   | NÃO → `401`           | SIM                    | |
| `GET /shares/inbox`              | NÃO → `401`           | SIM                    | Partilhas recebidas pelo utilizador |
| `GET /stats`                     | SIM                   | SIM                    | Público (dashboard) |

**Token inválido ou expirado:** nos endpoints que exigem autenticação devolve `401`.

---

## Modelos de dados

### CommentResponse
```json
{
  "id": 1,
  "drinkId": 12,
  "userId": 3,
  "username": "joao_silva",
  "text": "Excelente receita, muito refrescante!",
  "createdAt": "2026-12-03T11:00:00Z"
}