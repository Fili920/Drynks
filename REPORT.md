# Relatório Técnico — Drynks

## 1. Apresentação da aplicação

O **Drynks** é uma aplicação Android para descoberta, publicação e avaliação de receitas de bebidas. O utilizador pode consultar bebidas por categoria, pesquisa, data ou popularidade, publicar novas receitas com fotografia e localização opcional, comentar, avaliar e organizar favoritos.

A aplicação também fornece uma rede social baseada em perfis e seguidores. Os utilizadores registam-se e iniciam sessão, seguem outras contas e recebem notificações periódicas sobre novas bebidas publicadas pelas pessoas que seguem.

### 1.1 Objetivos

- Centralizar receitas de bebidas em diferentes categorias.
- Permitir publicação de conteúdo por utilizadores autenticados.
- Apoiar a descoberta através de pesquisa, filtros, ordenação e feed.
- Promover interação por comentários, avaliações, favoritos e partilhas.
- Restringir conteúdo alcoólico a utilizadores maiores de idade.
- Disponibilizar notificações sobre novas bebidas sem manter uma ligação contínua ao servidor.
- Demonstrar uma arquitetura móvel distribuída baseada em microsserviços.

### 1.2 Funcionalidades

| Área | Funcionalidades |
|---|---|
| Conta | Registo, login, perfil, atualização de descrição, pesquisa de utilizadores e seguimentos |
| Feed | Pesquisa, filtros por categoria, ordenação por data/avaliação/vistas e carregamento paginado |
| Bebidas | Visualização de detalhe, publicação com foto, descrição, ingredientes, passos e coordenadas |
| Multimédia | Câmara traseira, escolha da galeria, redimensionamento de imagens e carregamento de fotografias |
| Interações | Comentários, avaliação de 1 a 5 estrelas, favoritos organizados em listas e partilhas |
| Localização | Consulta da posição aproximada ou precisa e abertura da localização numa aplicação de mapas |
| Notificações | Worker periódico de 15 minutos para bebidas novas de autores seguidos |
| Estatísticas | Média e número de avaliações, contagem de visualizações e estatísticas públicas |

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

O Docker Compose inicia as três bases PostgreSQL e os respetivos serviços. O `depends_on` garante apenas a ordem básica de arranque: as bases aguardam por readiness e o serviço de interações aguarda pelo arranque do serviço de bebidas.

### 2.1 Separação de responsabilidades

- **Users Service:** identidade, autenticação JWT, perfis e relação de seguidores.
- **Drinks Service:** catálogo, pesquisa, filtros, publicação, imagens, classificações agregadas e contagem de visualizações.
- **Interactions Service:** comentários, avaliações, listas de favoritos, partilhas e estatísticas.
- **Android app:** interface, navegação, estado de apresentação, armazenamento local do JWT e consulta HTTP.

## 3. Arquitetura Android

### 3.1 Activity principal

A aplicação contém uma única Activity: [MainActivity](class://com.example.drynks.MainActivity). A Activity configura a interface Material, aplica os insets de edge-to-edge, solicita permissões locais/notificações e hospeda o gráfico de navegação. Os destinos são implementados como Fragments.

```mermaid
flowchart TD
    A[MainActivity] --> B[NavHostFragment]
    B --> C[FeedFragment]
    B --> D[DetailFragment]
    B --> E[PublishFragment]
    B --> F[FavoritesFragment]
    B --> G[InboxFragment]
    B --> H[DashboardFragment]
    A --> I[BottomNavigation]
    A --> J[ActionBar / NavigationUI]
    A --> K[Permissões locais e notificações]
```

### 3.2 MVVM dos destinos principais

#### Feed

```mermaid
flowchart LR
    V[FeedFragment] -->|observa LiveData| VM[FeedViewModel]
    VM -->|chama| API[DrinksApi]
    API -->|Retrofit| S[Drinks Service]
    S -->|DrinkSummary| API
    API -->|Callback| VM
    VM -->|lista, loading, erro| V
```

O [FeedViewModel](class://com.example.drynks.drinks.viewmodel.FeedViewModel) mantém filtros, página, pedidos concorrentes e a lista atual. O Fragment aplica debounce à pesquisa e restaura os widgets a partir do estado do ViewModel.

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

A publicação utiliza CameraX para a pré-visualização e captura, `ActivityResultContracts` para a galeria e localização Google Play Services. O ficheiro e os campos são enviados como `multipart/form-data`.

#### Detalhe

```mermaid
flowchart LR
    V[DetailFragment] --> DVM[DetailViewModel]
    V --> IVM[InteractionsViewModel]
    DVM --> DA[DrinksApi]
    IVM --> R[InteractionsRepository]
    R --> IA[InteractionsApi]
    R --> DA
    DA --> DS[Drinks Service]
    IA --> IS[Interactions Service]
    DS --> DVM
    IS --> IVM
    DVM -->|detalhe / loading / erro| V
    IVM -->|comentários / mensagem| V
```

O detalhe combina dados da bebida vindos do Drinks Service com comentários vindos do Interactions Service. A avaliação é feita pelo ViewModel de interações e, após sucesso, o detalhe é recarregado para mostrar o agregado atualizado.

#### Favoritos, partilhas e dashboard

```mermaid
flowchart LR
    F[FavoritesFragment] --> IVM[InteractionsViewModel]
    I[InboxFragment] --> IVM
    Dash[DashboardFragment] --> IVM
    IVM --> R[InteractionsRepository]
    R --> IA[InteractionsApi]
    IA --> IS[Interactions Service]
```

Os três destinos utilizam `InteractionsViewModel` e `InteractionsRepository` como camada comum de apresentação e acesso à API. O repositório acrescenta também o Drinks API sempre que necessita de dados completos de bebidas.

### 3.3 Camada de rede e sessão

Retrofit está configurado em `RetrofitClient` e `ApiClient`. Um interceptor do OkHttp lê o JWT local e adiciona `Authorization: Bearer <token>` automaticamente às chamadas.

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

Os ViewModels não persistem o estado em Room; a persistência principal é remota em PostgreSQL. O estado de sessão usa `SharedPreferences` através de `AuthStore`/`TokenStore`.

## 4. Microsserviços

### 4.1 Users Service

**Responsabilidade:** identidade, autenticação, perfil e rede de seguidores.

```mermaid
erDiagram
    USER {
        bigint id PK
        string username UK
        string password
        date birthDate
        string description
        string profilePictureUrl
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

O JWT inclui `sub`, `userId` e `isAdult`. O cálculo de `isAdult` deriva da data de nascimento. A password é armazenada pelo serviço de autenticação, não no cliente.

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

As imagens são guardadas num volume Docker, não na base de dados. `authorUsername` é desnormalizado na entidade para evitar uma chamada ao Users Service em cada listagem. O serviço valida o JWT localmente e aplica filtros de idade e autorização.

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

Existe uma restrição única para cada par utilizador/bebida em `ratings`, impedindo avaliações duplicadas. Cada lista de favoritos é propriedade de um `userId`, e os itens são únicos por par `listId/drinkId`.

## 5. Orquestração entre componentes

```mermaid
flowchart TD
    U[Utilizador Android] -->|login| US[Users Service]
    US -->|JWT| U
    U -->|pesquisa / detalhe / publicação| DS[Drinks Service]
    DS --> DBD[(drinks_db)]
    DS --> UP[/uploads/]
    U -->|comentários / avaliação / favoritos / partilhas| IS[Interactions Service]
    IS --> DBI[(interactions_db)]
    IS -->|PUT interno de rating| DS
    US --> DBU[(users_db)]
```

### 5.1 Fluxos principais

1. **Login:** o Android envia credenciais ao Users Service, recebe o JWT e guarda-o localmente.
2. **Descoberta:** o Android consulta o Drinks Service com filtros, categoria e paginação.
3. **Publicação:** CameraX ou galeria produz um ficheiro; o Android envia campos e imagem; o Drinks Service valida o JWT e o conteúdo.
4. **Interação:** o Interactions Service valida o JWT e grava comentários, avaliações, favoritos ou partilhas.
5. **Atualização da média:** uma avaliação grava-se no Interactions Service e este tenta atualizar o agregado no Drinks Service através de uma chave interna.
6. **Notificação:** o WorkManager consulta periodicamente os utilizadores seguidos e, em seguida, o catálogo de bebidas recentes.

## 6. Características e limitações móveis

### 6.1 Recursos do dispositivo

- **Câmara:** CameraX permite obter imagens com resolução limitada a 1600×1200 e qualidade JPEG 80.
- **Galeria:** o `Photo Picker` importa somente imagens e aplica redimensionamento máximo no Android.
- **Localização:** utiliza baixa precisão de forma balanceada, tornando o pedido menos exigente em bateria.
- **Notificações:** são pedidas apenas em Android 13 ou posterior e dependem da autorização do utilizador.
- **Rede local:** em Android 37 é solicitada a permissão de rede local antes de inicializar o conteúdo; a sua ausência mostra orientação para abrir as definições.
- **Edge-to-edge:** o layout recebe os insets das barras de sistema.

### 6.2 Performance e armazenamento

- A feed usa paginação de 20 itens e deteta o fim da lista.
- A pesquisa é atrasada por 400 ms para reduzir pedidos.
- A imagem da publicação é processada em executor de I/O e a interface é atualizada na thread principal.
- Os resultados HTTP são convertidos em novas listas para permitir uma atualização correta por DiffUtil.
- Não existe cache Room ou offline; os dados são consultados a partir da rede.
- WorkManager é usado em vez de um serviço em foreground, reduzindo consumo de bateria.
- WorkManager só executa com rede disponível e bateria não baixa.

### 6.3 Ciclo de vida e configuração

- `LiveData` e `ViewModel` mantêm estado de apresentação sem o reconstruir em cada alteração do Fragment.
- Chamadas Retrofit são canceladas quando a feed é substituída por uma pesquisa ou filtro.
- O estado de UI é restaurado quando o utilizador volta ao feed.
- Os ficheiros temporários capturados são removidos quando substituídos ou quando a vista é destruída.
- O Android 37 é usado como SDK de compilação, e o SDK mínimo declarado é API 29.

## 7. Gestão de falhas e indisponibilidade

### 7.1 Falhas HTTP

Os ViewModels distinguem respostas sem sucesso de falhas de rede e expõem mensagens ao Fragment. O feed informa erros de servidor pelo código HTTP e falhas de ligação com uma mensagem de rede; o detalhe apresenta uma caixa de erro com possibilidade de retry.

### 7.2 Falhas de autenticação

Sessões inválidas ou expiradas são tratadas pela própria resposta HTTP. Os endpoints autenticados podem devolver `401`, enquanto operações públicas podem esconder conteúdo ou funcionar como visitante. O utilizador pode limpar ou substituir o JWT através da opção de sessão da Activity.

### 7.3 Falhas entre serviços

- O serviço de interações tenta atualizar a média no Drinks Service.
- Se o Drinks Service estiver indisponível, a interações registra o erro e não falha a gravação da avaliação.
- O Worker de notificações pode usar uma última lista conhecida de autores seguidos se o Users Service estiver indisponível.
- Erros 5xx ou falhas de I/O no Worker levam a uma nova tentativa com backoff exponencial.
- Uma consulta HTTP de bebidas pode ser marcada como `failure` para respostas não recuperáveis.

### 7.4 Resiliência parcial

O sistema possui degradação controlada em alguns pontos, mas não contém mecanismos distribuídos completos:

- não existe API Gateway ou circuit breaker;
- não existem retries automáticos gerais no Retrofit;
- não existe fila de mensagens para atualizar classificações;
- não existem health checks do cliente Android;
- não existe cache offline para dados ou imagens;
- a ligação ao backend local é fixa em `10.0.2.2`, adequada ao emulador, mas não a todos os dispositivos reais.

## 8. Segurança

- JWT assinado com chave partilhada e validado por cada serviço.
- Chave interna separada para chamadas entre Drinks Service e Interactions Service.
- Conteúdo alcoólico bloqueado para utilizadores não adultos.
- Upload limitado a 5 MB no Drinks Service.
- A API verifica o conteúdo da imagem em vez de confiar apenas na extensão.
- Coordenadas são validadas apenas quando ambas são enviadas.
- O desenvolvimento usa HTTP claro e o endereço especial do emulador.

Estas decisões são adequadas a um ambiente académico, mas para produção exigem HTTPS, gestão segura de segredos, renovação de tokens e maior proteção das infraestruturas.

## 9. Discussão crítica

### 9.1 Pontos fortes

- Separação clara entre utilizadores, bebidas e interações.
- Bases independentes por serviço, reduzindo acoplamento de dados.
- Uso de padrões conhecidos no Android: Activity, Fragment, ViewModel, LiveData e Navigation.
- JWT evita dependência entre a maioria das validações e o Users Service.
- Publicação inclui vários recursos físicos relevantes do dispositivo.
- WorkManager é apropriado para notificações assíncronas com controlo de bateria e rede.
- Paginação, filtros no servidor e processamento de imagens evitam trabalhos desnecessários no cliente.

### 9.2 Limitações

1. **Dependência da rede:** o utilizador não pode consultar dados ou publicar sem comunicação com o backend.
2. **Arquitetura simples de rede:** não há cache, retries uniformes, circuit breakers ou fallback centralizado.
3. **Configuração fixa:** `10.0.2.2` funciona no emulador, mas não é uma configuração portável para dispositivos reais.
4. **Segurança local:** o JWT é armazenado em SharedPreferences sem indícios de proteção específica adicional.
5. **HTTP claro:** as imagens e APIs trafegam sem TLS no ambiente atual.
6. **Dados desnormalizados:** `authorUsername` e dados agregados podem ficar desatualizados se outros serviços falharem.
7. **Orquestração eventual:** a atualização da média pode falhar após uma avaliação ser guardada.
8. **Cobertura técnica:** existem poucos testes unitários e instrumentados além dos exemplos gerados pelo Android Studio.
9. **Notificações:** o Worker usa polling em vez de push e pode perder atualizações temporais em certas falhas.
10. **Interface de utilizadores:** os perfis e relações existem no backend, mas a app não expõe todas as operações descritas pela API.
11. **Imagens:** não há CDN, transformação remota, limpeza automática ou backup de volume documentado.
12. **Observabilidade:** o sistema não possui métricas distribuídas, tracing ou agregação estruturada de logs.

### 9.3 Melhorias potenciais

- Introduzir Room para cache local e suporte offline.
- Migrar a autenticação para HTTPS e Credential Manager ou sistema mais seguro.
- Usar DataStore com criptografia apropriada e tokens com renovação.
- Adicionar configuração de ambiente para hosts e permitir dispositivos físicos.
- Implementar Retry-After, timeouts maiores ou menores conforme o endpoint e circuit breakers.
- Criar API Gateway, autenticação centralizada e observabilidade distribuída.
- Substituir a atualização interna de rating por uma fila ou transação/evento assíncrono.
- Publicar num sistema push com WorkManager ou Firebase Messaging para notificações em tempo real.
- Melhorar tratamento de estados vazios, loading por ecrã, conflitos e reautenticação.
- Completar a interface dos perfis, seguidores e pesquisa de utilizadores.
- Aumentar testes de ViewModel, integração dos microsserviços e fluxo end-to-end no dispositivo.
- Adicionar migrações de base de dados, versionamento da API e testes de contrato.
- Persistir e limpar notificações, imagens temporárias e dados locais com políticas explícitas.

## 10. Conclusão

O Drynks apresenta uma solução móvel distribuída coerente para um catálogo social de bebidas. A arquitetura separa identidade, conteúdo e interações, e usa padrões Android modernos para navegação, estado e tarefas periódicas. As principais decisões de segurança e limites de idade são implementadas em múltiplas camadas.

Apesar disso, a solução permanece adequada sobretudo a demonstração local ou académica. Uma implantação real exigiria cache offline, HTTPS, configuração dinâmica, mecanismos robustos de retry e consistência, observabilidade e uma estratégia segura para armazenamento e renovação de credenciais.
