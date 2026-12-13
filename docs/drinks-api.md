#  Especificação da API - Serviço de Bebidas (drinks-service)

Este documento descreve os *endpoints* do microsserviço de Bebidas.

* **Porta (docker-compose):** `8082` → no emulador Android usar `http://10.0.2.2:8082`
* **Formato:** JSON (exceto `POST /drinks`, que é `multipart/form-data`, e `GET /images/{file}`, que devolve a imagem)
* **Datas:** ISO-8601 em UTC (ex.: `2026-12-03T10:30:00Z`)

---

##  0. Autenticação e regras de acesso

O serviço **valida o JWT localmente** (assinatura HS256 com o segredo partilhado `JWT_SECRET_KEY`), sem chamar o serviço de Utilizadores.

**Cabeçalho (quando existe sessão):**
`Authorization: Bearer <token_jwt>`

**Claims do token usados por este serviço:**

| Claim | Tipo | Uso |
|---|---|---|
| `sub` | string | `authorUsername` das bebidas publicadas |
| `userId` | number | `authorId` das bebidas publicadas |
| `isAdult` | boolean | permite ou bloqueia conteúdo com álcool |

O token tem de ser assinado com **HS256**, usando o segredo `JWT_SECRET_KEY` como bytes UTF-8 (não Base64).

**Quem pode fazer o quê:**

| Endpoint | Visitante (sem token) | Utilizador com sessão | Notas |
|---|---|---|---|
| `GET /drinks` | SIM | SIM | Sem token ou `isAdult=false` → bebidas alcoólicas **não aparecem** |
| `GET /drinks/{id}` | SIM | SIM | Bebida alcoólica + não adulto → `404` |
| `POST /drinks` | NÃO  `401` | SIM | Não adulto + `alcoholic=true` → `403` |
| `GET /images/{file}` | SIM | SIM | Público |
| `PUT /internal/drinks/{id}/rating` | NÃO | NÃO | Apenas serviço de Interações, com o cabeçalho `X-Internal-Key`|

**Token inválido ou expirado:** nos `GET` públicos é tratado como visitante; em `POST /drinks` devolve `401`.

---

## Modelos de dados

### Categorias (`category`)
`COCKTAIL`, `COFFEE`, `TEA`, `SMOOTHIE`, `SOFT_DRINK`, `OTHER`

> `alcoholic` é independente da categoria (um cocktail pode ser sem álcool).

### DrinkSummary (usado nas listas)
```json
{
  "id": 12,
  "title": "Mojito de Morango",
  "category": "COCKTAIL",
  "alcoholic": true,
  "imageUrl": "/images/drink_3f9c1b2e-7a41-4c8e-9d52-0b6e1a7c4f10.jpg",
  "authorId": 1,
  "authorUsername": "joao_silva",
  "avgRating": 4.5,
  "ratingCount": 8,
  "viewCount": 130,
  "createdAt": "2026-12-03T10:30:00Z"
}
```

### DrinkDetail (usado no detalhe e na criação)
Inclui tudo o que está no DrinkSummary, mais:
```json
{
  "description": "Refrescante, perfeito para o verão.",
  "ingredients": "6 morangos, 8 folhas de hortelã, 50 ml de rum branco, soda",
  "steps": "1. Esmagar os morangos e a hortelã. 2. Adicionar o rum. 3. Completar com soda.",
  "latitude": 41.1579,
  "longitude": -8.6291
}
```
`latitude` e `longitude` podem ser `null` (se o utilizador não partilhar localização).

### Erro (formato único)
```json
{
  "status": 403,
  "message": "Menores não podem publicar bebidas com álcool."
}
```

---

## 1. Bebidas

### 1.1. Listar / pesquisar bebidas
* **URL:** `GET /drinks`
* **Descrição:** Lista bebidas com filtros, pesquisa, ordenação e paginação. Todos os parâmetros são opcionais.
* **Query params:**

| Param | Exemplo | Descrição |
|---|---|---|
| `category` | `COCKTAIL` | Filtra por categoria |
| `search` | `mojito` | Procura no título (sem distinguir maiúsculas) |
| `authorIds` | `1,2,3` | Só bebidas destes autores (feed de quem segues; perfil de um utilizador) |
| `since` | `2026-12-03T10:00:00Z` | Só bebidas criadas **depois** desta data (usado nas notificações) |
| `sort` | `date` \| `rating` \| `views` | Por omissão `date` (mais recentes primeiro) |
| `page` | `0` | Número da página (começa em 0) |
| `size` | `20` | Itens por página (valores acima de 50 são reduzidos a 50) |

* **Exemplos:**
    * Feed de visitante, por popularidade: `GET /drinks?sort=rating`
    * Bebidas de um utilizador: `GET /drinks?authorIds=5`
    * Notificações de quem sigo: `GET /drinks?authorIds=2,7,9&since=2026-12-03T10:00:00Z`
* **Regra de álcool:** se o pedido não tiver token válido ou `isAdult=false`, as bebidas com `alcoholic=true` são excluídas.
* **`authorIds` vazio:** `GET /drinks?authorIds=` devolve lista vazia (não todas as bebidas). Assim, quem não segue ninguém não recebe resultados nem notificações.

#### Respostas
* **200 OK:** lista de `DrinkSummary` (lista vazia se não houver resultados)
```json
[
  {
    "id": 12,
    "title": "Mojito de Morango",
    "category": "COCKTAIL",
    "alcoholic": true,
    "imageUrl": "/images/drink_3f9c1b2e-7a41-4c8e-9d52-0b6e1a7c4f10.jpg",
    "authorId": 1,
    "authorUsername": "joao_silva",
    "avgRating": 4.5,
    "ratingCount": 8,
    "viewCount": 130,
    "createdAt": "2026-12-03T10:30:00Z"
  }
]
```
**400 Bad Request:** parâmetro inválido (ex.: `sort=banana`, `category` desconhecida, `since` mal formatado, `page < 0` ou `size < 1`).

### 1.2. Ver detalhe de uma bebida
* **URL:** `GET /drinks/{id}`
* **Autenticação:** opcional. O cabeçalho `Authorization: Bearer <token>` serve para decidir se o utilizador pode ver bebidas alcoólicas.
* **Descrição:** Devolve a bebida completa e **incrementa `viewCount` em 1**. A visualização só é contada se o utilizador tiver permissão para ver a bebida.

#### Respostas
* **200 OK:** `DrinkDetail`
* **404 Not Found:** `A bebida não existe.` (também quando é alcoólica e quem pede não é adulto)

### 1.3. Publicar uma bebida
* **URL:** `POST /drinks`
* **Autenticação:** obrigatória.
* **Formato do Pedido:** `multipart/form-data` (não é um JSON comum)

| Campo | Tipo | Obrigatório | Descrição |
|---|---|---|---|
| `photo` | ficheiro `.jpg`/`.png` (máx. 5 MB) | SIM | Foto da bebida (câmara ou galeria) |
| `title` | texto (máx. 100) | SIM | Nome da bebida |
| `category` | texto | SIM | Uma das categorias acima (maiúsculas) |
| `ingredients` | texto | SIM | Lista de ingredientes |
| `steps` | texto | SIM | Passos de preparação |
| `alcoholic` | boolean | NÃO (por omissão `false`) | Se contém álcool |
| `description` | texto (máx. 500) | NÃO | Descrição curta |
| `latitude` / `longitude` | número | NÃO | Local (GPS). **Enviar os dois ou nenhum**; latitude entre -90 e 90, longitude entre -180 e 180 |

* **Efeitos:** `authorId` e `authorUsername` são retirados do token (não se enviam no pedido). `viewCount`, `avgRating` e `ratingCount` começam a 0.

#### Respostas
* **201 Created:** `DrinkDetail` da bebida criada
* **400 Bad Request:** campos obrigatórios em falta, categoria inválida, foto em falta ou ficheiro inválido/não suportado (o tipo é verificado pelo conteúdo, não pelo nome), ou coordenadas inválidas.
* **401 Unauthorized:** token em falta ou inválido.
* **403 Forbidden:** utilizador não adulto a publicar com `alcoholic=true`.
* **413 Payload Too Large:** foto acima de 5 MB.

---

## 2. Imagens

### 2.1. Obter imagem
* **URL:** `GET /images/{file}`
* **Descrição:** Devolve o ficheiro da imagem. O `imageUrl` das bebidas é um caminho relativo; a app Android junta o endereço base (`http://10.0.2.2:8082` + `/images/drink_12.jpg`).

#### Respostas
* **200 OK:** conteúdo da imagem (`image/jpeg` ou `image/png`)
* **404 Not Found:** ficheiro inexistente.

---

## 3. Endpoint interno (só para o serviço de Interações)

### 3.1. Atualizar a classificação de uma bebida
* **URL:** `PUT /internal/drinks/{id}/rating`
* **Descrição:** Chamado pelo serviço de Interações sempre que uma avaliação é guardada. O serviço de Bebidas apenas **guarda** os valores já calculados.
* **Proteção:** cabeçalho obrigatório `X-Internal-Key: <valor da variável INTERNAL_API_KEY>`. Sem ele, ou com valor errado, devolve `403`.
* **URL dentro do docker-compose:** `http://drinks-service:8080/internal/drinks/{id}/rating` (nome do serviço e porta **interna** 8080; a porta 8082 é só para o host/emulador).
* **Configuração:** o serviço de Interações precisa da mesma variável `INTERNAL_API_KEY` no `../docker-compose.yml`.
* **Corpo do Pedido (JSON):**
  ```json
  {
    "avgRating": 4.3,
    "ratingCount": 12
  }
  ```

#### Respostas
* **200 OK:** `Sucesso.`
* **400 Bad Request:** valores inválidos (`avgRating` fora de 0–5, `ratingCount` negativo).
* **403 Forbidden:** segredo interno em falta ou errado.
* **404 Not Found:** a bebida não existe.

> Se este serviço estiver indisponível, o serviço de Interações guarda a avaliação na mesma e a atualização da média falha sem erro para o utilizador.

---

##  4. Notas de implementação 

* **Base de dados:** PostgreSQL própria (`drinks_db`), contentor separado dos outros serviços.
* **Fotos:** guardadas numa pasta montada como **volume Docker** (ex.: `/data/uploads`); na base de dados guarda-se apenas o nome do ficheiro.
* **Upload:** aumentar o limite por omissão do Spring (1 MB):
  `spring.servlet.multipart.max-file-size=5MB` e `spring.servlet.multipart.max-request-size=6MB`.
* **Ordenação e filtros** são feitos na base de dados (não em memória).
* **Desnormalização:** `authorUsername` é guardado na bebida para não ser preciso chamar o serviço de Utilizadores em cada pedido.
* **Consumidores deste serviço:** app Android (feed, detalhe, publicar, pesquisa, notificações por *polling* com `since`), serviço de Interações (endpoint interno).
* **Variáveis de ambiente:** `DB_USER`, `DB_PASSWORD`, `JWT_SECRET_KEY`, `INTERNAL_API_KEY` (obrigatórias); `UPLOADS_DIR` (opcional, por omissão `/data/uploads`).