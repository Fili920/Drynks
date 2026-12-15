# Relatório Técnico — Drynks

## 1. Apresentação da aplicação

O **Drynks** é uma aplicação Android para descoberta, publicação e avaliação de receitas de bebidas. Visitantes e utilizadores registados podem consultar e pesquisar bebidas (por título, autor ou ingrediente), filtrar por categoria e ordenar por data, avaliação ou visualizações. Utilizadores registados podem ainda publicar receitas com fotografia e localização opcional, comentar, avaliar, organizar favoritos em listas, partilhar bebidas e seguir outros utilizadores.

A aplicação inclui uma rede social baseada em perfis e seguidores: existe um feed "Seguidos", páginas de perfil (próprio e de terceiros), pesquisa de utilizadores, listas de seguidores/a seguir, e notificações periódicas sobre novas bebidas publicadas por quem se segue.

### 1.1 Objetivos

- Centralizar receitas de bebidas em diferentes categorias.
- Permitir publicação de conteúdo por utilizadores autenticados.
- Apoiar a descoberta através de pesquisa, filtros, ordenação e feed de seguidos.
- Promover interação por comentários, avaliações, favoritos e partilhas.
- Restringir conteúdo alcoólico a utilizadores maiores de idade.
- Disponibilizar notificações sobre novas bebidas sem manter uma ligação contínua ao servidor.
- Demonstrar uma arquitetura móvel distribuída baseada em microsserviços.

### 1.2 Funcionalidades

| Área | Funcionalidades |
|---|---|
| Conta | Registo (com data de nascimento), login, ecrã de perfil, edição da descrição, foto de perfil |
| Utilizadores | Pesquisa por username, perfil de qualquer utilizador, seguir/deixar de seguir, listas de seguidores e de a seguir (paginadas), bebidas publicadas por um autor |
| Feed | Pesquisa (título, autor, ingredientes), filtros por categoria, chip "Seguidos", ordenação por data/avaliação/vistas e carregamento paginado |
| Bebidas | Detalhe, publicação com foto, descrição, ingredientes, passos e coordenadas; botão para abrir a localização numa app de mapas |
| Multimédia | Câmara traseira (CameraX), escolha da galeria, redimensionamento (máx. 1600 px) e compressão JPEG 80 |
| Interações | Comentários, avaliação de 1 a 5 estrelas, listas de favoritos com nome, partilha de bebidas com mensagem |
| Localização | Posição aproximada (baixo consumo) na publicação e abertura no mapa |
| Notificações | Worker periódico (15 min) para bebidas novas de autores seguidos, com *deep link* para a bebida ou para o feed |
| Estatísticas | Média e número de avaliações, visualizações, contagem de comentários e histograma de avaliações (`/stats`) |

### 1.3 Cobertura dos requisitos do enunciado

| Requisito | Estado | Notas |
|---|---|---|
| Visitantes e utilizadores registados | Cumprido | Visitante vê/pesquisa conteúdos; escrita exige JWT |
| Ver e pesquisar conteúdos e utilizadores | Cumprido | `GET /drinks?search=`, `GET /users?search=` |
| Perfil (username, descrição, conteúdos publicados) | Cumprido | `ProfileFragment` + `UserDrinksFragment` |
| Conteúdos categorizados | Cumprido | 6 categorias + flag `alcoholic` |
| Ordenação por data, avaliação, interações | Cumprido | Data, avaliação e visualizações; não por nº de comentários |
| Feed para registados baseado em interesses | Parcial | Existe o feed de seguidos; não há recomendação por categorias/avaliações do utilizador |
| Publicar, comentar, avaliar | Cumprido | Avaliação de 1 a 5 (não existe 0) |
| Listas de favoritos com nome | Cumprido | Criar, adicionar e remover itens |
| Partilha com outros utilizadores | Cumprido | Partilha a quem se segue; caixa de entrada com nomes e títulos resolvidos |
| Publicação com dados locais ou ao vivo | Cumprido | Galeria ou câmara |
| Uso de hardware durante a captura | Parcial | Câmara e GPS; não usa acelerómetro |
| Histórico e dashboard de estatísticas do utilizador | Parcial | Há lista de publicações e ecrã de estatísticas, mas o dashboard pede IDs manualmente e não é um painel automático das bebidas do utilizador |
| Social (seguir, avaliar, mensagens) | Parcial | Seguir e avaliar sim; mensagens limitadas a partilhas com texto, sem chat |
| Notificações | Cumprido | WorkManager + notificação local |
| Offline / adaptação à conectividade / fidelidade (opcionais) | Não implementado | Sem cache Room nem modo offline |
| Microsserviços, REST, Docker, Compose | Cumprido | 3 serviços, 3 bases de dados, volume de imagens |

## 2. Arquitetura geral

O sistema está dividido em três microsserviços independentes, cada um com uma base de dados PostgreSQL própria. A aplicação Android comunica diretamente com os serviços através de HTTP/JSON usando Retrofit e OkHttp.

```mermaid
flowchart LR
    A[Android app<br/>MainActivity + Fragments] -->|Retrofit / JWT| B[Users Service<br/>porta 8081]
    A -->|Retrofit / JWT| C[Drinks Service<br/>porta 8082]
    A -->|Retrofit / JWT| D[Interactions Service<br/>porta 8083]

    B --> E[(users_db)]
    C --> F[(drinks_db)]
    D --> G[(interactions_db)]

    C -->|ficheiros| H[/Volume drinks-uploads/]
    D -->|REST interno + X-Internal-Key| C
```

O Docker Compose inicia as três bases PostgreSQL e os respetivos serviços. As bases têm *healthcheck* (`pg_isready`) e cada serviço aguarda pela sua base; o serviço de interações aguarda também pelo arranque do serviço de bebidas. Os segredos (`DB_USER`, `DB_PASSWORD`, `JWT_SECRET_KEY`, `INTERNAL_API_KEY`) vêm de um ficheiro `.env` (modelo em `.env.example`).

### 2.1 Separação de responsabilidades

- **Users Service (Java 21, Spring Boot 4.0):** identidade, autenticação JWT, perfis, pesquisa de utilizadores e relação de seguidores.
- **Drinks Service (Java 17, Spring Boot 4.1):** catálogo, pesquisa, filtros, publicação, imagens, classificações agregadas e contagem de visualizações.
- **Interactions Service (Java 17, Spring Boot 4.1):** comentários, avaliações, listas de favoritos, partilhas e estatísticas.
- **Android app:** interface, navegação, estado de apresentação, armazenamento local do JWT e consulta HTTP.

### 2.2 Documentação das APIs

Cada serviço tem a sua especificação em `docs/` (`users-api.md`, `drinks-api.md`, `interactions-api.md`). O Users Service expõe também Swagger UI em `http://localhost:8081/swagger-ui/index.html`.

## 3. Arquitetura Android

### 3.1 Estrutura de pacotes

| Pacote | Conteúdo |
|---|---|
| `com.example.drynks` | `MainActivity`, `DrynksApp` |
| `drinks.api / model / viewmodel / ui / notification` | Feed, detalhe, publicação, bebidas por autor, partilha, worker e notificações |
| `users.model / ui` | Login, registo, perfil, listas de utilizadores |
| `model / network / repository / viewmodel / ui` (raiz) | Interações: comentários, avaliações, favoritos, caixa de entrada, estatísticas |

### 3.2 Activity principal

A aplicação contém uma única Activity: [MainActivity](class://com.example.drynks.MainActivity). Configura a interface Material, aplica os insets de edge-to-edge, solicita permissões de rede local (Android 37) e de notificações (Android 13+), e hospeda o gráfico de navegação. A barra inferior tem cinco destinos de topo (Explorar, Favoritos, Partilhas, Stats, Perfil); o botão flutuante de publicação só aparece no Feed e exige sessão.

```mermaid
flowchart TD
    A[MainActivity] --> B[NavHostFragment]
    B --> C[FeedFragment]
    B --> D[DetailFragment]
    B --> E[PublishFragment]
    B --> F[FavoritesFragment]
    B --> G[InboxFragment]
    B --> H[DashboardFragment]
    B --> P[ProfileFragment]
    B --> UD[UserDrinksFragment]
    B --> UL[UserListFragment<br/>pesquisa / seguidores / a seguir]
    B --> L[LoginFragment]
    B --> R[RegisterFragment]
    A --> I[BottomNavigation]
    A --> J[ActionBar / NavigationUI]
    A --> K[Permissões]
```

### 3.3 MVVM dos destinos principais

#### Feed (com modo "Seguidos")

```mermaid
flowchart LR
    V[FeedFragment] -->|observa LiveData| VM[FeedViewModel]
    VM -->|1. quem sigo?| UA[UsersApi]
    VM -->|2. lista / followingFeed| API[DrinksApi]
    UA --> US[Users Service]
    API --> S[Drinks Service]
    VM -->|lista, loading, erro| V
```

O [FeedViewModel](class://com.example.drynks.drinks.viewmodel.FeedViewModel) mantém filtros, ordenação, página, pedidos concorrentes (com contador de geração para descartar respostas antigas) e a lista atual. No modo "Seguidos" faz dois passos: obtém os IDs de quem o utilizador segue no Users Service e depois pede ao Drinks Service as bebidas desses autores (`authorIds`). Se o utilizador não segue ninguém, o segundo pedido é evitado. O Fragment aplica *debounce* de 400 ms à pesquisa e restaura os widgets a partir do estado do ViewModel; o chip "Seguidos" só é visível com sessão iniciada.

#### Publicação

```mermaid
flowchart LR
    V[PublishFragment] -->|camera / galeria / GPS| H[CameraX + FusedLocation]
    V -->|dados da receita| VM[DrinksViewModel]
    VM -->|multipart| API[DrinksApi]
    API --> S[Drinks Service]
    S -->|DrinkDetail| VM
    VM -->|published / loading / error| V
```

A publicação usa CameraX para pré-visualização e captura, `PickVisualMedia` para a galeria (decodificação e redimensionamento em *executor* de I/O) e Google Play Services para a localização. O interruptor "Contém álcool" fica desativado para utilizadores menores (claim `isAdult` do JWT). O ficheiro e os campos seguem em `multipart/form-data`, com *charset* UTF-8 explícito.

#### Detalhe, avaliação, favoritos e partilha

```mermaid
flowchart LR
    V[DetailFragment] --> DVM[DetailViewModel]
    V --> IVM[InteractionsViewModel]
    V --> SVM[ShareViewModel]
    DVM --> DA[DrinksApi]
    IVM --> R[InteractionsRepository]
    R --> IA[InteractionsApi]
    SVM --> UA[UsersApi]
    SVM --> SA[ShareApi]
    DA --> DS[Drinks Service]
    IA --> IS[Interactions Service]
    SA --> IS
    UA --> US[Users Service]
```

O detalhe combina dados da bebida (Drinks Service) com comentários (Interactions Service). `DetailViewModel.load` não volta a pedir a bebida após rotação, porque `GET /drinks/{id}` incrementa `viewCount`; o *refresh* após avaliar usa `countView=false`. Após uma avaliação com sucesso o detalhe é recarregado para mostrar o agregado atualizado. Tocar no autor abre o seu perfil. A partilha escolhe o destinatário entre as pessoas que o utilizador segue (`ShareViewModel`).

#### Partilhas recebidas

`InboxFragment` mostra a caixa de entrada vinda do Interactions Service; o `InboxLookupViewModel` resolve em segundo plano o username de quem partilhou (Users Service) e o título da bebida (Drinks Service, sem contar visualização), com *fallback* para o ID e tratamento de `404` ("Bebida indisponível"). Tocar num item abre a bebida.

#### Utilizadores

```mermaid
flowchart LR
    L[Login / Register] --> UA[UsersApi]
    P[ProfileFragment] --> UA
    UL[UserListFragment] --> UA
    P --> UD[UserDrinksFragment]
    UD --> UDVM[UserDrinksViewModel]
    UDVM --> DA[DrinksApi.byAuthor]
    UA --> US[Users Service]
    DA --> DS[Drinks Service]
```

O módulo de utilizadores cobre registo, login, perfil próprio e de terceiros, edição da descrição, foto de perfil (`multipart`), pesquisa e listas de seguidores/a seguir com paginação (`page`/`size`). O `UserDrinksFragment` lista as bebidas de um autor ordenadas por data, com paginação e estado de erro com *retry* por toque.

#### Favoritos e estatísticas

`FavoritesFragment` e `DashboardFragment` partilham o `InteractionsViewModel`/`InteractionsRepository`. O dashboard mostra, por bebida, o número de comentários e o histograma de avaliações (1–5 estrelas), mas recebe os IDs por texto, com o valor `12` por omissão.

### 3.4 Camada de rede e sessão

O `ApiClient` (pacote `drinks.api`) cria um `OkHttpClient` único, com *timeouts* (10 s ligação, 20 s leitura), *logging* e um interceptor que adiciona `Authorization: Bearer <token>`, exceto em `/auth/**` (um token antigo faria o servidor recusar o login). Expõe `DrinksApi`, `UsersApi` e `ShareApi`. O `RetrofitClient` (pacote `network`) serve as chamadas de interações com um `Gson` que converte `Instant`.

```mermaid
sequenceDiagram
    participant Fragment
    participant ViewModel
    participant Repository
    participant Retrofit
    participant Service

    Fragment->>ViewModel: ação do utilizador
    ViewModel->>Repository: operação
    Repository->>Retrofit: Call HTTP
    Retrofit->>Retrofit: adiciona JWT armazenado
    Retrofit->>Service: pedido
    Service-->>Retrofit: resposta HTTP
    Retrofit-->>Repository: Response<T>
    Repository-->>ViewModel: Callback
    ViewModel-->>Fragment: LiveData
```

A sessão fica em `SharedPreferences` (`TokenStore`/`AuthStore`). O `TokenStore` descodifica o payload do JWT para obter `userId`, `isAdult` e a expiração; um token expirado é apagado automaticamente. O menu da Activity mantém ainda a opção "Definir token", útil para testes. Os ViewModels não usam Room: a persistência é remota.

## 4. Microsserviços

### 4.1 Users Service

**Responsabilidade:** identidade, autenticação, perfil, pesquisa e rede de seguidores. Usa Spring Security (OAuth2 Resource Server com HS256) e `BCrypt` para as passwords.

```mermaid
erDiagram
    USER {
        bigint id PK
        string username UK
        string password
        date birthDate
        string description
        string profilePictureUrl
        instant createdAt
    }

    FOLLOW {
        bigint id PK
        bigint follower_id FK
        bigint following_id FK
        instant createdAt
    }

    USER ||--o{ FOLLOW : follower
    USER ||--o{ FOLLOW : following
```

| Endpoint | Descrição |
|---|---|
| `POST /auth/register`, `POST /auth/login` | Registo e login (públicos) |
| `GET /users?search=` | Pesquisa por username (máx. 50) |
| `GET /users/me`, `GET /users/{id}` | Perfil, com contagens e `isFollowing` |
| `PUT /users/me`, `POST /users/me/avatar` | Atualizar descrição e foto |
| `POST/DELETE /users/{id}/follow` | Seguir / deixar de seguir |
| `GET /users/{id}/followers`, `/following` | Listas paginadas (`Page`) |

O JWT (validade de 24 h) inclui `sub`, `userId` e `isAdult`, este último calculado a partir da data de nascimento. As exceções são convertidas num formato `{code, message}` por um `@RestControllerAdvice`. Existem testes unitários (`UserServiceTest`, `FollowServiceTest`) com Mockito.

### 4.2 Drinks Service

**Responsabilidade:** catálogo de bebidas, pesquisa, imagens e agregados de avaliação.

```mermaid
erDiagram
    DRINK {
        bigint id PK
        string title
        string description
        text ingredients
        text steps
        enum category
        boolean alcoholic
        string imagePath
        double latitude
        double longitude
        bigint authorId
        string authorUsername
        long viewCount
        double avgRating
        int ratingCount
        instant createdAt
    }
```

A pesquisa (`DrinkSpecs`) procura, sem distinguir maiúsculas, no título, no username do autor e nos ingredientes, com escape de `%` e `_`. Filtros e ordenação são feitos na base de dados com `Specification` e paginação (máx. 50 por página). As imagens são guardadas num volume Docker; o tipo é validado pelo cabeçalho do ficheiro (JPEG/PNG). `authorUsername` é desnormalizado para evitar chamadas ao Users Service em cada listagem. A criação grava o ficheiro e a linha, e remove o ficheiro se a base de dados falhar. O endpoint interno `PUT /internal/drinks/{id}/rating` é protegido por `X-Internal-Key` com comparação em tempo constante. Há testes com H2 (`src/test/resources`).

### 4.3 Interactions Service

**Responsabilidade:** comentários, avaliações, favoritos, partilhas e estatísticas.

```mermaid
erDiagram
    COMMENT {
        bigint id PK
        bigint drinkId
        bigint userId
        string username
        text text
        instant createdAt
    }

    RATING {
        bigint id PK
        bigint drinkId
        bigint userId
        int stars
        instant createdAt
    }

    FAVORITE_LIST {
        bigint id PK
        bigint userId
        string name
        instant createdAt
    }

    FAVORITE_LIST_ITEM {
        bigint id PK
        bigint listId FK
        bigint drinkId
        instant addedAt
    }

    SHARE {
        bigint id PK
        bigint fromUserId
        bigint toUserId
        bigint drinkId
        string message
        boolean read
        instant createdAt
    }

    FAVORITE_LIST ||--o{ FAVORITE_LIST_ITEM : contains
```

Existe uma restrição única por par utilizador/bebida em `ratings`, e uma por par `listId/drinkId` nos itens de favoritos. `GET /stats?drinkIds=1,2,3` devolve, por bebida, o número de comentários e o histograma de 1 a 5 estrelas (com zeros preenchidos).

## 5. Orquestração entre componentes

```mermaid
flowchart TD
    U[Utilizador Android] -->|login| US[Users Service]
    US -->|JWT| U
    U -->|pesquisa / detalhe / publicação| DS[Drinks Service]
    DS --> DBD[(drinks_db)]
    DS --> UP[/uploads/]
    U -->|comentários / avaliação / favoritos / partilhas / stats| IS[Interactions Service]
    IS --> DBI[(interactions_db)]
    IS -->|PUT interno de rating| DS
    US --> DBU[(users_db)]
```

### 5.1 Fluxos principais

1. **Registo e login:** o Android envia credenciais ao Users Service, recebe o JWT e guarda-o localmente.
2. **Descoberta:** o Android consulta o Drinks Service com filtros, categoria, ordenação e paginação.
3. **Feed de seguidos:** o Android pede os IDs de quem segue ao Users Service e depois as bebidas desses autores ao Drinks Service.
4. **Publicação:** CameraX ou galeria produz um ficheiro; o Android envia campos e imagem; o Drinks Service valida o JWT, as regras de idade e o conteúdo.
5. **Interação:** o Interactions Service valida o JWT e grava comentários, avaliações, favoritos ou partilhas.
6. **Atualização da média:** a avaliação grava-se no Interactions Service, que tenta atualizar o agregado no Drinks Service com a chave interna.
7. **Notificação:** o WorkManager consulta periodicamente os utilizadores seguidos (todas as páginas) e, em seguida, as bebidas criadas depois do último instante visto.

### 5.2 Notificações

O `NewDrinksWorker` corre a cada 15 minutos, apenas com rede e bateria não baixa. Na primeira execução grava um instante de referência para não notificar bebidas antigas. Guarda em cache a última lista de seguidos para tolerar a indisponibilidade do Users Service e usa como novo marco o `createdAt` da bebida mais recente (relógio do servidor). O `DrinkNotifier` cria o canal "Novas bebidas" e emite uma notificação por bebida ou, se forem várias, uma notificação agrupada (até 5 linhas, "50+" como teto). O toque abre diretamente o detalhe ou o feed através de `NavDeepLinkBuilder`, mantendo o Feed na pilha de retrocesso.

## 6. Características e limitações móveis

### 6.1 Recursos do dispositivo

- **Câmara:** CameraX com resolução limitada a cerca de 1600×1200 e qualidade JPEG 80.
- **Galeria:** *Photo Picker* só para imagens, com redimensionamento (sem aumentar) e recompressão.
- **Localização:** prioridade de potência equilibrada, para reduzir consumo de bateria; a publicação funciona sem coordenadas.
- **Mapas:** intent `geo:` para abrir a posição da bebida numa app de mapas, com tratamento da ausência de aplicação.
- **Notificações:** permissão pedida apenas em Android 13+.
- **Rede local:** em Android 37 é pedida a permissão `ACCESS_LOCAL_NETWORK` antes de inicializar o conteúdo, com explicação e atalho para as definições.
- **Edge-to-edge:** os layouts recebem os insets das barras de sistema.

### 6.2 Performance e armazenamento

- Feed e listas de bebidas por autor usam paginação de 20 itens e carregamento ao aproximar do fim.
- A pesquisa tem *debounce* de 400 ms; pedidos antigos são cancelados e respostas desatualizadas descartadas.
- `ListAdapter` com `DiffUtil` e novas instâncias de lista; política de restauração de estado do adaptador para manter a posição de scroll.
- O Glide trata do carregamento e cache em memória/disco das imagens.
- Não existe cache Room nem modo offline.
- WorkManager substitui um serviço em foreground, reduzindo consumo de bateria.

### 6.3 Ciclo de vida e configuração

- `ViewModel` e `LiveData` mantêm o estado sem o reconstruir em cada alteração do Fragment.
- Mensagens de erro são consumidas após exibição para não reaparecerem ao recriar a vista.
- O estado da UI (pesquisa, chip, ordenação) é restaurado a partir do ViewModel.
- Ficheiros temporários de fotografia são removidos ao descartar, substituir ou após publicar.
- Após publicar, o Feed é atualizado através de um sinal no `SavedStateHandle` da entrada anterior.
- SDK mínimo API 29; SDK de compilação Android 37.

## 7. Gestão de falhas e indisponibilidade

### 7.1 Falhas HTTP

Os ViewModels distinguem respostas sem sucesso de falhas de rede e expõem mensagens específicas (por exemplo, 401, 403, 413 na publicação). O detalhe apresenta uma caixa de erro com *retry*; a lista de bebidas de um autor mostra "toca para tentar novamente" quando está vazia por falha e uma mensagem breve quando já tinha dados.

### 7.2 Falhas de autenticação

Os endpoints autenticados devolvem `401`; nos `GET` públicos um token inválido é tratado como visitante. A app informa que a sessão expirou quando o Users Service responde 401. O `TokenStore` elimina tokens expirados localmente.

### 7.3 Falhas entre serviços

- Se o Drinks Service estiver indisponível, o Interactions Service regista o erro e mantém a avaliação gravada (a média fica desatualizada até à próxima avaliação).
- O Worker de notificações usa a última lista de seguidos conhecida se o Users Service falhar e faz *retry* com *backoff* exponencial em erros 5xx ou de I/O.
- Na caixa de entrada, falhas ao resolver nomes ou títulos degradam para IDs, sem bloquear a lista.
- A criação de bebidas remove o ficheiro gravado se a inserção na base de dados falhar.

### 7.4 Resiliência parcial

O sistema degrada de forma controlada em vários pontos, mas não possui mecanismos distribuídos completos:

- não existe API Gateway nem circuit breaker;
- não existem retries automáticos gerais no Retrofit;
- não existe fila de mensagens para atualizar classificações;
- não existem health checks no cliente Android;
- não existe cache offline de dados ou imagens;
- os endereços do backend estão fixos em `10.0.2.2` (emulador), em duas classes (`ApiClient` e `RetrofitClient`).

## 8. Segurança

- JWT assinado com chave partilhada (HS256) e validado por cada serviço; passwords com BCrypt.
- Chave interna separada para chamadas entre Interactions e Drinks Service, comparada em tempo constante.
- Conteúdo alcoólico bloqueado para menores (listagem, detalhe e publicação); um 404 é devolvido em vez de revelar a existência da bebida.
- Upload limitado a 5 MB; o Drinks Service valida o tipo pelo conteúdo e protege contra *path traversal* ao servir imagens.
- Autor da bebida e dos comentários vem do token, nunca do pedido.
- O desenvolvimento usa HTTP claro (`usesCleartextTraffic`) e o endereço especial do emulador.

Pontos fracos a assinalar: o avatar do Users Service é validado apenas pelo `Content-Type` enviado pelo cliente e a extensão vem do nome original; o Swagger e `/uploads/**` estão públicos; o JWT fica em `SharedPreferences` sem cifragem; não há *rate limiting*. São decisões aceitáveis num contexto académico, mas inadequadas para produção.

## 9. Testes

- **Users Service:** `UserServiceTest` (pesquisa, `findByID`) e `FollowServiceTest` (seguir a si próprio, duplicados, utilizador inexistente, deixar de seguir), com Mockito.
- **Drinks / Interactions:** testes de arranque do contexto Spring (`contextLoads`); o Drinks Service tem configuração H2 para testes.
- **Android:** apenas os testes de exemplo gerados pelo Android Studio.

## 10. Execução

1. Copiar `.env.example` para `.env` e definir valores locais.
2. `docker compose up --build` (portas 8081 users, 8082 drinks, 8083 interactions).
3. Abrir o projeto no Android Studio e correr num emulador API 29+.

## 11. Discussão crítica

### 11.1 Pontos fortes

- Separação clara entre utilizadores, bebidas e interações, com bases de dados independentes.
- Padrões Android modernos: Activity única, Fragments, ViewModel, LiveData, Navigation e ViewBinding.
- JWT validado localmente evita dependências síncronas entre serviços na maioria dos pedidos.
- Publicação usa dois recursos físicos relevantes (câmara e GPS) e adapta o processamento de imagem às limitações do dispositivo.
- Boa gestão de concorrência no cliente (cancelamento, geração de pedidos, *debounce*).
- WorkManager com restrições de rede e bateria e *deep links* nas notificações.
- Filtros, ordenação, pesquisa e paginação feitos no servidor.

### 11.2 Limitações

1. **Dependência da rede:** sem ligação não é possível consultar nem publicar; os requisitos opcionais de offline e adaptação à conectividade não foram implementados.
2. **Rede sem camadas de resiliência:** sem cache, retries uniformes ou circuit breakers; dois clientes Retrofit duplicam configuração (`ApiClient` e `RetrofitClient`), e o segundo não define *timeouts*.
3. **Configuração fixa:** `10.0.2.2` só serve o emulador.
4. **Dashboard incompleto:** pede IDs manualmente, em vez de listar automaticamente as bebidas do utilizador com os seus gráficos.
5. **Favoritos:** o ecrã mostra IDs de bebidas e exige escrever o ID; não apresenta as bebidas guardadas.
6. **Feed personalizado limitado:** não há recomendação por interesses do utilizador, apenas "Seguidos".
7. **Mensagens:** a partilha é unidirecional, sem conversação nem marcação de leitura (o campo `read` existe mas não é usado).
8. **Validações em falta:** o serviço de partilhas não confirma que o destinatário ou a bebida existem, nem que quem partilha segue o destinatário.
9. **Dados desnormalizados:** `authorUsername`, `username` dos comentários e agregados podem ficar desatualizados.
10. **Consistência eventual:** a média pode falhar após a avaliação ser gravada, sem reconciliação posterior.
11. **Avatares do Users Service** são gravados em `uploads/avatars` dentro do contentor, sem volume Docker; perdem-se ao recriar o contentor.
12. **Documentação desalinhada:** alguns exemplos nos ficheiros `docs/` diferem do código (por exemplo, `follow` descrito como 200 mas devolve 204; o `Relatorios/` contém versões antigas das mesmas especificações).
13. **Notificações por *polling*** e com intervalo mínimo de 15 minutos do WorkManager; podem atrasar-se.
14. **Testes insuficientes** nos serviços Drinks/Interactions e na app.
15. **Observabilidade:** sem métricas, tracing ou logs estruturados.

### 11.3 Melhorias potenciais

- Room para cache local e modo offline, com sincronização quando a rede voltar.
- HTTPS, armazenamento cifrado do token e renovação de sessão.
- Configuração de *hosts* por *build variant* e suporte a dispositivos reais.
- Cliente de rede único, com timeouts, retries e tratamento central de 401.
- Dashboard automático das bebidas do utilizador (estatísticas por bebida e totais).
- Favoritos com listagem das bebidas e navegação para o detalhe.
- Feed personalizado por categorias e avaliações; ordenação por comentários.
- Atualização assíncrona da média por fila/evento; reconciliação periódica.
- Push (FCM) em vez de *polling*.
- Volume Docker para avatares, validação do tipo de ficheiro por conteúdo e *rate limiting*.
- Mais testes: ViewModels, contrato entre serviços e fluxo ponta a ponta no dispositivo.

## 12. Conclusão

O Drynks implementa uma solução móvel distribuída coerente para um catálogo social de bebidas: três microsserviços independentes, uma app Android estruturada em MVVM e um conjunto relevante de funcionalidades sociais (perfis, seguidores, feed de seguidos, partilhas, notificações). A maioria dos requisitos obrigatórios do enunciado está coberta; as lacunas principais são o dashboard automático das estatísticas do utilizador, a personalização do feed por interesses, o uso de mais sensores e os requisitos opcionais de funcionamento offline e adaptação à conectividade.

A solução é adequada a demonstração local e académica. Uma implantação real exigiria cache offline, HTTPS, configuração dinâmica de endereços, mecanismos robustos de retry e consistência, observabilidade e uma estratégia segura para credenciais e ficheiros enviados.
