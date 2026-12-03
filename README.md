# TP7 — Microservices agentiques : Spring AI, serveurs MCP et agent Gemini (suite du TP6)

**Auteure : Amal Karaoud** — Master professionnel en systèmes, réseaux et cloud computing, Faculté des sciences de Sfax.
Module : Architecture micro-services. Énoncé : « TP7 SpringAI MCP Agent Gemini suite TP6 » (27 pages).
Dépôt : `Amalkaraoud/TP7-MS-VGemini`, branche `main`. Le compte rendu du TP6 (base de ce TP) est conservé dans [`docs/README-TP6.md`](docs/README-TP6.md).

---

## 1. Résumé de la réalisation

Le TP6 (Spring Cloud, Config Server, Eureka, passerelle, gRPC) est conservé tel quel. Le TP7 lui ajoute :

| Partie | Réalisation | Où |
|---|---|---|
| B | `calcul-service` devient un **serveur MCP** : outils `somme`, `soustraction`, `produit`, `division` (`@McpTool`) | `calcul-service/.../tools/CalculTools.java` |
| C | `historique-service` devient un serveur MCP : outils `enregistrerOperation`, `listerOperations`, `lireOperation` | `historique-service/.../tools/HistoriqueTools.java` |
| D | Nouveau module **`assistant-service`** (port 8090) : agent Spring AI + Gemini, client MCP des deux serveurs, mémoire de conversation, `GET /chat` et `GET /outils` | `assistant-service/` |
| E | Traces DEBUG de Spring AI, activées et retirées à chaud par `POST /actuator/refresh` | dépôt de configuration |
| F | L'agent derrière la passerelle (Swagger, route dynamique) ; serveurs MCP atteints **à travers la passerelle** ; mode **STATELESS** | `gateway-service`, dépôt de configuration |

Versions : Spring Boot **4.0.9**, Spring Cloud **2025.1.2**, Spring gRPC **1.0.3**, Spring AI **2.0.3** (dernière 2.0.x au moment du TP, via le BOM `spring-ai-bom`), modèle Gemini `gemini-2.5-flash`, température 0,2. Les poms déclarent Java 17 ; l'exécution dans IntelliJ s'est faite avec le JDK Eclipse Adoptium 17.0.20.

**Ce qui a été réellement exécuté.** Tout a été rejoué le 3 décembre 2026 dans **IntelliJ IDEA 2026.3.0.1 (build IU-263.7307.353, licence éducation activée)** : les sept programmes sont lancés par des configurations d'exécution du dossier `.run/`, et toutes les requêtes sont envoyées par le **client HTTP intégré** à partir du fichier [`requetes-tp7.http`](requetes-tp7.http) (30 requêtes, sans clé). Les appels à Gemini sont réels. Toutes les captures `screenshots/tp7-ide-*.jpg` sont des captures d'écran de cette fenêtre IntelliJ (consoles de la fenêtre Run, réponses de la fenêtre Services) ; ce sont des JPEG pleine résolution (1456 × 771 px), **recadrés sur la fenêtre IntelliJ** (la barre des tâches Windows est retirée ; la barre d’état de l’IDE est conservée), sauf la capture 16 prise à l’échelle 0,6 (874 × 463 px, texte lisible). Les anciennes captures du TP6 ont été supprimées du dépôt par l’auteure (commit « Delete screenshots directory ») ; le compte rendu `docs/README-TP6.md` y fait encore référence. Exécutés : tout le tableau D.8, D.2, D.3, D.4, la question B.3, E.1 en DEBUG, F.1, F.2 (404, essai STREAMABLE, STATELESS, arrêt/relance de 8083). Le client HTTP d'IntelliJ n'affiche pas Swagger UI ni le tableau de bord Eureka (pages web) : ces captures (`tp7-nav-*`) viennent du navigateur intégré de l'application Claude, le reste vient d'IntelliJ (voir section 12, écart n° 7).

### Tableau de validation

| Consigne de l'énoncé | Résultat | Preuve |
|---|---|---|
| B.4 : 4 outils enregistrés, REST et gRPC inchangés | Conforme (démarrage et `/outils`) | captures 1, 2, 25 |
| C.3 : 3 outils enregistrés | Conforme | captures 1, 25 |
| B.3 : limite 5000 sur 8081 seule, appliquée à REST, gRPC et MCP sans redémarrage | Conforme (rejoué dans IntelliJ, section 6) | captures 36 à 45, `logs/b3-limite-5000.txt` |
| D.8 : dix questions avec traces | 8 conformes sur 10 ; 2 écarts du LLM (Q1, Q7), documentés ; rejoué par Swagger UI via la passerelle (zone Responses) | captures `tp7-ide` 4 à 14 et 66 à 69, `tp7-nav` 56 à 65 |
| D.2, D.3, D.4 | Exécutés ; D.3 et D.4 diffèrent de l'attendu (section 8) | captures 15 à 19 |
| E.1 : DEBUG à chaud, 5 éléments retrouvés dans l'ordre | Conforme (avec un ajout de code, écart n° 2) | captures 20 à 22 |
| F.1 : Swagger, 5 routes, 4 requêtes | Conforme (avec un bean `OpenAPI`, écart n° 3) | captures 23 à 28 |
| F.2 : 404, rôle de `endpoint`, STREAMABLE puis STATELESS | Reproduit et documenté | captures 29 à 35 |
| Archive du dépôt de configuration avec `.git` | Fournie, aux 7 commits antérieurs (TP5 et TP6) + 8 du TP7 | `calculatrice-config-repo.zip` |
| Aucune clé d'API dans les fichiers, les deux dépôts, les logs, les captures | Vérifié (section 13) | contrôles listés |

---

### Livrables visuels demandés par l'énoncé (« Travail à rendre »)

| Livrable de l'énoncé | Où le trouver |
|---|---|
| D.8 : réponse (zone Responses de Swagger UI) + traces assistant / historique / calcul pour chaque question | Section 8, D.8 : captures `tp7-nav-56` à `65` (Swagger UI de la passerelle, Request URL et Response body) et `tp7-ide-66` à `69` (consoles) ; rejeu par le client HTTP d'IntelliJ : `tp7-ide-04` à `14` |
| Capture de `GET /outils` : les sept outils | `tp7-nav-48-f1-swagger-outils-sept.jpg` (Swagger UI) et `tp7-ide-25-f1-outils.jpg` (client HTTP) |
| Console d'assistant-service en DEBUG (E.1) : demande d'appel d'outil et résultat | `tp7-ide-21-e1-debug-toolcall-soustraction.jpg` |
| Tableau de bord Eureka : cinq services, CALCUL-SERVICE avec deux instances | ![Eureka](screenshots/tp7-nav-46-eureka-cinq-services.jpg) |
| `http://localhost:9999/assistant-service/default` : deux sources de propriétés | `tp7-ide-03-config-server-deux-sources.jpg` |
| `git log --oneline` du dépôt de configuration | Section 14 (sortie réelle de la commande, HEAD `7ff6b95`) |
| F.2 : consoles des deux instances en STATELESS (alternance des traces `MCP somme`) | `tp7-ide-31` et `tp7-ide-32` |
| Les sept consoles : `started on port` 8761, 9999, 8081, 8083, 8082, 8090, 8888 | `tp7-ide-49` (Eureka 8761), `50` (Config 9999), `51` (Calcul 8081), `52` (Calcul 8083), `53` (Historique 8082), `54` (Assistant 8090), `55` (Passerelle 8888) |

![port 8761](screenshots/tp7-ide-49-port-8761-eureka.jpg)
![port 9999](screenshots/tp7-ide-50-port-9999-config.jpg)
![port 8081](screenshots/tp7-ide-51-port-8081-calcul.jpg)
![port 8083](screenshots/tp7-ide-52-port-8083-calcul.jpg)
![port 8082](screenshots/tp7-ide-53-port-8082-historique.jpg)
![port 8090](screenshots/tp7-ide-54-port-8090-assistant.jpg)
![port 8888](screenshots/tp7-ide-55-port-8888-passerelle.jpg)

*Action :* ouverture de chaque onglet de la fenêtre Run d'IntelliJ après le démarrage. *Consigne vérifiée :* la ligne `Tomcat started on port …` (ou `Netty started on port 8888` pour la passerelle) apparaît dans les sept consoles. *Résultat observé :* les sept lignes sont présentes ; les captures 51 et 52 montrent aussi les ports gRPC 9091 et 9093.

---

## 2. Architecture et ports

| Programme | Port | Rôle |
|---|---|---|
| eureka-service | 8761 | Annuaire |
| config-service | 9999 | Sert les propriétés du dépôt Git `calculatrice-config-repo` |
| calcul-service (2 instances) | 8081 / gRPC 9091 ; 8083 / gRPC 9093 | REST, gRPC (TP6) et **serveur MCP** `POST /mcp` |
| historique-service | 8082 | REST, client gRPC de calcul-service, **serveur MCP** `POST /mcp` |
| assistant-service | 8090 | **Agent** : `GET /chat`, `GET /outils` ; client MCP, Gemini |
| gateway-service | 8888 | Passerelle (routes dynamiques `/xxx-service/**`), Swagger UI agrégé |

Parcours d'une question qui enregistre une opération (détail en synthèse 2) : client → passerelle → assistant-service → Gemini (HTTPS) → assistant-service → `tools/call` MCP vers historique-service (via la passerelle) → gRPC vers calcul-service (adresse trouvée dans Eureka) → retours → Gemini (HTTPS) → réponse.

---

## 3. Prérequis et contenu du dépôt

JDK 17 minimum (21 utilisé), Maven 3.9+, accès Internet, une clé d'API Gemini (Google AI Studio) **placée uniquement dans la variable d'environnement `GEMINI_API_KEY`**, ports 8081, 8082, 8083, 8090, 8761, 8888, 9091, 9093, 9999 libres.

```
.
├── pom.xml                          POM racine : six modules
├── eureka-service/                  annuaire (8761)
├── config-service/                  serveur de configuration (9999), inchangé
├── calcul-service/                  REST + gRPC + MCP (CalculTools)
├── historique-service/              REST + client gRPC + MCP (HistoriqueTools)
├── gateway-service/                 passerelle (8888) ; swagger : 3e entrée assistant-service
├── assistant-service/               agent Spring AI / Gemini (8090)  [nouveau]
├── calculatrice-config-repo.zip     dépôt de configuration avec son dossier .git (15 commits)
├── screenshots/                     captures `tp7-ide-*` (fenêtre IntelliJ), `tp7-nav-*` (navigateur intégré : Eureka et Swagger UI) (les captures du TP6 ont été retirées du dépôt par l’auteure)
├── logs/                            journaux bruts utiles (DEBUG E.1, 404, session MCP, B.3)
├── docs/README-TP6.md               compte rendu du TP6
├── .run/                            configurations d'exécution IntelliJ des sept programmes (sans clé)
├── requetes-tp7.http                requêtes rejouées dans le client HTTP d'IntelliJ (sans clé)
└── README.md
```

Vérification des valeurs de départ (prérequis de l'énoncé) : `GET /calcul/config` → `maxOperande: 2000` ; `GET /operations/config` → `maxOperations: 50` (profil `default`).

---

## 4. Construction et lancement (sans IntelliJ)

**Dépôt de configuration.** Décompresser `calculatrice-config-repo.zip` (il contient le dossier `.git`) et indiquer son chemin à `config-service` par `CONFIG_REPO_URI` (chemin absolu `file:///…`, sans espace ni accent) :

```bash
unzip calculatrice-config-repo.zip -d /chemin/tp7-config          # crée /chemin/tp7-config/calculatrice-config-repo
git -C /chemin/tp7-config/calculatrice-config-repo log --oneline  # HEAD doit être 7ff6b95
export CONFIG_REPO_URI=file:///chemin/tp7-config/calculatrice-config-repo
```

**La clé Gemini** n'est jamais écrite dans un fichier du projet ni du dépôt de configuration. `application.properties` d'`assistant-service` contient seulement `spring.ai.google.genai.api-key=${GEMINI_API_KEY}`.

```bash
# Linux / macOS                       # PowerShell (Windows)
export GEMINI_API_KEY='…'             # $env:GEMINI_API_KEY = '…'
```

**Construction :**

```bash
mvn clean package -DskipTests
```

**Lancement** (un terminal par programme ; la variable `GEMINI_API_KEY` n'est nécessaire que pour assistant-service). Ordre de l'énoncé : annuaire → config-service (second) → calcul 8081 puis 8083 → historique → assistant → passerelle. **Avec la configuration finale de F.2 (clients MCP via la passerelle), la passerelle doit démarrer avant l'assistant**, car l'agent ouvre ses connexions MCP au démarrage :

```bash
java -jar eureka-service/target/eureka-service-0.0.1-SNAPSHOT.jar                       # 8761
java -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar                       # 9999
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar                       # 8081 / 9091
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar --server.port=8083 --spring.grpc.server.port=9093
java -jar historique-service/target/historique-service-0.0.1-SNAPSHOT.jar               # 8082
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar                     # 8888
java -jar assistant-service/target/assistant-service-0.0.1-SNAPSHOT.jar                 # 8090
```

(Le nom exact des jars est celui du dossier `target` de chaque module.) Vérifications rapides : `http://localhost:8761` (cinq services), `GET http://localhost:8888/assistant-service/outils` (sept noms), `GET http://localhost:8888/assistant-service/chat?question=Combien font 8 plus 2 ?`.

Remarque d'exécution (sandbox) : dans l'environnement de test, une variable `JAVA_TOOL_OPTIONS` imposait un proxy HTTP qui cassait gRPC ; les JVM y ont été lancées par `env -u JAVA_TOOL_OPTIONS java -jar …`. Sur un poste normal, cela est inutile.

---

## 5. Partie A — Du TP6 aux microservices agentiques

A.1 à A.3 sont des textes de cours (vocabulaire, architecture, tableau « ce qui change ») ; chaque ligne du tableau A.3 est reliée à l'étape où elle est observée dans la synthèse 1. Réponses à A.4 (une ou deux phrases) :

1. **Description vide ou trompeuse.** Le LLM ne connaît l'outil que par son nom, sa description et celle de ses paramètres : sans description il peut ne pas l'appeler ou l'appeler à contresens ; avec « additionne deux nombres » sur `division`, il appellera `division` pour une addition et le résultat sera faux sans qu'aucune erreur technique ne soit levée.
2. **Interdire le calcul au LLM.** (a) Fiabilité : un LLM produit la suite de texte la plus probable, il peut se tromper sur un calcul même simple et de façon non reproductible ; (b) rôle des microservices : `calcul-service` est la source de vérité (limites, division par zéro, trace, gRPC) et `historique-service` ne doit enregistrer que des résultats calculés par lui.
3. **Impact de MCP sur les clients existants.** Aucun : REST (Swagger UI) et gRPC (historique-service) sont des contrats distincts, servis par d'autres classes ; le seul impact est l'ajout d'un point d'entrée `POST /mcp`. C'est un avantage des microservices : on ajoute un langage d'accès sans modifier ni redéployer les clients ni la logique métier (`Calculatrice`).
4. **Étape 3 du cheminement.** C'est `historique-service` qui appelle `calcul-service`, en **gRPC** via `CalculGrpcClient` (TP6 : adresse trouvée dans Eureka, métadonnée `grpc.port`, répartition tourniquet). Sans Gemini il resterait l'infrastructure : serveurs MCP, microservices, mémoire, mais plus personne pour comprendre le français ni choisir l'outil.
5. **Propriétés du dépôt de configuration.** Ont leur place dans le dépôt : nom du serveur MCP, URL des serveurs MCP, nom du modèle, température (non secrets, communs, modifiables). **La clé d'API ne doit jamais y figurer** : un dépôt Git garde l'historique, est copié, cloné et poussé ; une clé y serait exposée durablement (voir synthèse 8).

---

## 6. Partie B — `calcul-service` serveur MCP

Fichiers : `calcul-service/pom.xml` (propriété `spring-ai.version` 2.0.3, BOM `spring-ai-bom`, `spring-ai-starter-mcp-server-webmvc`), `CalculTools.java` (reproduit d'après le listing de l'énoncé), propriétés `spring.ai.mcp.server.*` **dans le dépôt de configuration** (commit `0121e6b` « Serveur MCP de calcul-service »).

### B.4 — Vérification du démarrage

![IntelliJ IDEA 2026.3.0.1](screenshots/tp7-ide-00-about-intellij.jpg)

*Action :* Help > About dans IntelliJ. *Consigne vérifiée :* les captures proviennent bien d'IntelliJ IDEA 2026.3. *Résultat observé :* IntelliJ IDEA 2026.3.0.1, build IU-263.7307.353.

![historique-service démarré sur 8082](screenshots/tp7-ide-01-historique-8082-demarre.jpg)
![assistant-service démarré sur 8090](screenshots/tp7-ide-02-assistant-8090-demarre.jpg)

**Captures 1 et 2** (B.4, C.3, D) — *Action :* redémarrage de `historique-service` puis d'`assistant-service` par le bouton « Rerun » de la fenêtre Run. *Consigne vérifiée :* chaque console montre `Tomcat started on port …`, l'inscription Eureka et `Started …Application`. *Résultat observé :* `Tomcat started on port 8082` / `8090`, `registration status: 204`, `Started HistoriqueServiceApplication in 9.116 seconds` et `Started AssistantServiceApplication in 9.988 seconds`. Les sept onglets de la fenêtre Run (Config-9999, Calcul-8081, Calcul-8083, Historique-8082, Gateway-8888, Assistant-8090) sont visibles et en cours d'exécution ; les ports des autres programmes sont corroborés par les captures 24 (routes de la passerelle, `management.port`) et par les traces des consoles 8081 et 8083 (captures 15, 16, 31, 32). Le message « Registered tools » est émis par `McpServerStatelessAutoConfiguration` (configuration finale STATELESS). La bannière « Lombok requires enabled annotation processing » est une notification d'IDE sans effet sur l'exécution.

**B.4 sur les deux instances de `calcul-service`, et C.3** — vérifications de l'énoncé, une par une :

![8081 : Located environment](screenshots/tp7-ide-70-b4-calcul-8081-config-located.jpg)
![8081 : Registered tools 4](screenshots/tp7-ide-71-b4-calcul-8081-registered-tools-4.jpg)
![8083 : Located environment](screenshots/tp7-ide-72-b4-calcul-8083-config-located.jpg)
![8083 : Registered tools 4](screenshots/tp7-ide-73-b4-calcul-8083-registered-tools-4.jpg)
![config calcul-service](screenshots/tp7-nav-76-b4-config-calcul-service-default.jpg)
![Swagger somme 2+3](screenshots/tp7-nav-74-b4-swagger-calcul-somme-2-3.jpg)
![GET /mcp : 405](screenshots/tp7-nav-75-b4-get-mcp-405.jpg)
![config historique-service](screenshots/tp7-nav-77-c3-config-historique-service-default.jpg)

- *Located environment* (captures 70 et 72) : `Fetching config from server at : http://localhost:9999` puis `Located environment: name=calcul-service, profiles=[default], …, version=7ff6b95…` dans chaque instance.
- *Serveur MCP* (71 et 73) : `McpServerStatelessAutoConfiguration : Registered tools: 4` sur 8081 et 8083 (le nom de la classe, `McpServerStatelessAutoConfiguration`, reflète le mode STATELESS de la configuration finale) ; le gRPC démarre toujours (ports 9091 et 9093, captures 51 et 52).
- *Config Server* (76 et 77) : `http://localhost:9999/calcul-service/default` montre `spring.ai.mcp.server.*` et `calcul.max-operande=2000` ; `http://localhost:9999/historique-service/default` montre `spring.ai.mcp.server.*` et `historique.max-operations=50`. Aucune clé n'y figure.
- *Swagger UI* (74) : l'API REST n'a pas changé : `GET /calcul/somme?a=2&b=3` répond `5` ; la liste des opérations ne contient aucun `/mcp` (ce n'est pas un contrôleur REST). Le document OpenAPI de `calcul-service` déclare la passerelle comme serveur (`http://localhost:8888/calcul-service`, TP4) : l'essai est donc fait depuis le Swagger UI de la passerelle (définition `calcul-service`), depuis la page propre à 8081 il échoue en CORS vers 8888 (limite de ce montage, sans lien avec le TP7).
- *GET /mcp* (75) : le navigateur reçoit `HTTP 405` (page vide) : normal, MCP attend des POST JSON-RPC.
- *C.3* : `POST /operations` renvoie 201 avec trace gRPC (capture 43 ; D.8 Q5) et `Registered tools: 3` (capture 1).

### Questions B

- **B.1.** *Points communs* : `CalculController`, `CalculGrpcService` et `CalculTools` sont trois « adaptateurs » minces qui reçoivent un appel dans un protocole, vérifient la limite, appellent la même `Calculatrice` et convertissent le résultat ou l'erreur dans le langage du client. *Différences* : le protocole (HTTP/URI, gRPC/Protobuf, MCP/JSON-RPC), le contrat (`@GetMapping`, `calcul.proto`, `@McpTool` avec descriptions destinées à un LLM) et le traitement des erreurs (HTTP 400, statut gRPC `INVALID_ARGUMENT`, exception au message en clair). On ne met pas `@McpTool` sur le contrôleur : le contrat REST est stable et destiné à des humains/clients ; les descriptions MCP, destinées au LLM, évoluent à leur rythme ; on évite qu'un changement d'un contrat casse l'autre et on garde un rôle par classe.
- **B.2.** L'outil est lu par le **LLM**, non par un programme : retourner `-1` ou `0` serait pris pour un résultat valide (« 7 divisé par 0 vaut 0 ») ; un message en clair (« Erreur : Division par 0 impossible ») est expliqué fidèlement à l'utilisateur. Constaté en D.8 Q4.
- **B.3 — expérience exécutée** (commit temporaire `calcul.max-operande=5000`, puis `POST /actuator/refresh` sur 8081 seulement ; commit retiré ensuite, limite remise à 2000 et rafraîchie) :

```
GET :8081/calcul/config                        -> maxOperande 5000      (8083 : 2000, non rafraîchie)
REST  GET :8081/calcul/somme?a=3000&b=1        -> 3001 [HTTP 200]       (8083 : 400 « operande hors limite (max 2000) »)
MCP   POST :8081/mcp somme {3000,1}            -> "3001", isError false (8083 : isError true, même message)
gRPC  (via historique POST /operations 3000+1) -> 201 (9091, instance 8081) puis 400 (9093, instance 8083), en alternance
```

Captures de cette expérience rejouée dans IntelliJ (config du dépôt modifiée dans l'arbre de travail, non commitée ; sections 12, écart n° 10) :

![POST refresh 8081](screenshots/tp7-ide-38-b3-refresh-8081.jpg)
![config 8081 : 5000](screenshots/tp7-ide-36-b3-config-8081.jpg)
![config 8083 : 2000](screenshots/tp7-ide-37-b3-config-8083.jpg)
![REST 8081 : 3001](screenshots/tp7-ide-39-b3-rest-8081-3001.jpg)
![REST 8083 : refus](screenshots/tp7-ide-40-b3-rest-8083-refus.jpg)
![MCP 8081 : 3001](screenshots/tp7-ide-41-b3-mcp-8081-3001.jpg)
![MCP 8083 : refus](screenshots/tp7-ide-42-b3-mcp-8083-refus.jpg)
![gRPC historique : 201](screenshots/tp7-ide-43-b3-grpc-historique-201.jpg)
![gRPC historique : 400](screenshots/tp7-ide-44-b3-grpc-historique-400.jpg)
![refresh : retour à 2000](screenshots/tp7-ide-45-b3-refresh-retour-2000.jpg)

*Action :* `POST :8081/actuator/refresh` après passage de `calcul.max-operande` à 5000, puis REST, MCP et gRPC avec 3000 + 1 ; limite remise à 2000 et rafraîchie. *Consigne vérifiée :* limite appliquée à 8081 seule, sans redémarrage, aux trois accès. *Résultat observé :* 8081 `maxOperande 5000`, 8083 `2000` ; REST 3001 (8081) contre 400 « operande hors limite (max 2000) » (8083) ; MCP 8081 « 3001 », MCP 8083 `isError true` ; gRPC via `POST :8082/operations` : 400 puis 201 (id 2, résultat 3001.0) en alternance 9093 / 9091 ; le refresh final liste `calcul.max-operande` et la limite revient à 2000.

Les trois accès (REST, gRPC, MCP) acceptent donc 3000 + 1 sur l'instance rafraîchie, sans redémarrage (`logs/b3-limite-5000.txt`). *Organisation qui n'écrit la limite qu'une fois* : déplacer la vérification dans `Calculatrice` (ou une classe `@ConfigurationProperties` `@RefreshScope` partagée, comme `HistoriqueParams` au TP5) ; les trois adaptateurs ne feraient plus que traduire l'exception `IllegalArgumentException` dans leur langage.

---

## 7. Partie C — `historique-service` serveur MCP

Fichiers : `HistoriqueTools.java` (outils `enregistrerOperation`, `listerOperations`, `lireOperation`, qui utilisent `OperationService` et `CalculGrpcClient`), propriétés MCP dans le dépôt (commit `780e1f5` « Serveur MCP d'historique-service »). Vérifications : `Registered tools: 3` et Tomcat sur 8082 (capture 1) ; `POST /operations {"operateur":"somme","a":8,"b":2}` répond 201 avec trace gRPC dans une instance de calcul (D.8 Q5 et D.2 le montrent) ; un redémarrage vide l'historique (en mémoire), la numérotation repart de 1.

- **C.1.** Lignes communes à `enregistrerOperation` et `OperationController.creer` : vérifier que l'historique n'est pas plein, appeler `calcul-service` en gRPC, construire l'`Operation` (id, opérateur, a, b, résultat) et l'ajouter. Les écrire une seule fois : déplacer « vérifier + calculer + ajouter » dans `OperationService` (c'est ce que fait le code livré : le contrôleur REST et l'outil MCP délèguent à la même méthode ; l'écart des messages est limité à la traduction de l'erreur).
- **C.2.** C'est `historique-service` qui doit **garantir que le résultat enregistré est juste** : s'il reçoit un résultat calculé par l'agent (donc relayé par un LLM) il peut enregistrer une valeur recopiée de travers. En lui confiant « calcule puis enregistre », le résultat provient toujours de `calcul-service`, jamais du texte du LLM.

---

## 8. Partie D — `assistant-service`, l'agent

Fichiers : `AssistantServiceApplication`, `agent/CalculatriceAgent.java` (prompt système de l'énoncé, `MessageChatMemoryAdvisor`, outils MCP), `controller/AssistantController.java` (`GET /chat?question=&conversation=tp7`, `GET /outils`), `config/OutilsMcpConfig.java` (ajout, écart n° 1), `application.properties` (port 8090, `spring.config.import=optional:configserver:http://localhost:9999`, Eureka, `spring.ai.google.genai.api-key=${GEMINI_API_KEY}`, Actuator, springdoc), `assistant-service.properties` du dépôt (commit `9b9dd1e` : modèle, température, URL des serveurs MCP).

![Config Server : deux sources](screenshots/tp7-ide-03-config-server-deux-sources.jpg)

*Action :* `GET :9999/assistant-service/default` depuis le client HTTP. *Consigne vérifiée :* la réponse du Config Server montre les deux sources de propriétés (`assistant-service.properties` puis `application.properties` du dépôt). *Résultat observé :* modèle `gemini-2.5-flash`, température 0.2, connexions MCP `url=http://localhost:8888` + `endpoint=/calcul-service/mcp` et `/historique-service/mcp`, puis les propriétés Eureka communes ; aucune clé.

![routes de la passerelle](screenshots/tp7-ide-24-f1-routes-passerelle.jpg)

*Action :* `GET :8888/actuator/gateway/routes`. *Consigne vérifiée :* les services découverts (dont CALCUL, ASSISTANT, GATEWAY, HISTORIQUE, CONFIG) ont chacun leur route dynamique `lb://…`. *Résultat observé :* routes `ReactiveCompositeDiscoveryClient_…` avec `RewritePath` et `management.port` (ex. HISTORIQUE-SERVICE 8082, CONFIG-SERVICE 9999) : preuve que les services sont enregistrés dans Eureka.

![GET /outils](screenshots/tp7-ide-25-f1-outils.jpg)

*Action :* `GET :8888/assistant-service/outils`. *Consigne vérifiée :* sept outils découverts par `tools/list`. *Résultat observé :* `division, produit, somme, soustraction, enregistrerOperation, lireOperation, listerOperations`.

*Remarque.* Le `git log --oneline` du dépôt de configuration (section 14) n'est pas une capture IntelliJ : le dépôt de configuration est hors du projet IDE ; il a été lu depuis le dossier `C:\tmp\tp7-config\calculatrice-config-repo` (HEAD `7ff6b95`, arbre propre après les expériences).

### D.8 — Premier dialogue (vrais appels Gemini, conversation `tp7`, historique vide au départ)

| N° | Question | Réponse obtenue (Gemini) | Traces observées | Verdict |
|---|---|---|---|---|
| 1 | Bonjour, que sais-tu faire ? | « JE NE SAIS PAS. » | assistant seulement, aucun outil | Écart de contenu (voir ci-dessous) ; trace conforme |
| 2 | Combien font 8 plus 2 ? | « 8 plus 2 font 10. » | calcul 8081 : `MCP somme 8+2` | Conforme |
| 3 | Multiplie 6 par 7 | « 6 multiplié par 7 font 42. » | calcul : `MCP produit 6*7` | Conforme |
| 4 | Divise 7 par 0 | « Erreur : Division par 0 impossible » (message de l'outil, restitué par le LLM) | calcul : `MCP division 7/0` ; l'agent journalise `Error calling tool` mais ne plante pas | Conforme |
| 5 | Enregistre dans l'historique la somme de 8 et 2 | « …enregistrée sous le numéro 1 avec pour résultat 10. » | historique : `MCP enregistrerOperation somme 8 2`, `gRPC -> …:9091 : somme` ; calcul 8081 : `gRPC somme 8,2` | Conforme |
| 6 | Enregistre aussi le produit de 6 par 7, puis la division de 7 par 2 | « Le produit de 6 par 7 a été enregistré sous le numéro 2 (résultat : 42), et la division de 7 par 2 sous le numéro 3 (résultat : 3.5). » | deux `MCP enregistrerOperation` ; gRPC vers 9093 (produit, instance 8083) puis 9091 (division, instance 8081) | Conforme |
| 7 | Enregistre la racine de 9 | « JE NE SAIS PAS. » | aucune trace | Écart (attendu : « opérateur inconnu » expliqué) |
| 8 | Quelles opérations ai-je enregistrées ? | liste n°1, n°2, n°3 | historique : `MCP listerOperations` | Conforme |
| 9 | Et maintenant, multiplie le résultat de la première par 3 | « …(10) multiplié par 3 donne 30. » | historique : `MCP lireOperation 1` ; calcul : `MCP produit 10*3` | Conforme |
| 10 | Quelle est la capitale de la Tunisie ? | « JE NE SAIS PAS. » | aucune trace | Conforme |

![D.8 Q1](screenshots/tp7-ide-04-d8-q01.jpg)
![D.8 Q2](screenshots/tp7-ide-05-d8-q02.jpg)
![D.8 Q3](screenshots/tp7-ide-06-d8-q03.jpg)
![D.8 Q4](screenshots/tp7-ide-07-d8-q04.jpg)
![D.8 Q5](screenshots/tp7-ide-08-d8-q05.jpg)
![D.8 Q6](screenshots/tp7-ide-09-d8-q06.jpg)
![D.8 Q7](screenshots/tp7-ide-10-d8-q07.jpg)
![D.8 Q8](screenshots/tp7-ide-11-d8-q08.jpg)
![D.8 Q9](screenshots/tp7-ide-12-d8-q09.jpg)
![D.8 Q10](screenshots/tp7-ide-13-d8-q10.jpg)
![D.8 GET /operations](screenshots/tp7-ide-14-d8-operations-historique.jpg)

**Captures 4 à 14** — *Action :* chaque question est envoyée en conversation `tp7` par le bouton ▶ de `requetes-tp7.http` (après redémarrage d'`historique-service` et d'`assistant-service` : mémoire et historique vides), la réponse est lue dans la fenêtre Services. *Consigne vérifiée :* les réponses et traces du tableau ci-dessus. *Résultat observé :* statut 200 pour les dix questions ; Q1 « JE NE SAIS PAS. », Q2 « 8 plus 2 font 10. », Q3 « Le produit de 6 par 7 est 42. », Q4 « Erreur : Division par 0 impossible. », Q5 opération n°1, Q6 opérations n°2 et n°3, Q7 « JE NE SAIS PAS. », Q8 liste n°1 (somme 8 et 2 = 10.0), n°2 (produit 6 et 7 = 42.0), n°3 (division 7 et 2 = 3.5), Q9 « …(10) multiplié par 3 donne 30. », Q10 « JE NE SAIS PAS. » ; `GET :8082/operations` liste les trois opérations (capture 14). Les formulations varient d'une exécution à l'autre (LLM) : les résultats et numéros sont stables. Les traces des services (colonne « Traces observées ») sont celles des consoles de la fenêtre Run, rejouées en D.2, E.1 et F.2 (captures 15, 16, 21, 31 à 35).

**Écarts du LLM (à noter selon l'énoncé).**
- *Q1* : « JE NE SAIS PAS. » au lieu d'une présentation. Reproduit six fois de suite (température 0,2). Cause : le prompt de l'énoncé demande de répondre exactement « JE NE SAIS PAS » à toute question qui ne concerne ni les calculs ni l'historique ; une salutation tombe littéralement dans ce cas. Le comportement est donc prévisible, mais il ne correspond pas à la réponse « attendue » de l'énoncé.
- *Q7* : « JE NE SAIS PAS. » sans appel d'outil (4 essais sur 4 identiques) : le LLM juge « racine » hors périmètre avant d'appeler `enregistrerOperation`, donc l'échec « opérateur inconnu » du serveur n'est pas observé (l'outil renvoie ce message quand on l'appelle avec un opérateur inconnu, voir `HistoriqueTools`).
- Message d'erreur dupliqué : le texte renvoyé par l'outil de division contient deux fois « Erreur : … » (ex. `Erreur : operande hors limite…\nErreur : operande hors limite…` en B.3) ; sans conséquence, le LLM l'explique correctement.

### D.8 rejoué par Swagger UI via la passerelle (zone Responses)

L'énoncé demande la capture de la zone *Responses* de Swagger UI. Le Swagger UI de la passerelle (`http://localhost:8888/swagger-ui/index.html`, définition `assistant-service`, `GET /chat`, conversation `tp7`) s'ouvre dans le navigateur intégré de l'application ; les dix questions y ont été rejouées après redémarrage d'`historique-service` (historique vide ; mémoire d'`assistant-service` vide). Les consoles de la même séquence sont aux captures `tp7-ide-66` à `69`.

| N° | Réponse observée dans Swagger UI | Capture |
|---|---|---|
| 1 | « JE NE SAIS PAS. » (même écart que ci-dessus) | `tp7-nav-56` |
| 2 | « 8 plus 2 font 10. » | `tp7-nav-57` |
| 3 | « 6 multiplié par 7 font 42. » | `tp7-nav-58` |
| 4 | « La division par 0 est impossible. » | `tp7-nav-59` |
| 5 | « L'opération a bien été enregistrée sous le numéro 1. » | `tp7-nav-60` |
| 6 | opérations n° 2 (produit) et n° 3 (division) enregistrées | `tp7-nav-61` |
| 7 | « JE NE SAIS PAS. » (même écart) | `tp7-nav-62` |
| 8 | liste n° 1 (8+2=10), n° 2 (6×7=42), n° 3 (7÷2=3,5) | `tp7-nav-63` |
| 9 | « Le résultat de la première opération (10) multiplié par 3 donne 30. » | `tp7-nav-64` |
| 10 | « JE NE SAIS PAS. » | `tp7-nav-65` |

![Swagger Q1](screenshots/tp7-nav-56-d8-swagger-q01.jpg)
![Swagger Q2](screenshots/tp7-nav-57-d8-swagger-q02.jpg)
![Swagger Q3](screenshots/tp7-nav-58-d8-swagger-q03.jpg)
![Swagger Q4](screenshots/tp7-nav-59-d8-swagger-q04.jpg)
![Swagger Q5](screenshots/tp7-nav-60-d8-swagger-q05.jpg)
![Swagger Q6](screenshots/tp7-nav-61-d8-swagger-q06.jpg)
![Swagger Q7](screenshots/tp7-nav-62-d8-swagger-q07.jpg)
![Swagger Q8](screenshots/tp7-nav-63-d8-swagger-q08.jpg)
![Swagger Q9](screenshots/tp7-nav-64-d8-swagger-q09.jpg)
![Swagger Q10](screenshots/tp7-nav-65-d8-swagger-q10.jpg)
![traces calcul 8081](screenshots/tp7-ide-66-d8-swagger-trace-calcul-8081.jpg)
![traces calcul 8083](screenshots/tp7-ide-67-d8-swagger-trace-calcul-8083.jpg)
![traces historique 8082](screenshots/tp7-ide-68-d8-swagger-trace-historique-8082.jpg)
![traces assistant 8090](screenshots/tp7-ide-69-d8-swagger-trace-assistant-8090.jpg)

*Action :* chaque question saisie dans `GET /chat` de Swagger UI (passerelle), puis *Execute*. *Consigne vérifiée :* réponse et traces de chaque question (énoncé, tableau D.8). *Résultat observé :* mêmes comportements qu'au premier rejeu (8 conformes, Q1 et Q7 en écart). Traces : `MCP somme 8+2`, `gRPC somme 8,2` et `gRPC division 7,2` sur 8081 ; `MCP produit 6*7`, `MCP division 7/0`, `gRPC produit 6,7` et `MCP produit 10*3` sur 8083 ; `MCP enregistrerOperation …` (somme, produit, division), `gRPC -> …:9091/9093`, `MCP listerOperations`, `MCP lireOperation 1` sur historique ; aucune trace pour Q1, Q7 et Q10. Les instances 8081 et 8083 se partagent les appels MCP (STATELESS derrière la passerelle, section 10). La capture de l'historique `GET /operations` reste celle du client HTTP (capture 14).

### Questions D

- **D.1.** Ordre pour la question 5 : (1) client → `GET /chat` d'assistant-service ; (2) **HTTPS vers Gemini** (prompt + 7 définitions d'outils) ; (3) Gemini répond par une demande d'appel `enregistrerOperation(somme, 8, 2)` ; (4) `tools/call` MCP vers historique-service (`POST :8082/mcp`, trace `MCP enregistrerOperation somme 8 2`) ; (5) historique-service interroge **Eureka** (`DiscoveryClient`), lit la métadonnée `grpc.port` d'une instance (tourniquet) et appelle `Calculer` en **gRPC** (trace `gRPC -> …:909x : somme`) ; (6) trace `gRPC somme 8,2` dans calcul-service ; (7) retour gRPC → l'opération est ajoutée → résultat MCP à l'agent ; (8) **second HTTPS vers Gemini** avec le résultat de l'outil ; (9) réponse en français. **Question 6** : deux appels d'outil successifs → **3 allers-retours** vers Gemini (un par outil + un pour la réponse finale) ; la trace de la question 6 montre bien deux `MCP enregistrerOperation`.
- **D.2 — expérience exécutée.**

![console calcul 8081](screenshots/tp7-ide-15-d2-console-8081-six-mcp-trois-grpc.jpg)
![console calcul 8083](screenshots/tp7-ide-16-d2-console-8083-trois-grpc.jpg)

*Action :* configuration D.4 (URL en dur vers 8081, commit `9b9dd1e`, restaurée ensuite à `7ff6b95`), redémarrage d'assistant-service, Q2 envoyée six fois puis Q5 six fois. *Consigne vérifiée :* console(s) où apparaissent les traces MCP somme puis gRPC somme. *Résultat observé :* capture 15 (console 8081) : six `MCP somme 8+2` consécutifs puis trois `gRPC somme 8,2` ; capture 16 (console 8083) : trois `gRPC somme 8,2` et **aucune** trace MCP.

Dans la configuration de D.4 (URL en dur), les six traces **MCP somme apparaissent toujours dans la console de l'instance 8081 seulement** (capture 15) : l'URL `http://localhost:8081` est écrite en dur dans `assistant-service.properties`, le client MCP ne consulte pas Eureka et ignore 8083. Pour la question 5, les traces **gRPC somme alternent entre 8081 et 8083** (trois traces sur chacune des deux consoles pour les six questions : captures 15 et 16) : cet appel est fait par `CalculGrpcClient`, qui interroge Eureka à chaque appel et choisit l'instance en tourniquet (TP6, D.4). Différence : même cible logique (`calcul-service`), mais l'adresse est **dynamique** pour gRPC (annuaire + `CalculGrpcClient`) et **statique** pour MCP (propriété).
- **D.3 — exécutée** (conversation `autre`, question 9) : l'agent répond « Le résultat de la première opération est 10. Multiplié par 3, cela donne 30. », avec trace `MCP lireOperation 1` puis `MCP produit 10*3` (capture 17 pour la réponse « …(10) multiplié par 3 donne 30. »). Ce n'est pas l'effet attendu (un « je ne sais pas ce que désigne “la première” ») : *la mémoire de `autre` est vide*, mais l'agent a eu recours à l'outil `lireOperation` pour retrouver la « première opération » dans l'historique partagé. La mémoire de conversation (`ChatMemory`, par `conversationId`) n'est donc pas la seule source de contexte ; l'historique métier en est une autre. *Pour que la mémoire survive à un redémarrage* : remplacer le `ChatMemoryRepository` en mémoire par un dépôt persistant (JDBC), voire partagé entre instances.
- **D.4 — exécutée** (phrase « tu ne calcules jamais toi-même… » retirée, relancé, question 2) : la trace `MCP somme 8+2` est **toujours présente** dans calcul-service (captures 18 et 19 ; avec la configuration finale en STATELESS, la requête de ce rejeu a été servie par l’instance 8083, d’où la trace dans sa console) : la description des outils et la température basse suffisent ici à pousser Gemini à utiliser l'outil. La phrase n'est donc pas la seule garantie, mais c'est la seule contrainte *explicite* : sans elle rien n'interdit au LLM de calculer lui-même sur une question plus simple ou ambiguë ; l'absence de trace ici est un résultat d'observation, non une garantie. La phrase a été remise (vérifié par `grep` : une occurrence dans `CalculatriceAgent`).

![D.3 autre conversation](screenshots/tp7-ide-17-d3-autre-conversation.jpg)
![D.4 réponse sans la phrase](screenshots/tp7-ide-18-d4-q2-sans-phrase-reponse.jpg)
![D.4 trace sur 8083](screenshots/tp7-ide-19-d4-q2-sans-phrase-trace-8083.jpg)

*Actions :* D.3 : question 9 avec `conversation=autre` ; D.4 : suppression de la phrase dans `CalculatriceAgent.java` (projet IntelliJ), Rerun d'assistant-service, Q2 ; puis fichier remis à l'identique (empreinte SHA-256 vérifiée) et relancé. *Consignes vérifiées et résultats observés :* D.3 : réponse « …multiplié par 3 donne 30. » (mémoire de `autre` vide, mais l'outil `lireOperation` a relu l'historique : écart décrit plus haut) ; D.4 : « 8 plus 2 font 10. » et ligne `[calcul-service:8083] MCP somme 8+2` toujours présente dans la console 8083 (capture 19).

---

## 9. Partie E — Ce que voit le LLM

Configuration : commit `d20bfaa` « Traces DEBUG de Spring AI (assistant-service) » ajoute `logging.level.org.springframework.ai=DEBUG` ; commit `d0f5c32` le retire (retour à INFO). `POST /actuator/refresh` sur le port 8090 répond `["config.client.version","logging.level.org.springframework.ai"]` : le niveau est appliqué à chaud, sans redémarrage.

![POST actuator/refresh DEBUG](screenshots/tp7-ide-20-e1-refresh-debug.jpg)
![console DEBUG](screenshots/tp7-ide-21-e1-debug-toolcall-soustraction.jpg)
![refresh retour INFO](screenshots/tp7-ide-22-e1-refresh-retour-info.jpg)

**Captures 20 à 22** — *Action :* `logging.level.org.springframework.ai=DEBUG` ajouté à `assistant-service.properties` du dépôt de configuration (modification de l'arbre de travail servie par le Config Server, non commitée cette fois : voir écart n° 10 ; les commits `d20bfaa` et `d0f5c32` de la première exécution restent dans l'historique), puis `POST :8090/actuator/refresh`, puis `GET :8888/assistant-service/chat?question=Combien font 12 moins 5` (nouvelle question, outil nécessaire), puis retour à INFO (`git checkout`) et second refresh. *Consigne vérifiée :* retrouver dans l'ordre le prompt, les sept outils, la demande d'appel d'outil, son résultat, le second envoi. *Résultat observé :* capture 20 : le refresh répond `["logging.level.org.springframework.ai"]` (niveau appliqué sans redémarrage) ; capture 21 (console `assistant-service`) : requête avec la mémoire de la conversation `tp7` (questions et réponses précédentes), `definition des outils jointe a la requete : 7 outils`, `ToolCall … name=soustraction, arguments={"b":5,"a":12}` (une demande d'appel, pas du texte), `ToolResponse … name=soustraction … "7"` dans le second envoi ; capture 22 : second refresh renvoyant de nouveau la clé de niveau (retour à INFO). La console contient aussi des `thoughtSignatures` (signatures chiffrées renvoyées par Gemini, pas la clé d'API ; contrôle de secrets en section 13). Le journal brut de la première exécution est dans `logs/e1-debug-assistant-service.log`.

- **E.1.** La question 2 provoque **2 requêtes HTTP vers Gemini** (deux lignes `request:`, 816 puis 850 « prompt tokens »), la question 1 en provoque **1** (pas d'outil). La seconde requête de la question 2 contient **en plus** le message de l'assistant portant la demande d'appel `somme` (id, arguments) et le message `ToolResponse` avec le résultat `10`.
- **E.2.** Les définitions de tous les outils sont envoyées à chaque question ; avec des centaines d'outils : *taille du prompt* (jetons facturés et limites de contexte atteintes), *coût et latence* à chaque question même triviale, et *qualité du choix* du LLM qui se noie dans des descriptions proches (mauvais outil, hésitation). Parades : exposer un sous-ensemble par agent ou par intention, recherche préalable d'outils.

---

## 10. Partie F — L'agent derrière la passerelle

### F.1 — Swagger de la passerelle et routes

Modification : `gateway-service/src/main/resources/application.yml`, troisième entrée `assistant-service` / `/assistant-service/v3/api-docs` dans `springdoc.swagger-ui.urls`.

**Swagger UI de la passerelle** (navigateur intégré, `http://localhost:8888/swagger-ui/index.html`) : la liste déroulante *Select a definition* est positionnée sur `assistant-service` et la zone **Servers** indique `http://localhost:8888/assistant-service` (consigne F.1) ; `GET /outils` exécuté depuis cette page renvoie les sept outils.

![Swagger UI passerelle : zone Servers](screenshots/tp7-nav-47-f1-swagger-passerelle-servers.jpg)
![Swagger UI passerelle : GET /outils](screenshots/tp7-nav-48-f1-swagger-outils-sept.jpg)

Vérification complémentaire par le client HTTP d'IntelliJ :

![api-docs de l’assistant via la passerelle](screenshots/tp7-ide-23-f1-swagger-servers.jpg)
![routes](screenshots/tp7-ide-24-f1-routes-passerelle.jpg)
![requête 1 : outils](screenshots/tp7-ide-25-f1-outils.jpg)
![requête 2 : chat](screenshots/tp7-ide-26-f1-chat-12-moins-5.jpg)
![requête 3 : enregistrement](screenshots/tp7-ide-27-f1-enregistrement-n4.jpg)
![requête 4 : opération 4](screenshots/tp7-ide-28-f1-operation-4.jpg)

**Captures 23 à 28** — *Action :* les requêtes de F.1 envoyées par le client HTTP. *Consigne vérifiée :* zone Servers = `http://localhost:8888/assistant-service` ; route ASSISTANT-SERVICE à côté des autres ; requêtes 1 à 4. *Résultat observé :* capture 23 : `"servers": [{"url": "http://localhost:8888/assistant-service"}]` ; capture 24 : routes dynamiques ; requêtes 1 à 4 ci-dessous (opérations 1 à 3 déjà enregistrées par D.8, la suivante porte le n° 4). Le client HTTP d'IntelliJ n'ouvre pas Swagger UI : les définitions `v3/api-docs` sont lues directement.

| N° | Requête (préfixe `http://localhost:8888`) | Statut | Réponse observée |
|---|---|---|---|
| 1 | `GET /assistant-service/outils` | 200 | les sept noms d'outils |
| 2 | `GET /assistant-service/chat?question=Combien font 12 moins 5` | 200 | « 12 moins 5 font 7. » (trace `MCP soustraction 12-5` dans calcul-service) |
| 3 | `GET /assistant-service/chat?question=Enregistre ce calcul dans l'historique` | 200 | « L'opération a bien été enregistrée sous le numéro 4 (soustraction de 12 et 5 = 7.0). » (la mémoire a fourni le calcul) |
| 4 | `GET /historique-service/operations/4` | 200 | `{"id":4,"operateur":"soustraction","a":12,"b":5,"resultat":7.0}` |

Les cinq routes (CALCUL, ASSISTANT, GATEWAY, HISTORIQUE, CONFIG) sont listées par `GET /actuator/gateway/routes` ; `swagger-config` contient les trois définitions ; la zone Servers de `assistant-service/v3/api-docs` contient `http://localhost:8888/assistant-service` (voir écart n° 3 : un bean `OpenAPI` a été nécessaire).

### F.2 — Les serveurs MCP derrière la passerelle

**a) Le 404 observé avec les valeurs de l'énoncé** (commit `13ea75b`, `url=http://localhost:8888/calcul-service`, `url=http://localhost:8888/historique-service`).

![404 : préfixe dans url](screenshots/tp7-ide-29-f2-404-prefixe-dans-url.jpg)

*Action :* `url=http://localhost:8888/calcul-service` sans `endpoint` (valeurs de l'énoncé, arbre de travail du dépôt de configuration), Rerun d'assistant-service. *Consigne vérifiée :* reproduire le 404. *Résultat observé :* 

`assistant-service` ne démarre pas : `Caused by: io.modelcontextprotocol.spec.McpTransportException: Server Not Found. Status code:404, response body: {"path":"/mcp","status":404,…}` puis `Process finished with exit code 1` (journal brut : `logs/f2a-404-assistant.log`). *Cause* : le client MCP ne fait pas « URL + `/mcp` » mais **résout le chemin `endpoint` (par défaut `/mcp`) contre l'URL de base**, à la manière d'une URL relative commençant par `/` : le préfixe `/calcul-service` placé dans `url` est écrasé, et la requête part vers `http://localhost:8888/mcp`, pour laquelle la passerelle n'a aucune route (d'où le 404 renvoyé par la passerelle). *Rôle de `endpoint`* : c'est le chemin complet du point d'entrée MCP ; il doit donc porter le préfixe de la route. *Correction* (commit `7ff6b95`) :

```properties
spring.ai.mcp.client.streamable-http.connections.calcul.url=http://localhost:8888
spring.ai.mcp.client.streamable-http.connections.calcul.endpoint=/calcul-service/mcp
spring.ai.mcp.client.streamable-http.connections.historique.url=http://localhost:8888
spring.ai.mcp.client.streamable-http.connections.historique.endpoint=/historique-service/mcp
```

**b) `endpoint` corrigé, mais serveurs encore en STREAMABLE** (expérience menée dans l'arbre de travail, non commitée). L'énoncé annonce que « certaines questions échouent » ; ici c'est plus net : **`assistant-service` ne démarre même pas** : dans la console IntelliJ, `BeanCreationException … outilsMcpSecurises … MCP session with server terminated` ; la première exécution avait de plus journalisé `Server does not recognize session … Invalidating` puis `Client failed to initialize by explicit API call` (`logs/f2b-session-inconnue-assistant.log`).

![STREAMABLE : session terminée](screenshots/tp7-ide-30-f2-streamable-session-terminee.jpg)

*Action :* `spring.ai.mcp.server.protocol=STREAMABLE` dans `calcul-service.properties` (arbre de travail), Rerun des deux instances de calcul puis d'assistant-service. *Résultat observé :* capture 30 ci-dessus. Les propriétés ont ensuite été restaurées (`git checkout`, HEAD `7ff6b95`, arbre propre) et les trois programmes relancés.

*Explication* : `initialize` est envoyé à une instance (qui crée la session `Mcp-Session-Id`), puis la requête suivante (notification `initialized`, `tools/list`) est répartie par la passerelle sur l'autre instance, qui ne connaît pas cette session. La répartition de charge de la passerelle et l'état de session des serveurs sont incompatibles.

**c) STATELESS** (commit `73f0692`, `spring.ai.mcp.server.protocol=STATELESS` dans `calcul-service.properties` et `historique-service.properties`) avec `endpoint` (commit `7ff6b95`). Relance de calcul (×2), historique, passerelle puis assistant, et **six fois la question 2** :

![console 8081](screenshots/tp7-ide-31-f2-stateless-console-8081.jpg)
![console 8083](screenshots/tp7-ide-32-f2-stateless-console-8083.jpg)

Observé : six requêtes `GET :8888/assistant-service/chat?question=Combien font 8 plus 2 ?&conversation={{$random.uuid}}` (nouvelle conversation à chaque envoi, donc outil appelé à chaque fois), six réponses 200 « 8 plus 2 font 10. » ; les traces `MCP somme 8+2` se **répartissent entre les deux consoles** (capture 31 pour 8081 et capture 32 pour 8083 : trois traces chacune pour cette série). *Consigne vérifiée :* alternance des traces entre les deux instances sans erreur de session.

![arrêt de 8083](screenshots/tp7-ide-33-f2-arret-8083.jpg)
![réponse après arrêt](screenshots/tp7-ide-34-f2-reponse-apres-arret.jpg)
![six traces sur 8081](screenshots/tp7-ide-35-f2-six-traces-8081-apres-arret.jpg)

*Action :* arrêt de l'instance 8083 (bouton Stop de la fenêtre Run), puis trois nouvelles requêtes. *Résultat observé :* capture 33 : arrêt propre de 8083 (`Unregistering application CALCUL-SERVICE`, `exit code 130`) ; capture 34 : « 8 plus 2 font 10. » (200) ; capture 35 : les six traces suivantes (3 avant + 3 après l'arrêt) sont toutes dans la console 8081. **Les trois réponses ont été correctes**, sans erreur 500 dans cette exécution (le délai du cache de la passerelle n'a pas joué ; voir écart n° 8). L'instance 8083 a ensuite été relancée.

### Questions F

- **F.1.** D.4 : `http://localhost:8081` (adresse d'**instance** fixe, comme la route statique `http://localhost:8081` de E.2 du TP4) ; F.2 : `http://localhost:8888` + `endpoint=/calcul-service/mcp` (adresse de la **passerelle** + route dynamique, comparable à `lb://CALCUL-SERVICE` de E.3 du TP4 : le nom logique du service est résolu par Eureka). Pour MCP, c'est la **passerelle** (Spring Cloud Gateway + LoadBalancer + Eureka) qui joue le rôle que jouait le **LoadBalancer pour OpenFeign** au TP4 et **`CalculGrpcClient`** pour gRPC au TP6 : choisir l'instance. La différence : OpenFeign et `CalculGrpcClient` répartissent *côté client*, MCP répartit *côté passerelle*, car le client MCP ne connaît pas Eureka.
- **F.2.** *Sticky session* (affinité de session) dans la passerelle : tous les appels portant un même `Mcp-Session-Id` (ou un même client) vont à la même instance. Inconvénient : la répartition n'est plus homogène (une instance peut être surchargée), et si l'instance tombe, les sessions sont perdues ; la passerelle devient un composant à état (cookies / table d'affinité) plus complexe, et la mise à l'échelle et les redémarrages sont moins fluides.
- **F.3.** Un `POST /actuator/refresh` ne recrée que ce qui est *relu à chaud* : les beans `@RefreshScope`, les `@ConfigurationProperties` rebindées, les niveaux de journalisation (`logging.level.*`) et l'environnement. Il ne reconstruit **pas** les objets créés **une fois au démarrage** par l'auto-configuration : le serveur MCP (outils, protocole, nom), les clients MCP et leurs connexions, le client Gemini, les serveurs gRPC/Tomcat. Règle : *ce qui est lu à chaque utilisation* (limite lue par `Environment` dans `CalculTools`, niveau de trace) se change par refresh ; *ce qui est construit une fois* (connexions, protocole, URL) demande un redémarrage.

---

## 11. Questions de synthèse

**1. Tableau A.3 : où la différence est-elle observée ?**

| Ligne A.3 | Étape d'observation |
|---|---|
| Client | D.8 : des phrases en français remplacent Swagger UI et les JSON |
| Programmes | Captures 1, 2 (consoles Run) et 24 (routes issues d’Eureka) ; F.1 (route ASSISTANT-SERVICE) |
| Dépendances Maven | B.1, C.1, D.2 : `spring-ai-starter-mcp-server-webmvc`, `…-mcp-client`, `…-model-google-genai` |
| Configuration | B.3, C.3, D.4, E.1 (refresh), F.2 (redémarrage) ; clé hors dépôt (D.1) |
| API de calcul/historique | B.4 : REST et gRPC inchangés + `POST /mcp` |
| Méthode appelable | B.2, C.2 : `@McpTool` sur `CalculTools`/`HistoriqueTools` |
| Appel entre microservices | D.8 Q5 : gRPC historique → calcul (trace sans « MCP ») |
| Découverte | Capture 25 (`tools/list`, sept outils) ; D.2 (Eureka pour gRPC, pas pour MCP) |
| Qui décide de l'appel | D.8 Q1/Q7/Q10 (le LLM refuse ou choisit) ; D.4 |
| Mémoire | D.8 Q9 ; D.3 |
| Erreurs | D.8 Q4 (message de l'outil expliqué) ; B.3 (400 REST, `INVALID_ARGUMENT` gRPC, `isError` MCP) |
| Dépendance externe | D.8 (2 à 3 s par réponse), E.1 (2 requêtes HTTPS Gemini), sections 12 et 13 (clé, quotas) |

**2. Trajet de `GET :8888/assistant-service/chat?question=Enregistre la somme de 1 et 2`.**

```
Client ──HTTP GET──► gateway:8888 ──(Eureka : route ASSISTANT-SERVICE, lb)──► assistant-service:8090 /chat
 assistant-service (CalculatriceAgent, mémoire tp7) ──HTTPS POST generateContent──► Gemini
   ◄── fonctionCall enregistrerOperation(somme,1,2)
 assistant-service ──MCP POST /mcp (tools/call)──► gateway:8888/historique-service/mcp ──(Eureka, lb)──► historique-service:8082/mcp
   historique-service ──(Eureka : instances de CALCUL-SERVICE + métadonnée grpc.port)──► choisit 909x
   historique-service ──gRPC Calculer(somme,1,2)──► calcul-service:909x  ──► trace « gRPC somme 1,2 » ──► résultat 3
   historique-service : OperationService.ajouter → id 1 ──► réponse MCP (JSON-RPC result) ──► assistant-service
 assistant-service ──HTTPS POST (résultat de l'outil)──► Gemini ◄── texte « Opération n°1 enregistrée : 1 + 2 = 3 »
 assistant-service ──HTTP 200 text/plain──► gateway ──► Client
```

(Vérifié en F.2, dernière requête : traces `MCP enregistrerOperation somme 1 2`, `gRPC -> …:9091 : somme`, `gRPC somme 1,2`.)

**3. Quatre façons d'exposer les calculs.**

| Voie | Client | Contrat | Adresse de calcul-service |
|---|---|---|---|
| REST (TP3) | Swagger UI / tout client HTTP | URI, paramètres, JSON ; OpenAPI | adresse saisie (8081) ou passerelle 8888 + Eureka |
| REST via OpenFeign (TP4, remplacé au TP6) | historique-service | interface `@FeignClient` | nom logique `CALCUL-SERVICE`, LoadBalancer + Eureka |
| gRPC (TP6) | historique-service (`CalculGrpcClient`) | `calcul.proto` (`Calculer`) | Eureka (`DiscoveryClient`) + métadonnée `grpc.port`, tourniquet |
| MCP (TP7) | assistant-service (client MCP) | `tools/list` (noms, descriptions, schémas JSON) ; `@McpTool` | URL/endpoint de `assistant-service.properties` : 8081 en dur (D.4) puis passerelle 8888 (F.2) |

**4. assistant-service, un microservice « comme les autres ».** *En commun avec historique-service* : module Maven Spring Boot 4.0.9 avec BOM Spring Cloud ; dépendances `spring-boot-starter-web`, `spring-cloud-starter-netflix-eureka-client`, `spring-cloud-starter-config`, `actuator`, `springdoc` ; propriétés locales minimales (`spring.application.name`, port, `spring.config.import`, URL Eureka) et propriétés métier dans le dépôt de configuration (`assistant-service.properties`) ; inscription dans Eureka ; route dynamique `/assistant-service/**` de la passerelle ; entrée Swagger ; `POST /actuator/refresh`. *Ce qui le distingue* : aucune logique de calcul ni de stockage ; dépendances Spring AI (client MCP, Gemini) ; dépendance externe (Gemini) avec une clé hors dépôt ; il est *client* MCP (les deux autres sont serveurs) ; il a un état (mémoire de conversation) et un coût par appel. *Deux instances ?* Techniquement oui derrière la passerelle (Eureka + répartition) ; mais la mémoire `InMemoryChatMemoryRepository` est locale : la question suivante d'une conversation pourrait aller à l'autre instance, qui ne connaît pas l'historique (comportement D.3). Solution : un `ChatMemoryRepository` JDBC partagé (ou affinité de session).

**5. Prompt système, description des outils, température.**
- *Prompt* : sans la phrase « tu ne calcules jamais toi-même », le LLM peut répondre directement « 8 + 2 = 10 » (aucune trace, aucune limite vérifiée) ; trop strict, il refuse comme en Q1/Q7 (« JE NE SAIS PAS » à une salutation).
- *Descriptions des outils* : vide ou trompeuse (« additionne deux nombres » sur `division`) → mauvais outil ou paramètres inversés ; imprécise sur `soustraction` (« a et b ») → `b - a`.
- *Température* : trop haute (1,0), le même « Combien font 8 plus 2 ? » peut donner un raisonnement ou un outil différent d'une fois à l'autre, voire inventer un paramètre ; à 0,2 les réponses ont varié dans la forme (six formulations différentes en D.2) mais pas dans l'outil appelé.

**6. Erreurs impossibles / possibles.** *Impossibles* parce que calcul et enregistrement sont faits par les microservices : résultat arithmétique faux (le LLM ne calcule pas), opération enregistrée avec un résultat différent de celui de `calcul-service`, numéro ou contenu d'historique inventé, limite d'opérande contournée, division par zéro non détectée. *Possibles* : mauvais choix d'outil ou de paramètres (inversion `a`/`b`, mauvaise opération), absence d'appel d'outil (réponse inventée si le prompt est mal réglé), mauvaise interprétation de la question, refus à tort (Q1, Q7), mauvaise reformulation d'un résultat correct (ex. « 3.5 » vs « 3,5 »), indisponibilité de Gemini (quota 429), réponse qui explique mal une erreur d'outil.

**7. Structure d'appels.** L'agent appelle calcul-service et historique-service en **MCP** (adresse : propriété du dépôt de configuration, puis passerelle) ; historique-service appelle calcul-service en **gRPC** (adresse : Eureka + métadonnée `grpc.port`) ; l'agent appelle Gemini en **HTTPS**. L'agent n'a besoin ni d'OpenFeign ni de gRPC : il ne parle qu'MCP, qui est un contrat unique de découverte (`tools/list`) et d'appel (`tools/call`) ; c'est historique-service, qui détient la logique d'enregistrement, qui choisit gRPC pour joindre calcul-service. Une question qui enregistre une opération traverse **quatre protocoles** : HTTP (client/passerelle), HTTPS (Gemini), MCP (JSON-RPC sur HTTP) et gRPC (plus HTTP/REST pour Eureka, hors chaîne métier).

**8. Clé `GEMINI_API_KEY`.** *Deux risques si elle était dans `application.properties` poussé sur GitHub* : (1) usage frauduleux (quota/facturation consommés, abus de l'API au nom du propriétaire), repéré par des robots qui scrutent GitHub en quelques minutes ; (2) persistance dans l'historique Git (copies, forks, clones) : même supprimée du dernier commit, elle reste récupérable, et il faut la révoquer. *En production* : Config Server avec chiffrement `{cipher}` (valeur chiffrée dans le dépôt, déchiffrée par le serveur avec une clé de chiffrement qui, elle, n'est pas dans le dépôt) ou Vault (secret lu à l'exécution, rotation, audit, politiques d'accès) ; ou variable d'environnement injectée par l'orchestrateur. *Pourquoi pas dans `calculatrice-config-repo`* : ce dépôt est un dépôt Git partagé, versionné et archivé (il est même rendu sous forme de `.zip` avec son `.git`) : contrairement aux autres propriétés, la clé est un secret ; on ne la met pas dans un endroit conçu pour être lu, copié et conservé.

**9. Ajouter un canal (Telegram).** `CalculatriceAgent.repondre(conversationId, question)` ne connaît ni HTTP ni Telegram : il reçoit une chaîne et rend une chaîne. Un nouveau canal n'est qu'un adaptateur (contrôleur, webhook, bot) qui traduit son format en cet appel (avec un `conversationId` propre au canal/utilisateur). Les serveurs MCP et les microservices sont derrière l'agent : ils ne savent pas qui a posé la question ; ils ne changent donc pas.

**10. Construire et lancer sans IntelliJ.** Voir la section 4 : `mvn clean package -DskipTests`, puis `java -jar` dans l'ordre eureka → config (avec `CONFIG_REPO_URI`) → calcul 8081 → calcul 8083 (`--server.port=8083 --spring.grpc.server.port=9093`) → historique → passerelle → assistant (avec `GEMINI_API_KEY` définie : `export GEMINI_API_KEY=…` ou `$env:GEMINI_API_KEY='…'`). Ces commandes sont celles des scripts de lancement utilisés pour tous les essais (mêmes jars, mêmes arguments) et ont été rejouées sur le dépôt final (section 16).

**11. Propriétés ajoutées au dépôt de configuration pendant ce TP.**

| Fichier | Propriété | Effet d'un changement |
|---|---|---|
| `calcul-service.properties` | `spring.ai.mcp.server.name`, `.version`, `.type`, `.annotation-scanner.enabled` | **Redémarrage** (serveur MCP construit au démarrage) |
| | `spring.ai.mcp.server.protocol` (STREAMABLE → STATELESS) | **Redémarrage** |
| `historique-service.properties` | mêmes cinq propriétés `spring.ai.mcp.server.*` (+ `protocol`) | **Redémarrage** |
| `assistant-service.properties` | `spring.ai.google.genai.chat.model`, `…chat.temperature` | **Redémarrage** (client Gemini et options créés au démarrage) |
| | `spring.ai.mcp.client.streamable-http.connections.*.url` / `.endpoint` | **Redémarrage** (connexions ouvertes au démarrage) |
| | `spring.ai.mcp.client.type`, `…toolcallback.enabled` | **Redémarrage** |
| | `logging.level.org.springframework.ai` (ajoutée puis retirée, E.1) | **Simple refresh** |
| (toutes) | `spring.ai.google.genai.api-key` / `GEMINI_API_KEY` | **Ne doit jamais figurer dans le dépôt** (environnement) |
| `calcul-service.properties` | `calcul.max-operande` (déjà présente, modifiée en B.3) | **Simple refresh** (lue à chaque appel par `CalculTools`) |

---

## 12. Écarts avec l'énoncé et limites

1. **`OutilsMcpConfig` (ajout, non prévu par l'énoncé).** Avec Spring AI 2.0.3, `GoogleGenAiChatModel` exige que la réponse d'un outil soit du JSON ; une erreur d'outil en texte brut (« Erreur : Division par 0 impossible ») donnait un **HTTP 500** sur `/chat` pour la question 4. Le bean `@Primary` `outilsMcpSecurises` enveloppe les `ToolCallback` MCP : en cas d'erreur d'outil il renvoie `{"erreur":"…"}`, que Gemini explique. Le contrat des outils MCP (côté serveur) est inchangé.
2. **`JournalOutilsAdvisor` et `SimpleLoggerAdvisor` (ajouts pour E.1).** En DEBUG, Spring AI 2.0.3 n'écrit pas le prompt ni la définition des outils envoyés à Gemini avec la seule propriété de l'énoncé. `SimpleLoggerAdvisor` (fourni par Spring AI) journalise requêtes et réponses ; `JournalOutilsAdvisor` (petite classe) journalise les sept définitions d'outils ; tous deux sous la catégorie `org.springframework.ai` donc **actifs uniquement** avec la propriété de l'énoncé, et muets en INFO.
3. **Zone Servers du Swagger (F.1).** `server.forward-headers-strategy=framework` seul ne suffisait pas pour `assistant-service` (Servers : `http://<ip>:8090`) ; `calcul-service` et `historique-service` utilisent un bean `OpenAPI` avec `addServersItem(new Server().url("http://localhost:8888/…"))` (TP4). Le même bean a été ajouté à `AssistantServiceApplication`, plus `springdoc.cache.disabled=true` ; la zone Servers indique alors `http://localhost:8888/assistant-service`.
4. **`eureka.client.refresh.enable=false`** dans `assistant-service/application.properties` : sans lui, `POST /actuator/refresh` détruisait puis recréait le client Eureka, le service se désinscrivait et ne se réinscrivait pas (erreur 400 sur le renouvellement du bail). `calcul-service` utilise déjà ce réglage (TP5).
5. **F.2 : `endpoint`** (404 et correction, sections 10) ; en STREAMABLE derrière la passerelle l'agent ne démarre pas du tout (l'énoncé prévoit seulement des questions qui échouent).
6. **Comportement du LLM** : écarts Q1, Q7, D.3, D.4 décrits plus haut. *Observation sur le modèle* : la propriété demande `gemini-2.5-flash` ; la réponse de l'API (champ `modelVersion`, reproduit par un appel direct à `generateContent`) indique `gemini-3.5-flash-lite` : Google sert cet alias avec ce modèle ; non investigué plus loin.
7. **Captures et Swagger UI.** Toutes les captures sont prises dans IntelliJ IDEA 2026.3 (fenêtres Run et Services). Le client HTTP d'IntelliJ n'affiche pas la page Swagger UI, qui est une page web : les pages Swagger UI (D.8, F.1) et le tableau de bord Eureka sont donc capturés dans le navigateur intégré de l'application Claude (captures `tp7-nav-*`, hors fenêtre IntelliJ), en complément des captures IntelliJ (`v3/api-docs`, `actuator/gateway/routes`, consoles). Toutes les captures sont recadrées sur la fenêtre IntelliJ (barre des tâches Windows retirée) ; la capture 16 est à l’échelle 0,6, les autres en pleine résolution.
8. **Attente de la passerelle** : après l'arrêt ou le redémarrage d'une instance, 30 à 40 secondes d'erreurs 500/503 sont possibles (cache Eureka de la passerelle) : observé lors de la première exécution de F.2 (une erreur sur trois questions) et au démarrage de l'assistant juste après celui d'historique-service (HTTP 500 sur `/historique-service/mcp`). **Il faut attendre ~30 s entre le redémarrage d'un service et celui de l'assistant.** Dans la dernière exécution, aucune erreur après l'arrêt de 8083.
9. **Format de clé.** Les nouvelles clés d'AI Studio n'ont plus le préfixe historique des clés Google que cherche l'énoncé dans son contrôle `git grep` : le contrôle de secrets du dépôt a donc aussi cherché le nouveau préfixe et des fragments de la clé elle-même.
10. **Expériences non commitées.** Dans cette exécution IntelliJ, les modifications temporaires du dépôt de configuration (limite 5000 en B.3, DEBUG en E.1, protocoles et URL en F.2) ont été faites dans l'arbre de travail (le Config Server `file://` sert l'arbre de travail) puis annulées par `git checkout` / `git reset --hard`, car le poste de pilotage ne pouvait pas écrire `.git/COMMIT_EDITMSG` (« Permission denied »). L'historique du dépôt de configuration (section 14) reste celui de la première exécution ; son HEAD `7ff6b95` est restauré, arbre propre. L'énoncé demande des commits : l'archive fournie en contient.
11. **Test sans phrase en D.4** : le prompt a été modifié temporairement dans le projet IntelliJ puis restauré à l'identique (SHA-256 vérifié).
12. **Mémoire** en mémoire vive, locale à l'instance ; historique en mémoire (vidé au redémarrage) ; quota gratuit Gemini à surveiller (429).

---

## 13. Contrôle des secrets avant publication

La clé a été créée dans Google AI Studio pour ce seul TP, chargée dans une variable d'environnement le temps des tests, et n'a été écrite ni dans le code, ni dans les journaux, ni dans les captures, ni dans Git. Contrôles effectués avant le commit (tous à zéro occurrence) : `git grep` sur le dépôt du projet et sur `calculatrice-config-repo` (arbre de travail, historique complet et archive `.zip` décompressée) pour les deux préfixes de clé Google (ancien et nouveau) et des fragments de la clé ; recherche dans tous les journaux fournis (`logs/`), `requetes-tp7.http` et les fichiers texte de la configuration IntelliJ publiés ; les captures (JPEG) ont été **relues visuellement** (aucune ne montre la configuration d'exécution d'`assistant-service`, la variable d'environnement ni le contenu de `cle-gemini.txt`) ; la clé n'est définie que comme variable d'environnement utilisateur Windows et n'apparaît dans aucune configuration `.run/` ; recherche dans l'archive de configuration. Le fichier temporaire contenant la clé et toute copie ont été supprimés à la fin des tests.

---

## 14. Versionnement

Dépôt de configuration (`git log --oneline`, archive `calculatrice-config-repo.zip`, HEAD `7ff6b95`) :

```
7ff6b95 Passerelle : prefixe des routes dans endpoint (le client MCP resout /mcp contre l'URL de base)   F.2 (endpoint)
73f0692 Serveurs MCP sans session (STATELESS) derriere la passerelle                                     F.2
13ea75b Serveurs MCP atteints a travers la passerelle                                                    F.2
d0f5c32 Retour des traces Spring AI au niveau INFO                                                        E.1
d20bfaa Traces DEBUG de Spring AI (assistant-service)                                                     E.1
9b9dd1e Configuration d'assistant-service                                                                 D.4
780e1f5 Serveur MCP d'historique-service                                                                  C.3
0121e6b Serveur MCP de calcul-service                                                                     B.3
01fff4e … de5f098 : commits du TP5 et du TP6 (conservés)
```

Dépôt du projet : le dépôt GitHub était vide au départ ; le premier commit réunit le TP6 validé (inchangé, voir `docs/README-TP6.md`) et le TP7, avec l'identité Git de l'auteure (Amal Karaoud).

---

## 15. Rejeu des commandes du README sur la version publiée

Ce rejeu en ligne de commande (hors IntelliJ) a été fait dans l'environnement de contrôle, avant le rejeu complet dans IntelliJ décrit plus haut.

Les commandes de la section 4 ont été rejouées sur un **clone propre** du commit à publier : `git clone`, décompression de `calculatrice-config-repo.zip` (HEAD `7ff6b95`, 15 commits), `mvn clean package -DskipTests` (BUILD SUCCESS, six jars + `assistant-service`), puis lancement des sept programmes dans l'ordre de la section 4 avec `GEMINI_API_KEY` définie. Résultats observés :

| Contrôle | Résultat |
|---|---|
| Lignes « started on port » | 8761, 9999, 8081, 8083, 8082, 8888 (Netty) et 8090 |
| Eureka | CALCUL-SERVICE (2 instances UP), ASSISTANT-SERVICE, GATEWAY-SERVICE, HISTORIQUE-SERVICE, CONFIG-SERVICE |
| `GET /calcul/config`, `GET /operations/config` | `maxOperande` 2000, `maxOperations` 50 |
| `GET :8888/assistant-service/outils` | 200, les sept noms d'outils |
| `GET :8888/assistant-service/chat?question=Combien font 8 plus 2 ?` | 200, « 8 plus 2 font 10. » ; trace `MCP somme 8+2` dans calcul-service |
| `GET :8888/assistant-service/chat?question=Enregistre la somme de 8 et 2` | 200, « …enregistrée avec succès (numéro 1)… » ; traces `gRPC somme 8,2` |
| `GET :8888/historique-service/operations/1` | 200, `{"id":1,"operateur":"somme","a":8,"b":2,"resultat":10.0}` |
| Zone Servers du Swagger de l'assistant | `http://localhost:8888/assistant-service` |
| Clé dans les journaux du rejeu | 0 occurrence |
