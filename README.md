# Architecture Microservices

Travaux pratiques du module **Architecture MicroServices** (Master professionnel systèmes, réseaux et cloud computing, Faculté des sciences de Sfax, filière MPSRCC1, 2026-2027), réalisés par **Amal Karaoud**. Sept TP, chacun dans son dossier avec son README détaillé (commandes, captures, résultats de validation).

## Le fil conducteur

Le TP1 pose un principe de conception, l'injection de dépendances. À partir du TP2, **une même application, la « Calculatrice »** (somme, soustraction, produit, division, puis historique des opérations) est reprise et enrichie à chaque TP :

1. **TP2** : une calculatrice en service web REST unique (JAX-RS, Tomcat).
2. **TP3** : elle est découpée en deux microservices Spring Boot, `calcul-service` et `historique-service`, qui s'appellent en HTTP.
3. **TP4** : on ajoute l'infrastructure Spring Cloud autour d'eux : annuaire Eureka, passerelle, appel par nom avec OpenFeign.
4. **TP5** : la configuration sort des microservices pour être servie par un dépôt Git (Config Server).
5. **TP6** : l'appel de `historique-service` vers `calcul-service` passe de HTTP/REST à gRPC.
6. **TP7** : un assistant en langage naturel (Gemini) pilote ces mêmes microservices à travers le protocole MCP.

## Navigation, du TP1 au TP7

| TP | Objectif | Technologies principales | Résultat obtenu | Dossier |
|---|---|---|---|---|
| 1 | Comprendre l'inversion de contrôle et l'injection de dépendances | Java 17, Maven, Spring Framework | Les quatre façons d'assembler `IDao` / `IMetier` (manuelle, fichier de configuration, XML Spring, annotations), même résultat `21.0` | [TP1-MS](./TP1-MS/README.md) |
| 2 | Exposer la calculatrice en service web REST | JAX-RS (Jersey), Tomcat 10.1, JSON | Service `RestWebApp` : quatre calculs et ressource `operations` (POST, GET, PUT, DELETE) | [TP2-MS](./TP2-MS/README.md) |
| 3 | Passer au microservice et le diviser en deux | Spring Boot, REST, JSON | `calcul-service` (8081) et `historique-service` (8082) qui communiquent en HTTP | [TP3-MS](./TP3-MS/README.md) |
| 4 | Découvrir, router et répartir les services | Spring Cloud : Eureka, Gateway, OpenFeign, LoadBalancer ; Swagger UI | Annuaire (8761), deux instances de calcul (8081, 8083), passerelle unique (8888) | [TP4-MS](./TP4-MS/README.md) |
| 5 | Centraliser la configuration | Spring Cloud Config, Git, profils `dev` / `prod`, Actuator | `config-service` (9999) sur un dépôt Git, rechargement à chaud par `/actuator/refresh` | [TP5-MS](./TP5-MS/README.md) |
| 6 | Remplacer HTTP par gRPC entre microservices | Spring gRPC, Protocol Buffers, Postman | `calcul-service` expose un serveur gRPC (ports 9091 / 9093), `historique-service` l'appelle en alternant les instances | [TP6-MS](./TP6-MS/README.md) |
| 7 | Faire piloter les microservices par un LLM | Spring AI, MCP, Gemini | Agent `assistant-service` (8090) qui appelle 7 outils MCP derrière la passerelle ; voir ci-dessous | [TP7-MS](./TP7-MS/README.md) |

## Du TP6 au TP7

Le TP7 part du projet du TP6 et conserve ses cinq programmes : `eureka-service`, `config-service`, `calcul-service` (deux instances), `historique-service` et `gateway-service`. Leur API REST, le gRPC et la configuration centralisée sont conservés.

| Repris du TP6 | Ajouté par le TP7 |
|---|---|
| Eureka, Config Server et dépôt de configuration (qui gagne des propriétés) | `assistant-service` (8090) : agent Spring AI branché sur Gemini, mémoire de conversation, `GET /chat` et `GET /outils` |
| `calcul-service` : REST et gRPC inchangés | `calcul-service` devient aussi un **serveur MCP** : 4 outils (`somme`, `soustraction`, `produit`, `division`) |
| `historique-service` : REST et appel gRPC vers le calcul inchangés | `historique-service` devient aussi un serveur MCP : 3 outils (`enregistrerOperation`, `listerOperations`, `lireOperation`) |
| `gateway-service` et ses routes dynamiques | L'agent et les serveurs MCP sont atteints **par la passerelle** ; traces Spring AI activables à chaud |

L'utilisateur n'appelle donc plus une API : il écrit en français (« Combien font 8 plus 2 ? », « Enregistre ce calcul dans l'historique »), le modèle choisit l'outil MCP, et l'appel gRPC du TP6 sert toujours à l'enregistrement dans l'historique. Les réponses d'un LLM pouvant varier d'une exécution à l'autre, le [README du TP7](./TP7-MS/README.md) rapporte celles d'une exécution réelle.

## À venir : TP7 avec Groq

Une **seconde version du TP7 utilisant Groq** est prévue. C'est un travail à venir, distinct de la version Gemini : il n'est pas encore dans ce dépôt, et `TP7-MS` est uniquement la version Gemini, déjà réalisée.

## Exécuter un TP

Prérequis communs : JDK 17 ou plus, Maven 3.9+ (celui d'IntelliJ IDEA convient), Git, et les ports du TP libres. Les TP4 à TP7 réunissent plusieurs programmes dans un projet Maven ; les TP5 à TP7 lisent leur configuration dans le dépôt Git fourni dans `calculatrice-config-repo.zip`, à décompresser puis à indiquer par la variable `CONFIG_REPO_URI`. Le TP7 demande en plus une clé d'API Gemini dans la variable d'environnement `GEMINI_API_KEY` (jamais écrite dans le dépôt).

    # exemple avec le TP7 (la procédure de chaque TP est dans son README)
    git clone https://github.com/Amalkaraoud/Architecture-Microservices.git
    cd Architecture-Microservices/TP7-MS
    mvn clean package -DskipTests

L'ordre de démarrage des programmes, les commandes détaillées, les captures et les résultats de validation sont dans le README de chaque TP (liens du tableau ci-dessus).

## Index et dépôts d'origine

Chaque TP existe aussi dans son dépôt d'origine ; les dossiers ici en sont des copies avec leur historique Git. Le TP7 provient du dépôt `TP7-MS-VGemini`.

<!-- TP-INDEX:START -->
| TP | Thème | Technologies | Dépôt d'origine |
|----|-------|--------------|-----------------|
| [TP1-MS](./TP1-MS) | Inversion de Contrôle et Injection de Dépendances | Java, Maven, Spring | [Amalkaraoud/TP1-MS](https://github.com/Amalkaraoud/TP1-MS) |
| [TP2-MS](./TP2-MS) | REST : service web « Calculatrice » avec JAX-RS et Tomcat | Java, JAX-RS, Tomcat | [Amalkaraoud/TP2-MS](https://github.com/Amalkaraoud/TP2-MS) |
| [TP3-MS](./TP3-MS) | REST : microservice « Calculatrice » avec Spring Boot | Java, Spring Boot | [Amalkaraoud/TP3-MS](https://github.com/Amalkaraoud/TP3-MS) |
| [TP4-MS](./TP4-MS) | Spring Cloud : « Calculatrice » avec Eureka, Gateway et OpenFeign | Java, Spring Cloud, Eureka, Gateway, OpenFeign | [Amalkaraoud/TP4-MS](https://github.com/Amalkaraoud/TP4-MS) |
| [TP5-MS](./TP5-MS) | Spring Cloud Config : configuration centralisée de la « Calculatrice » | Java, Spring Boot, Spring Cloud Config, Eureka, Gateway, Git | [Amalkaraoud/TP5-MS](https://github.com/Amalkaraoud/TP5-MS) |
| [TP6-MS](./TP6-MS) | gRPC et Protocol Buffers : « Calculatrice » entre microservices | Java, Spring Boot, Spring gRPC, Protocol Buffers, Eureka, Gateway, Postman | [Amalkaraoud/TP6-MS](https://github.com/Amalkaraoud/TP6-MS) |
| [TP7-MS](./TP7-MS) | Microservices agentiques : Spring AI, serveurs MCP et agent Gemini | Java, Spring Boot, Spring AI, MCP, Gemini, Eureka, Gateway | [Amalkaraoud/TP7-MS-VGemini](https://github.com/Amalkaraoud/TP7-MS-VGemini) |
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
    ├── docs/
    ├── scripts/
    └── templates/
<!-- TP-TREE:END -->

Chaque dossier `TP<N>-MS` est autonome : il se compile et s'exécute indépendamment des autres. Conventions et ajout d'un TP : [docs/CONVENTIONS.md](./docs/CONVENTIONS.md).

## Auteur

Amal Karaoud — [github.com/Amalkaraoud](https://github.com/Amalkaraoud)
