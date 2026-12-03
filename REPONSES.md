# TP7 — Réponses aux questions (parties A à F et synthèse)

**Auteure : Amal Karaoud** — Architecture MicroServices, MPSRCC1, Faculté des sciences de Sfax. Les preuves (captures, tableaux) sont dans le [README](README.md).


## Partie A — Questions de conception

1. **Description vide ou trompeuse.** Le LLM ne connaît l'outil que par son nom, sa description et celle de ses paramètres : sans description il peut ne pas l'appeler ou l'appeler à contresens ; avec « additionne deux nombres » sur `division`, il appellera `division` pour une addition et le résultat sera faux sans qu'aucune erreur technique ne soit levée.
2. **Interdire le calcul au LLM.** (a) Fiabilité : un LLM produit la suite de texte la plus probable, il peut se tromper sur un calcul même simple et de façon non reproductible ; (b) rôle des microservices : `calcul-service` est la source de vérité (limites, division par zéro, trace, gRPC) et `historique-service` ne doit enregistrer que des résultats calculés par lui.
3. **Impact de MCP sur les clients existants.** Aucun : REST (Swagger UI) et gRPC (historique-service) sont des contrats distincts, servis par d'autres classes ; le seul impact est l'ajout d'un point d'entrée `POST /mcp`. C'est un avantage des microservices : on ajoute un langage d'accès sans modifier ni redéployer les clients ni la logique métier (`Calculatrice`).
4. **Étape 3 du cheminement.** C'est `historique-service` qui appelle `calcul-service`, en **gRPC** via `CalculGrpcClient` (TP6 : adresse trouvée dans Eureka, métadonnée `grpc.port`, répartition tourniquet). Sans Gemini il resterait l'infrastructure : serveurs MCP, microservices, mémoire, mais plus personne pour comprendre le français ni choisir l'outil.
5. **Propriétés du dépôt de configuration.** Ont leur place dans le dépôt : nom du serveur MCP, URL des serveurs MCP, nom du modèle, température (non secrets, communs, modifiables). **La clé d'API ne doit jamais y figurer** : un dépôt Git garde l'historique, est copié, cloné et poussé ; une clé y serait exposée durablement (voir synthèse 8).

## Partie B

- **B.1.** *Points communs* : `CalculController`, `CalculGrpcService` et `CalculTools` sont trois « adaptateurs » minces qui reçoivent un appel dans un protocole, vérifient la limite, appellent la même `Calculatrice` et convertissent le résultat ou l'erreur dans le langage du client. *Différences* : le protocole (HTTP/URI, gRPC/Protobuf, MCP/JSON-RPC), le contrat (`@GetMapping`, `calcul.proto`, `@McpTool` avec descriptions destinées à un LLM) et le traitement des erreurs (HTTP 400, statut gRPC `INVALID_ARGUMENT`, exception au message en clair). On ne met pas `@McpTool` sur le contrôleur : le contrat REST est stable et destiné à des humains/clients ; les descriptions MCP, destinées au LLM, évoluent à leur rythme ; on évite qu'un changement d'un contrat casse l'autre et on garde un rôle par classe.
- **B.2.** L'outil est lu par le **LLM**, non par un programme : retourner `-1` ou `0` serait pris pour un résultat valide (« 7 divisé par 0 vaut 0 ») ; un message en clair (« Erreur : Division par 0 impossible ») est expliqué fidèlement à l'utilisateur. Constaté en D.8 Q4.
- **B.3 — expérience exécutée** (commit temporaire `calcul.max-operande=5000`, puis `POST /actuator/refresh` sur 8081 seulement ; commit retiré ensuite, limite remise à 2000 et rafraîchie) :

```
GET :8081/calcul/config                        -> maxOperande 5000      (8083 : 2000, non rafraîchie)
REST  GET :8081/calcul/somme?a=3000&b=1        -> 3001 [HTTP 200]       (8083 : 400 « operande hors limite (max 2000) »)
MCP   POST :8081/mcp somme {3000,1}            -> "3001", isError false (8083 : isError true, même message)
gRPC  (via historique POST /operations 3000+1) -> 201 (9091, instance 8081) puis 400 (9093, instance 8083), en alternance
```


Les trois accès (REST, gRPC, MCP) acceptent donc 3000 + 1 sur l'instance rafraîchie, sans redémarrage (`logs/b3-limite-5000.txt`). *Organisation qui n'écrit la limite qu'une fois* : déplacer la vérification dans `Calculatrice` (ou une classe `@ConfigurationProperties` `@RefreshScope` partagée, comme `HistoriqueParams` au TP5) ; les trois adaptateurs ne feraient plus que traduire l'exception `IllegalArgumentException` dans leur langage.

---

## Partie C

- **C.1.** Lignes communes à `enregistrerOperation` et `OperationController.creer` : vérifier l'opérateur, appeler `calcul-service` en gRPC (`CalculGrpcClient`), construire l'`Operation` et l'ajouter par `OperationService.ajouter`. Dans le code livré, ces étapes sont écrites deux fois (une fois dans le contrôleur REST, une fois dans `HistoriqueTools`), comme dans le listing de l'énoncé ; les deux classes ne partagent que `OperationService` (stockage) et `CalculGrpcClient` (calcul). Pour ne les écrire qu'une fois, on déplacerait « vérifier + calculer + ajouter » dans une méthode d'`OperationService` qui lèverait des exceptions ; le contrôleur les traduirait en statuts HTTP et l'outil MCP en phrases pour le LLM.
- **C.2.** C'est `historique-service` qui doit **garantir que le résultat enregistré est juste** : s'il reçoit un résultat calculé par l'agent (donc relayé par un LLM) il peut enregistrer une valeur recopiée de travers. En lui confiant « calcule puis enregistre », le résultat provient toujours de `calcul-service`, jamais du texte du LLM.

## Partie D

- **D.1.** Ordre pour la question 5 : (1) client → `GET /chat` d'assistant-service ; (2) **HTTPS vers Gemini** (prompt + 7 définitions d'outils) ; (3) Gemini répond par une demande d'appel `enregistrerOperation(somme, 8, 2)` ; (4) `tools/call` MCP vers historique-service (`POST :8082/mcp`, trace `MCP enregistrerOperation somme 8 2`) ; (5) historique-service interroge **Eureka** (`DiscoveryClient`), lit la métadonnée `grpc.port` d'une instance (tourniquet) et appelle `Calculer` en **gRPC** (trace `gRPC -> …:909x : somme`) ; (6) trace `gRPC somme 8,2` dans calcul-service ; (7) retour gRPC → l'opération est ajoutée → résultat MCP à l'agent ; (8) **second HTTPS vers Gemini** avec le résultat de l'outil ; (9) réponse en français. **Question 6** : deux appels d'outil successifs → **3 allers-retours** vers Gemini (un par outil + un pour la réponse finale) ; la trace de la question 6 montre bien deux `MCP enregistrerOperation`.
- **D.2 — expérience exécutée.**

Dans la configuration de D.4 (URL en dur), les six traces **MCP somme apparaissent toujours dans la console de l'instance 8081 seulement** (`tp7-ide-98` et `tp7-ide-97`) : l'URL `http://localhost:8081` est écrite en dur dans `assistant-service.properties`, le client MCP ne consulte pas Eureka et ignore 8083. Pour la question 5, les traces **gRPC somme alternent entre 8081 et 8083** (trois traces sur chacune des deux consoles pour les six questions : captures 15 et 16) : cet appel est fait par `CalculGrpcClient`, qui interroge Eureka à chaque appel et choisit l'instance en tourniquet (TP6, D.4). Différence : même cible logique (`calcul-service`), mais l'adresse est **dynamique** pour gRPC (annuaire + `CalculGrpcClient`) et **statique** pour MCP (propriété).
- **D.3 — exécutée** (conversation `autre`, question 9) : l'agent répond « Le résultat de la première opération est 10. Multiplié par 3, cela donne 30. », avec trace `MCP lireOperation 1` puis `MCP produit 10*3` (`tp7-ide-17`). Ce n'est pas l'effet attendu (un « je ne sais pas ce que désigne “la première” ») : *la mémoire de `autre` est vide*, mais l'agent a eu recours à l'outil `lireOperation` pour retrouver la « première opération » dans l'historique partagé. La mémoire de conversation (`ChatMemory`, par `conversationId`) n'est donc pas la seule source de contexte ; l'historique métier en est une autre. *Pour que la mémoire survive à un redémarrage* : remplacer le `ChatMemoryRepository` en mémoire par un dépôt persistant (JDBC), voire partagé entre instances.
- **D.4 — exécutée** (phrase « tu ne calcules jamais toi-même… » retirée, relancé, question 2) : la trace `MCP somme 8+2` est **toujours présente** dans calcul-service (rejeu du 2026-12-03 après recompilation dans IntelliJ : réponse `tp7-ide-100`, trace dans la console 8081 `tp7-ide-101` ; en STATELESS derrière la passerelle l'instance varie d'une requête à l'autre) : la description des outils et la température basse suffisent ici à pousser Gemini à utiliser l'outil. La phrase n'est donc pas la seule garantie, mais c'est la seule contrainte *explicite* : sans elle rien n'interdit au LLM de calculer lui-même sur une question plus simple ou ambiguë ; l'absence de trace ici est un résultat d'observation, non une garantie. La phrase a été remise (vérifié par `grep` : une occurrence dans `CalculatriceAgent`, fichier identique au dépôt) et l'assistant relancé ; une nouvelle question 2 a bien été traitée.

---

## Partie E

- **E.1.** La question 2 provoque **2 requêtes HTTP vers Gemini** (deux lignes `request:`, 816 puis 850 « prompt tokens » dans `logs/e1-debug-assistant-service.log` ; au rejeu IntelliJ du 2026-12-03, deux blocs « définition des outils » et 1129 « prompt tokens » pour la première requête, car la mémoire `tp7` était plus longue : `tp7-ide-92` à `94`), la question 1 en provoque **1** (pas d'outil). Retour à INFO rejoué le 2026-12-03 (commits `407f4d2` puis `0486a1e`, second refresh : `tp7-ide-102`, console sans dump DEBUG : `tp7-ide-103`). Modèle : la propriété chargée est `gemini-2.5-flash` (`tp7-ide-99`, source Config Server) et c'est la valeur demandée ; `gemini-3.5-flash-lite` dans les traces est le `modelVersion` rapporté par Google. La seconde requête de la question 2 contient **en plus** le message de l'assistant portant la demande d'appel `somme` (id, arguments) et le message `ToolResponse` avec le résultat `10`.
- **E.2.** Les définitions de tous les outils sont envoyées à chaque question ; avec des centaines d'outils : *taille du prompt* (jetons facturés et limites de contexte atteintes), *coût et latence* à chaque question même triviale, et *qualité du choix* du LLM qui se noie dans des descriptions proches (mauvais outil, hésitation). Parades : exposer un sous-ensemble par agent ou par intention, recherche préalable d'outils.

## Partie F

- **F.1.** D.4 : `http://localhost:8081` (adresse d'**instance** fixe, comme la route statique `http://localhost:8081` de E.2 du TP4) ; F.2 : `http://localhost:8888` + `endpoint=/calcul-service/mcp` (adresse de la **passerelle** + route dynamique, comparable à `lb://CALCUL-SERVICE` de E.3 du TP4 : le nom logique du service est résolu par Eureka). Pour MCP, c'est la **passerelle** (Spring Cloud Gateway + LoadBalancer + Eureka) qui joue le rôle que jouait le **LoadBalancer pour OpenFeign** au TP4 et **`CalculGrpcClient`** pour gRPC au TP6 : choisir l'instance. La différence : OpenFeign et `CalculGrpcClient` répartissent *côté client*, MCP répartit *côté passerelle*, car le client MCP ne connaît pas Eureka.
- **F.2.** *Sticky session* (affinité de session) dans la passerelle : tous les appels portant un même `Mcp-Session-Id` (ou un même client) vont à la même instance. Inconvénient : la répartition n'est plus homogène (une instance peut être surchargée), et si l'instance tombe, les sessions sont perdues ; la passerelle devient un composant à état (cookies / table d'affinité) plus complexe, et la mise à l'échelle et les redémarrages sont moins fluides.
- **F.3.** Un `POST /actuator/refresh` ne recrée que ce qui est *relu à chaud* : les beans `@RefreshScope`, les `@ConfigurationProperties` rebindées, les niveaux de journalisation (`logging.level.*`) et l'environnement. Il ne reconstruit **pas** les objets créés **une fois au démarrage** par l'auto-configuration : le serveur MCP (outils, protocole, nom), les clients MCP et leurs connexions, le client Gemini, les serveurs gRPC/Tomcat. Règle : *ce qui est lu à chaque utilisation* (limite lue par `Environment` dans `CalculTools`, niveau de trace) se change par refresh ; *ce qui est construit une fois* (connexions, protocole, URL) demande un redémarrage.

## Questions de synthèse

**1. Tableau A.3 : où la différence est-elle observée ?**

| Ligne A.3 | Étape d'observation |
|---|---|
| Client | D.8 : des phrases en français remplacent Swagger UI et les JSON |
| Programmes | `tp7-ide-01` et `tp7-ide-02` (consoles Run), `tp7-ide-24` (routes issues d'Eureka) ; F.1 (route ASSISTANT-SERVICE) |
| Dépendances Maven | B.1, C.1, D.2 : `spring-ai-starter-mcp-server-webmvc`, `…-mcp-client`, `…-model-google-genai` |
| Configuration | B.3, C.3, D.4, E.1 (refresh), F.2 (redémarrage) ; clé hors dépôt (D.1) |
| API de calcul/historique | B.4 : REST et gRPC inchangés + `POST /mcp` |
| Méthode appelable | B.2, C.2 : `@McpTool` sur `CalculTools`/`HistoriqueTools` |
| Appel entre microservices | D.8 Q5 : gRPC historique → calcul (trace sans « MCP ») |
| Découverte | `tp7-ide-25` (`tools/list`, sept outils) ; D.2 (Eureka pour gRPC, pas pour MCP) |
| Qui décide de l'appel | D.8 Q1/Q7/Q10 (le LLM refuse ou choisit) ; D.4 |
| Mémoire | D.8 Q9 ; D.3 |
| Erreurs | D.8 Q4 (message de l'outil expliqué) ; B.3 (400 REST, `INVALID_ARGUMENT` gRPC, `isError` MCP) |
| Dépendance externe | D.8 (2 à 3 s par réponse), E.1 (2 requêtes HTTPS Gemini), synthèse 8 (clé, quotas) |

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

**4. assistant-service, un microservice « comme les autres ».** *En commun avec historique-service* : module Maven Spring Boot 4.0.9 avec BOM Spring Cloud ; dépendances `spring-boot-starter-webmvc`, `spring-cloud-starter-netflix-eureka-client`, `spring-cloud-starter-config`, `actuator`, `springdoc` ; propriétés locales minimales (`spring.application.name`, port, `spring.config.import`, URL Eureka) et propriétés métier dans le dépôt de configuration (`assistant-service.properties`) ; inscription dans Eureka ; route dynamique `/assistant-service/**` de la passerelle ; entrée Swagger ; `POST /actuator/refresh`. *Ce qui le distingue* : aucune logique de calcul ni de stockage ; dépendances Spring AI (client MCP, Gemini) ; dépendance externe (Gemini) avec une clé hors dépôt ; il est *client* MCP (les deux autres sont serveurs) ; il a un état (mémoire de conversation) et un coût par appel. *Deux instances ?* Techniquement oui derrière la passerelle (Eureka + répartition) ; mais la mémoire `InMemoryChatMemoryRepository` est locale : la question suivante d'une conversation pourrait aller à l'autre instance, qui ne connaît pas l'historique (comportement D.3). Solution : un `ChatMemoryRepository` JDBC partagé (ou affinité de session).

**5. Prompt système, description des outils, température.**
- *Prompt* : sans la phrase « tu ne calcules jamais toi-même », le LLM peut répondre directement « 8 + 2 = 10 » (aucune trace, aucune limite vérifiée) ; trop strict, il refuse comme en Q1/Q7 (« JE NE SAIS PAS » à une salutation).
- *Descriptions des outils* : vide ou trompeuse (« additionne deux nombres » sur `division`) → mauvais outil ou paramètres inversés ; imprécise sur `soustraction` (« a et b ») → `b - a`.
- *Température* : trop haute (1,0), le même « Combien font 8 plus 2 ? » peut donner un raisonnement ou un outil différent d'une fois à l'autre, voire inventer un paramètre ; à 0,2 les réponses ont varié dans la forme (six formulations différentes en D.2) mais pas dans l'outil appelé.

**6. Erreurs impossibles / possibles.** *Impossibles* parce que calcul et enregistrement sont faits par les microservices : résultat arithmétique faux (le LLM ne calcule pas), opération enregistrée avec un résultat différent de celui de `calcul-service`, numéro ou contenu d'historique inventé, limite d'opérande contournée, division par zéro non détectée. *Possibles* : mauvais choix d'outil ou de paramètres (inversion `a`/`b`, mauvaise opération), absence d'appel d'outil (réponse inventée si le prompt est mal réglé), mauvaise interprétation de la question, refus à tort (Q1, Q7), mauvaise reformulation d'un résultat correct (ex. « 3.5 » vs « 3,5 »), indisponibilité de Gemini (quota 429), réponse qui explique mal une erreur d'outil.

**7. Structure d'appels.** L'agent appelle calcul-service et historique-service en **MCP** (adresse : propriété du dépôt de configuration, puis passerelle) ; historique-service appelle calcul-service en **gRPC** (adresse : Eureka + métadonnée `grpc.port`) ; l'agent appelle Gemini en **HTTPS**. L'agent n'a besoin ni d'OpenFeign ni de gRPC : il ne parle qu'MCP, qui est un contrat unique de découverte (`tools/list`) et d'appel (`tools/call`) ; c'est historique-service, qui détient la logique d'enregistrement, qui choisit gRPC pour joindre calcul-service. Une question qui enregistre une opération traverse **quatre protocoles** : HTTP (client/passerelle), HTTPS (Gemini), MCP (JSON-RPC sur HTTP) et gRPC (plus HTTP/REST pour Eureka, hors chaîne métier).

**8. Clé `GEMINI_API_KEY`.** *Deux risques si elle était dans `application.properties` poussé sur GitHub* : (1) usage frauduleux (quota/facturation consommés, abus de l'API au nom du propriétaire), repéré par des robots qui scrutent GitHub en quelques minutes ; (2) persistance dans l'historique Git (copies, forks, clones) : même supprimée du dernier commit, elle reste récupérable, et il faut la révoquer. *En production* : Config Server avec chiffrement `{cipher}` (valeur chiffrée dans le dépôt, déchiffrée par le serveur avec une clé de chiffrement qui, elle, n'est pas dans le dépôt) ou Vault (secret lu à l'exécution, rotation, audit, politiques d'accès) ; ou variable d'environnement injectée par l'orchestrateur. *Pourquoi pas dans `calculatrice-config-repo`* : ce dépôt est un dépôt Git partagé, versionné et archivé (il est même rendu sous forme de `.zip` avec son `.git`) : contrairement aux autres propriétés, la clé est un secret ; on ne la met pas dans un endroit conçu pour être lu, copié et conservé.

**9. Ajouter un canal (Telegram).** `CalculatriceAgent.repondre(conversationId, question)` ne connaît ni HTTP ni Telegram : il reçoit une chaîne et rend une chaîne. Un nouveau canal n'est qu'un adaptateur (contrôleur, webhook, bot) qui traduit son format en cet appel (avec un `conversationId` propre au canal/utilisateur). Les serveurs MCP et les microservices sont derrière l'agent : ils ne savent pas qui a posé la question ; ils ne changent donc pas.

**10. Construire et lancer sans IntelliJ.** Voir « Démarrage rapide » du README : `mvn clean package -DskipTests`, puis `java -jar` dans l'ordre eureka → config (avec `CONFIG_REPO_URI`) → calcul 8081 → calcul 8083 (`--server.port=8083 --spring.grpc.server.port=9093`) → historique → passerelle → assistant (avec `GEMINI_API_KEY` définie : `export GEMINI_API_KEY=…` ou `$env:GEMINI_API_KEY='…'`). Ces commandes sont celles des scripts de lancement utilisés pour tous les essais (mêmes jars, mêmes arguments) et ont été rejouées sur le dépôt final.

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
