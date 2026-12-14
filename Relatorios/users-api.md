# 📚 Especificação da API - Serviço de Utilizadores (users-service)

Este documento descreve os *endpoints* disponíveis no microsserviço de Utilizadores.
Todos os *endpoints*, **exceto o Registo e Login**, exigem o envio do token JWT no cabeçalho (*header*) do pedido.

**Cabeçalho de Autenticação Necessário:**
`Authorization: Bearer <teu_token_jwt_aqui>`

---

## 🔐 1. Autenticação e Registo

### 1.1. Registar novo utilizador
* **URL:** `POST auth/register`
* **Descrição:** Cria uma nova conta. (A `birthDate` é obrigatória para calcularmos se tem acesso a bebidas com álcool).
* **Corpo do Pedido (JSON):**
  ```json
  {
    "username": "joao_silva",
    "password": "PasswordForte123",
    "birthDate": "2005-05-20",
    "description": "Explorador de novos sabores de café e cocktails."
  }
#### Respostas
* **201 Created:** `Utilizador criado com sucesso.`
* *  **Corpo da Resposta (JSON):**
    ```json
    {
      "id": 1,
      "username": "joao_silva",
      "message": "Conta criada com sucesso."
    }
  
* **409 Conflict:** `O username já existe.`
* **400 Bad Request:** `Dados inválidos (ex: password em branco ou bithDate inválido).`

### 1.2 Login
* **URL:** `POST auth/login`
* **Descrição:** Autentica o utilizador e devolve o token de sessão (JWT).
* ⚠️ Nota Importante para o Grupo: O token JWT gerado conterá uma variável oculta no seu payload chamada isAdult (boolean), calculada a partir da birthDate. O Serviço de Bebidas lerá este campo para bloquear ou permitir conteúdo alcoólico.
* **Corpo do Pedido (JSON):**
  ```json
  {
  "username": "joao_silva",
  "password": "PasswordForte123"
  }
#### Respostas
* **200 OK:** `Sucesso.`
* *  **Corpo da Resposta (JSON):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "userId": 1,
    "username": "joao_silva"
  }

* **401 Unauthorized:** `Credenciais incorretas.`

## 👤 2. Gestão de Perfil

### 2.1. Ver Perfil de um Utilizador
* **URL:** `GET /users/{id}`
#### Respostas
* **200 OK:** 
* *  **Corpo da Resposta (JSON):**
  ```json
  {
  "id": 1,
  "username": "joao_silva",
  "description": "Explorador de novos sabores de café e cocktails.",
  "birthDate": "2005-05-20",
  "profilePictureUrl": "/images/profiles/user_1_avatar.jpg",
  "createdAt": "2026-11-15T10:30:00Z",
  "followersCount": 42,
  "followingCount": 15
  }

* **404 Not found:** `O utilizador não foi encontrado.`


### 2.2. Atualizar o Próprio Perfil
* **URL:** `PUT /users/me`
* **Descrição:** `Permite ao utilizador com sessão iniciada atualizar a sua própria descrição.`
* **Corpo do Pedido (JSON):**
  ```json
  {
    "description": "Nova descrição atualizada do meu perfil."
  }
#### Respostas
* **200 OK:** `Sucesso.`
* **401 Unauthorized:** `Token em falta ou inválido.`

### 2.3. Pesquisar Utilizadores
* **URL:** `GET /users?search={termo_de_pesquisa}`
* **Descrição:** `Procura utilizadores cujo username contenha o termo pesquisado (máximo de 50 resultados).`
* **Exemplo:** `GET /users?search=joao`
#### Respostas
* **200 OK:** `Sucesso.`
  * *  **Corpo da Resposta (JSON):**
      ```json
      [
        {
          "id": 1,
          "username": "joao_silva",
          "avatarUrl": "/images/profiles/user_1_avatar.jpg"
        },
        {
          "id": 5,
          "username": "joao_pedro22",
          "avatarUrl": null
        }
        ]

### 2.4. Atualizar foto de perfil
* **URL:** `POST /users/me/avatar`
* **Descrição:** `Faz o upload de uma nova foto de perfil para a conta com sessão iniciada.`
* **Formato do Pedido:** `multipart/form-data (Não é um JSON comum)`
* * **Campo file:** O ficheiro da imagem (ex: .jpg ou .png).
#### Resposta
* **200 OK:** `Sucesso.`
* *  **Corpo da Resposta (JSON):**
  ```json
  {
  "message": "Foto de perfil atualizada com sucesso.",
  "profilePictureUrl": "/images/profiles/user_1_avatar.jpg"
  }
* **400 Bad Request:** `Ficheiro inválido ou não suportado.`


## 🫂 3. Rede Social (Seguir / Seguidores)

### 3.1. Seguir um Utilizador
* **URL:** `POST /users/{id}/follow`
* **Descrição:** `O utilizador autenticado (dono do token) passa a seguir o utilizador com o {id} passado no URL.`
#### Respostas
* **200 OK:** `A seguir com sucesso.`
* **400 Bad Request:** `Não podes seguir-te a ti próprio.`
* **404 Not Found:** `O utilizador que estás a tentar seguir não existe.`

### 3.2. Deixar de Seguir um Utilizador
* **URL:** `DELETE /users/{id}/follow`
* **Descrição:** `O utilizador autenticado deixa de seguir o utilizador com o {id}.`
#### Respostas
* **204 No Content:** `Removido com sucesso.`

### 3.3. Ver Seguidores (Quem segue este utilizador) 
* **URL:** `GET /users/{id}/followers?page=0&size=20` (resposta paginada)
* **Descrição:** `Lista de utilizadores que seguem a pessoa com o {id}.`
#### Respostas
* **200 OK:** `Sucesso.`
* *  **Corpo da Resposta (JSON):**
  ```json
  { "last": true, "content": [
  {
    "id": 2,
    "username": "maria_drinks"m
    "avatarUrl": "/images/profiles/user_7_avatar.jpg"
  },
  {
    "id": 8,
    "username": "carlos_barman",
    "avatarUrl": null
  }
  ] }
### 3.4. Ver Quem Este Utilizador Segue (A seguir)
* **URL:** `GET /users/{id}/following?page=0&size=20` (resposta paginada)
* **Descrição:** `Lista de utilizadores que a pessoa com o {id} segue.`
#### Respostas
* **200 OK:** `Sucesso.`
* *  **Corpo da Resposta (JSON):**
  ```json
  { "last": true, "content": [
  {
    "id": 9,
    "username": "cocktails_world",
    "avatarUrl": "/images/profiles/user_9_avatar.jpg"
  }
  ] }


