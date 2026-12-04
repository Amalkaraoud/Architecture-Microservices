# Architecture Microservices

Travaux pratiques du module **Architecture MicroServices** (Master professionnel systèmes, réseaux et cloud computing, Faculté des sciences de Sfax, filière MPSRCC1, 2026-2027), réalisés par **Amal Karaoud**. Sept TP, chacun dans son dossier avec son README détaillé (commandes, captures, résultats de validation) ; le TP7 existe en deux variantes, **TP7 — Gemini** et **TP7 — Groq**, qui ne diffèrent que par le fournisseur d'IA.

## Le fil conducteur

Le TP1 pose un principe de conception, l'injection de dépendances. À partir du TP2, **une même application, la « Calculatrice »** (somme, soustraction, produit, division, puis historique des opérations) est reprise et enrichie à chaque TP :

1. **TP2** : une calculatrice en service web REST unique (JAX-RS, Tomcat).
2. **TP3** : elle est découpée en deux microservices Spring Boot, `calcul-service` et `historique-service`, qui s'appellent en HTTP.
3. **TP4** : on ajoute l'infrastructure Spring Cloud autour d'eux : annuaire Eureka, passerelle, appel par nom avec OpenFeign.
4. **TP5** : la configuration sort des microservices pour être servie par un dépôt Git (Config Server).
5. **TP6** : l'appel de `historique-service` vers `calcul-service` passe de HTTP/REST à gRPC.
6. **TP7** : un assistant en langage naturel pilote ces mêmes microservices à travers le protocole MCP, avec **Gemini** (TP7 — Gemini) ou avec **Groq** (TP7 — Groq).

## Navigation, du TP1 au TP7

| TP | Objectif | Technologies principales | Résultat obtenu | Dossier |
|---|---|---|---|---|
| 1 | Comprendre l'inversion de contrôle et l'injection de dépendances | Java 17, Maven, Spring Framework | Les quatre façons d'assembler `IDao` / `IMetier` (manuelle, fichier de configuration, XML Spring, annotations), même résultat `21.0` | [TP1-MS](./TP1-MS/README.md) |
| 2 | Exposer la calculatrice en service web REST | JAX-RS (Jersey), Tomcat 10.1, JSON | Service `RestWebApp` : quatre calculs et ressource `operations` (POST, GET, PUT, DELETE) | [TP2-MS](./TP2-MS/README.md) |
| 3 | Passer au microservice et le diviser en deux | Spring Boot, REST, JSON | `calcul-service` (8081) et `historique-service` (8082) qui communiquent en HTTP | [TP3-MS](./TP3-MS/README.md) |
| 4 | Découvrir, router et répartir les services | Spring Cloud : Eureka, Gateway, OpenFeign, LoadBalancer ; Swagger UI | Annuaire (8761), deux instances de calcul (8081, 8083), passerelle unique (8888) | [TP4-MS](./TP4-MS/README.md) |
| 5 | Centraliser la configuration | Spring Cloud Config, Git, profils `dev` / `prod`, Actuator | `config-service` (9999) sur un dépôt Git, rechargement à chaud par `/actuator/refresh` | [TP5-MS](./TP5-MS/README.md) |
| 6 | Remplacer HTTP par gRPC entre microservices | Spring gRPC, Protocol Buffers, Postman | `calcul-service` expose un serveur gRPC (ports 9091 / 9093), `historique-service` l'appelle en alternant les instances | [TP6-MS](./TP6-MS/README.md) |
| 7 — Gemini | Faire piloter les microservices par un LLM Gemini | Spring AI, MCP, Gemini (`gemini-2.5-flash`) | Agent `assistant-service` (8090) qui appelle 7 outils MCP derrière la passerelle ; [démonstration](./TP7-MS/README.md#résultats-finaux) | [TP7-MS](./TP7-MS/README.md) |
| 7 — Groq | Même TP avec un modèle ouvert exécuté par Groq | Spring AI, MCP, Groq (`openai/gpt-oss-20b`) | Même agent et mêmes 7 outils MCP ; [démonstration](./TP7-MS-VGroq/README.md#4-démonstration) | [TP7-MS-VGroq](./TP7-MS-VGroq/README.md) |

## Du TP6 au TP7

Le TP7 part du projet du TP6 et conserve ses cinq programmes : `eureka-service`, `config-service`, `calcul-service` (deux instances), `historique-service` et `gateway-service`. Leur API REST, le gRPC et la configuration centralisée sont conservés.

| Repris du TP6 | Ajouté par le TP7 |
|---|---|
| Eureka, Config Server et dépôt de configuration (qui gagne des propriétés) | `assistant-service` (8090) : agent Spring AI branché sur Gemini ou sur Groq, mémoire de conversation, `GET /chat` et `GET /outils` |
| `calcul-service` : REST et gRPC inchangés | `calcul-service` devient aussi un **serveur MCP** : 4 outils (`somme`, `soustraction`, `produit`, `division`) |
| `historique-service` : REST et appel gRPC vers le calcul inchangés | `historique-service` devient aussi un serveur MCP : 3 outils (`enregistrerOperation`, `listerOperations`, `lireOperation`) |
| `gateway-service` et ses routes dynamiques | L'agent et les serveurs MCP sont atteints **par la passerelle** ; traces Spring AI activables à chaud |

L'utilisateur n'appelle donc plus une API : il écrit en français (« Combien font 8 plus 2 ? », « Enregistre ce calcul dans l'historique »), le modèle choisit l'outil MCP, et l'appel gRPC du TP6 sert toujours à l'enregistrement dans l'historique. Les réponses d'un LLM pouvant varier d'une exécution à l'autre, le README de chaque variante rapporte celles d'une exécution réelle.

## TP7 : deux variantes, Gemini et Groq

Les deux variantes ont la même architecture : mêmes sept programmes, mêmes sept outils MCP, même passerelle. Seuls diffèrent le fournisseur d'IA, le starter Spring AI de `assistant-service`, la clé d'API et le modèle. `eureka-service` et `gateway-service` sont identiques (au commentaire près). Les autres modules ne diffèrent que par des détails : commentaires, chemin par défaut du dépôt de configuration dans `config-service` (`CONFIG_REPO_URI`, absolu côté Gemini, relatif au dossier de lancement côté Groq) et, côté Groq, la description de l'outil `enregistrerOperation` et une garde « historique plein ».

| | **TP7 — Gemini** | **TP7 — Groq** |
|---|---|---|
| Fournisseur | Google, API Gemini Developer (Google AI Studio) | Groq (GroqCloud), API compatible OpenAI |
| Starter Spring AI | `spring-ai-starter-model-google-genai` | `spring-ai-starter-model-openai` |
| Modèle configuré par défaut | `gemini-2.5-flash` (`spring.ai.google.genai.chat.model`, dépôt de configuration) | `openai/gpt-oss-20b` (`spring.ai.openai.chat.model`, dépôt de configuration, commit `3d5fe44`) |
| Autre identifiant relevé | `gemini-3.5-flash-lite` : champ `model` de la réponse dans la trace DEBUG de la démonstration (`TP7-MS/logs/e1-debug-assistant-service.log`), alors que la propriété vaut `gemini-2.5-flash` ; l'écart n'est pas expliqué dans le dossier | `openai/gpt-oss-120b` : modèle recommandé par l'énoncé, remplacé par le 20b car son quota gratuit (200 000 jetons par jour) était épuisé ; il se rétablit en changeant cette seule ligne |
| Modèle des captures | Propriété configurée `gemini-2.5-flash` (capture de la propriété effective lue sur le Config Server) ; voir la ligne précédente pour le champ de réponse | `openai/gpt-oss-20b` pour D.8, D.2, D.4 et F |
| Adresse de l'API | gérée par le SDK Google GenAI | `https://api.groq.com/openai/v1` (`spring.ai.openai.base-url`) |
| Température | 0,2 | 0,2 |
| Clé d'API (variable d'environnement) | `GEMINI_API_KEY` | `GROQ_API_KEY` |
| Dossier | [`TP7-MS`](./TP7-MS) | [`TP7-MS-VGroq`](./TP7-MS-VGroq) |
| Instructions de lancement | [Démarrage rapide](./TP7-MS/README.md#démarrage-rapide) | [Configuration, lancement, reproduction](./TP7-MS-VGroq/README.md#3-configuration-lancement-reproduction) |
| Démonstration | [Résultats finaux](./TP7-MS/README.md#résultats-finaux) et [D.8, dix questions](./TP7-MS/README.md#d8--dix-questions) | [Démonstration](./TP7-MS-VGroq/README.md#4-démonstration) et [D.8, premier dialogue](./TP7-MS-VGroq/README.md#42-d8--premier-dialogue-avec-lagent) |
| Réponses aux questions | [REPONSES.md](./TP7-MS/REPONSES.md) | [README, section 5](./TP7-MS-VGroq/README.md#5-réponses-aux-questions) |
| Dépôt d'origine | [Amalkaraoud/TP7-MS-VGemini](https://github.com/Amalkaraoud/TP7-MS-VGemini) | [Amalkaraoud/TP7-MS-VGroq](https://github.com/Amalkaraoud/TP7-MS-VGroq), commit importé `4172bed` |

Les deux variantes sont autonomes (chacune a son `pom.xml` racine, ses six modules, son archive `calculatrice-config-repo.zip` et ses ports) : on lance l'une ou l'autre, pas les deux en même temps (mêmes ports).

### Évolution de l'architecture jusqu'au TP7 — Gemini

```mermaid
%%{init: {'theme':'base','themeVariables':{'background':'#ffffff','primaryColor':'#ffffff','primaryTextColor':'#000000','primaryBorderColor':'#000000','lineColor':'#000000','secondaryColor':'#ffffff','tertiaryColor':'#ffffff','clusterBkg':'#ffffff','clusterBorder':'#000000','edgeLabelBackground':'#ffffff','fontFamily':'Arial, sans-serif','fontSize':'14px'}}}%%
flowchart TB
  subgraph FOND[" "]
    direction TB
    U["Utilisateur<br/>Swagger UI de la passerelle"]
    GW["gateway-service :8888<br/>routes dynamiques (TP4)"]
    subgraph INFRA["Infrastructure Spring Cloud"]
      direction LR
      EU["eureka-service :8761<br/>annuaire (TP4)"]
      CF["config-service :9999<br/>Config Server (TP5)"]
      GIT[("calculatrice-config-repo<br/>dépôt Git (TP5)")]
    end
    subgraph MS["Microservices"]
      direction TB
      AS["assistant-service :8090<br/>Spring AI : ChatClient, mémoire, client MCP (TP7)"]
      HI["historique-service :8082<br/>REST (TP3) · MCP (TP7)<br/>client gRPC (TP6)"]
      CA["calcul-service :8081 et :8083<br/>REST (TP3) · gRPC 9091 / 9093 (TP6) · MCP (TP7)"]
    end
    IA{"Google : API Gemini Developer<br/>gemini-2.5-flash"}
    U -->|"1 · REST GET /assistant-service/chat"| GW
    GW -->|"2 · REST (lb://ASSISTANT-SERVICE)"| AS
    AS -->|"3 · HTTPS, SDK Google GenAI : question et 7 outils"| IA
    IA -.->|"4 · demande d'appel d'outil"| AS
    AS -->|"5 · MCP tools/call (POST /historique-service/mcp)"| GW
    GW -->|"6 · MCP HTTP POST /mcp (lb://HISTORIQUE-SERVICE)"| HI
    HI -->|"7 · gRPC Calculer (instance et grpc.port lus dans Eureka)"| CA
    CA -.->|"8 · réponse gRPC"| HI
    HI -.->|"9 · résultat MCP"| GW
    GW -.->|"9 · résultat MCP"| AS
    AS -->|"10 · HTTPS, SDK Google GenAI : résultat de l'outil"| IA
    IA -.->|"11 · réponse rédigée"| AS
    AS -.->|"12 · REST 200"| GW
    GW -.->|"12 · REST 200"| U
    GW -.->|"routes dynamiques"| EU
    MS -.->|"inscription et découverte"| EU
    MS -.->|"configuration au démarrage"| CF
    CF -.-> GIT
  end
  classDef noeud fill:#ffffff,stroke:#000000,color:#000000,stroke-width:1.5px
  class U,GW,EU,CF,GIT,AS,HI,CA,IA noeud
  style FOND fill:#ffffff,stroke:#000000,color:#000000
  style INFRA fill:#ffffff,stroke:#000000,color:#000000
  style MS fill:#ffffff,stroke:#000000,color:#000000
  linkStyle default stroke:#000000,color:#000000
```

Légende : trait plein = requête (aller), trait pointillé = réponse, retour ou liaison d'infrastructure. Numéros 1 à 12 = parcours de « Enregistre la somme de 1 et 2 » ; pour un calcul simple (« Combien font 8 plus 2 ? »), les étapes 5 à 9 visent `calcul-service` directement (MCP, outil `somme`) et la gRPC (7 et 8) n'intervient pas.

| TP | Apport | Rôle dans l'architecture finale |
|---|---|---|
| [TP1](./TP1-MS/README.md) | Inversion de contrôle et injection de dépendances (Spring) | Principe de conception repris par toutes les classes Spring des TP suivants (services, contrôleurs, clients injectés) |
| [TP2](./TP2-MS/README.md) | Service web REST « Calculatrice » (JAX-RS, Tomcat) | Origine de l'API des quatre calculs et de la ressource `operations` |
| [TP3](./TP3-MS/README.md) | Découpage en deux microservices Spring Boot en HTTP | `calcul-service` (8081) et `historique-service` (8082) : le découpage métier conservé jusqu'au TP7 |
| [TP4](./TP4-MS/README.md) | Eureka, Spring Cloud Gateway, OpenFeign, LoadBalancer, Swagger UI | Annuaire (8761), passerelle (8888) à routes dynamiques, deux instances de `calcul-service` ; le README du TP4 documente ces éléments (son dossier de sources est vide dans ce dépôt) |
| [TP5](./TP5-MS/README.md) | Config Server (9999) sur un dépôt Git, Actuator `refresh` | `config-service` : le modèle d'IA, les connexions MCP et les paramètres des serveurs MCP vivent dans le dépôt de configuration |
| [TP6](./TP6-MS/README.md) | gRPC et Protocol Buffers | Appel `historique-service` → `calcul-service` en gRPC (`CalculGrpcClient`, port lu dans la métadonnée Eureka `grpc.port`) |
| [TP7 — Gemini](./TP7-MS/README.md) | Spring AI, serveurs MCP (`calcul-service`, `historique-service`), `assistant-service` branché sur Gemini | Un LLM choisit l'outil MCP à appeler à partir d'une phrase en français ; les microservices du TP6 font le calcul et l'enregistrement |

### Évolution de l'architecture jusqu'au TP7 — Groq

```mermaid
%%{init: {'theme':'base','themeVariables':{'background':'#ffffff','primaryColor':'#ffffff','primaryTextColor':'#000000','primaryBorderColor':'#000000','lineColor':'#000000','secondaryColor':'#ffffff','tertiaryColor':'#ffffff','clusterBkg':'#ffffff','clusterBorder':'#000000','edgeLabelBackground':'#ffffff','fontFamily':'Arial, sans-serif','fontSize':'14px'}}}%%
flowchart TB
  subgraph FOND[" "]
    direction TB
    U["Utilisateur<br/>Swagger UI de la passerelle"]
    GW["gateway-service :8888<br/>routes dynamiques (TP4)"]
    subgraph INFRA["Infrastructure Spring Cloud"]
      direction LR
      EU["eureka-service :8761<br/>annuaire (TP4)"]
      CF["config-service :9999<br/>Config Server (TP5)"]
      GIT[("calculatrice-config-repo<br/>dépôt Git (TP5)")]
    end
    subgraph MS["Microservices"]
      direction TB
      AS["assistant-service :8090<br/>Spring AI : ChatClient, mémoire, client MCP (TP7)"]
      HI["historique-service :8082<br/>REST (TP3) · MCP (TP7)<br/>client gRPC (TP6)"]
      CA["calcul-service :8081 et :8083<br/>REST (TP3) · gRPC 9091 / 9093 (TP6) · MCP (TP7)"]
    end
    IA{"Groq : GroqCloud, API compatible OpenAI<br/>openai/gpt-oss-20b"}
    U -->|"1 · REST GET /assistant-service/chat"| GW
    GW -->|"2 · REST (lb://ASSISTANT-SERVICE)"| AS
    AS -->|"3 · HTTPS, API OpenAI de Groq : question et 7 outils"| IA
    IA -.->|"4 · demande d'appel d'outil"| AS
    AS -->|"5 · MCP tools/call (POST /historique-service/mcp)"| GW
    GW -->|"6 · MCP HTTP POST /mcp (lb://HISTORIQUE-SERVICE)"| HI
    HI -->|"7 · gRPC Calculer (instance et grpc.port lus dans Eureka)"| CA
    CA -.->|"8 · réponse gRPC"| HI
    HI -.->|"9 · résultat MCP"| GW
    GW -.->|"9 · résultat MCP"| AS
    AS -->|"10 · HTTPS, API OpenAI de Groq : résultat de l'outil"| IA
    IA -.->|"11 · réponse rédigée"| AS
    AS -.->|"12 · REST 200"| GW
    GW -.->|"12 · REST 200"| U
    GW -.->|"routes dynamiques"| EU
    MS -.->|"inscription et découverte"| EU
    MS -.->|"configuration au démarrage"| CF
    CF -.-> GIT
  end
  classDef noeud fill:#ffffff,stroke:#000000,color:#000000,stroke-width:1.5px
  class U,GW,EU,CF,GIT,AS,HI,CA,IA noeud
  style FOND fill:#ffffff,stroke:#000000,color:#000000
  style INFRA fill:#ffffff,stroke:#000000,color:#000000
  style MS fill:#ffffff,stroke:#000000,color:#000000
  linkStyle default stroke:#000000,color:#000000
```

Légende : trait plein = requête (aller), trait pointillé = réponse, retour ou liaison d'infrastructure. Numéros 1 à 12 = parcours de « Enregistre la somme de 1 et 2 » ; pour un calcul simple (« Combien font 8 plus 2 ? »), les étapes 5 à 9 visent `calcul-service` directement (MCP, outil `somme`) et la gRPC (7 et 8) n'intervient pas.

| TP | Apport | Rôle dans l'architecture finale |
|---|---|---|
| [TP1](./TP1-MS/README.md) | Inversion de contrôle et injection de dépendances (Spring) | Principe de conception repris par toutes les classes Spring des TP suivants (services, contrôleurs, clients injectés) |
| [TP2](./TP2-MS/README.md) | Service web REST « Calculatrice » (JAX-RS, Tomcat) | Origine de l'API des quatre calculs et de la ressource `operations` |
| [TP3](./TP3-MS/README.md) | Découpage en deux microservices Spring Boot en HTTP | `calcul-service` (8081) et `historique-service` (8082) : le découpage métier conservé jusqu'au TP7 |
| [TP4](./TP4-MS/README.md) | Eureka, Spring Cloud Gateway, OpenFeign, LoadBalancer, Swagger UI | Annuaire (8761), passerelle (8888) à routes dynamiques, deux instances de `calcul-service` ; le README du TP4 documente ces éléments (son dossier de sources est vide dans ce dépôt) |
| [TP5](./TP5-MS/README.md) | Config Server (9999) sur un dépôt Git, Actuator `refresh` | `config-service` : le modèle d'IA, les connexions MCP et les paramètres des serveurs MCP vivent dans le dépôt de configuration |
| [TP6](./TP6-MS/README.md) | gRPC et Protocol Buffers | Appel `historique-service` → `calcul-service` en gRPC (`CalculGrpcClient`, port lu dans la métadonnée Eureka `grpc.port`) |
| [TP7 — Groq](./TP7-MS-VGroq/README.md) | Spring AI, serveurs MCP (`calcul-service`, `historique-service`), `assistant-service` branché sur Groq | Même rôle que la variante Gemini : seul le fournisseur d'IA, son API et le modèle changent |

## Exécuter un TP

Prérequis communs : JDK 17 ou plus, Maven 3.9+ (celui d'IntelliJ IDEA convient), Git, et les ports du TP libres. Les TP4 à TP7 réunissent plusieurs programmes dans un projet Maven ; les TP5 à TP7 lisent leur configuration dans le dépôt Git fourni dans `calculatrice-config-repo.zip`, à décompresser puis à indiquer par la variable `CONFIG_REPO_URI`. Le TP7 demande en plus une clé d'API : `GEMINI_API_KEY` pour **TP7 — Gemini**, `GROQ_API_KEY` pour **TP7 — Groq** (variable d'environnement, jamais écrite dans le dépôt).

    # exemple avec le TP7 — Gemini (la procédure de chaque TP est dans son README)
    git clone https://github.com/Amalkaraoud/Architecture-Microservices.git
    cd Architecture-Microservices/TP7-MS
    mvn clean package -DskipTests

    # TP7 — Groq : même procédure dans son dossier
    cd ../TP7-MS-VGroq
    mvn clean package -DskipTests

L'ordre de démarrage des programmes, les commandes détaillées, les captures et les résultats de validation sont dans le README de chaque TP (liens du tableau ci-dessus).

## Index et dépôts d'origine

Chaque TP existe aussi dans son dépôt d'origine ; les dossiers ici en sont des copies avec leur historique Git. `TP7-MS` (Gemini) provient du dépôt `TP7-MS-VGemini` ; `TP7-MS-VGroq` (Groq) est une copie des fichiers du dépôt `TP7-MS-VGroq` au commit `4172bed`, sans son historique Git.

<!-- TP-INDEX:START -->
| TP | Thème | Technologies | Dépôt d'origine |
|----|-------|--------------|-----------------|
| [TP1-MS](./TP1-MS) | Inversion de Contrôle et Injection de Dépendances | Java, Maven, Spring | [Amalkaraoud/TP1-MS](https://github.com/Amalkaraoud/TP1-MS) |
| [TP2-MS](./TP2-MS) | REST : service web « Calculatrice » avec JAX-RS et Tomcat | Java, JAX-RS, Tomcat | [Amalkaraoud/TP2-MS](https://github.com/Amalkaraoud/TP2-MS) |
| [TP3-MS](./TP3-MS) | REST : microservice « Calculatrice » avec Spring Boot | Java, Spring Boot | [Amalkaraoud/TP3-MS](https://github.com/Amalkaraoud/TP3-MS) |
| [TP4-MS](./TP4-MS) | Spring Cloud : « Calculatrice » avec Eureka, Gateway et OpenFeign | Java, Spring Cloud, Eureka, Gateway, OpenFeign | [Amalkaraoud/TP4-MS](https://github.com/Amalkaraoud/TP4-MS) |
| [TP5-MS](./TP5-MS) | Spring Cloud Config : configuration centralisée de la « Calculatrice » | Java, Spring Boot, Spring Cloud Config, Eureka, Gateway, Git | [Amalkaraoud/TP5-MS](https://github.com/Amalkaraoud/TP5-MS) |
| [TP6-MS](./TP6-MS) | gRPC et Protocol Buffers : « Calculatrice » entre microservices | Java, Spring Boot, Spring gRPC, Protocol Buffers, Eureka, Gateway, Postman | [Amalkaraoud/TP6-MS](https://github.com/Amalkaraoud/TP6-MS) |
| [TP7-MS](./TP7-MS) | Microservices agentiques : Spring AI, serveurs MCP et agent Gemini (TP7 — Gemini) | Java, Spring Boot, Spring AI, MCP, Gemini, Eureka, Gateway | [Amalkaraoud/TP7-MS-VGemini](https://github.com/Amalkaraoud/TP7-MS-VGemini) |
| [TP7-MS-VGroq](./TP7-MS-VGroq) | Microservices agentiques : Spring AI, serveurs MCP et agent Groq (TP7 — Groq) | Java, Spring Boot, Spring AI, MCP, Groq, Eureka, Gateway | [Amalkaraoud/TP7-MS-VGroq](https://github.com/Amalkaraoud/TP7-MS-VGroq) |
<!-- TP-INDEX:END -->

## Structure du dépôt

<!-- TP-TREE:START -->
    Architecture-Microservices/
    ├── README.md
    ├── TP1-MS/
    ├── TP2-MS/
    ├── TP3-MS/
    ├── TP4-MS/
    ├── TP5-MS/
    ├── TP6-MS/
    ├── TP7-MS/
    ├── TP7-MS-VGroq/
    ├── docs/
    ├── scripts/
    └── templates/
<!-- TP-TREE:END -->

Chaque dossier de TP (`TP<N>-MS`, et `TP7-MS-VGroq` pour la variante Groq) est autonome : il se compile et s'exécute indépendamment des autres. Conventions et ajout d'un TP : [docs/CONVENTIONS.md](./docs/CONVENTIONS.md).

## Auteur

Amal Karaoud — [github.com/Amalkaraoud](https://github.com/Amalkaraoud)
