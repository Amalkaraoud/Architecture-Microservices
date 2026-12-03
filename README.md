# TP7 — Microservices agentiques : Spring AI, serveurs MCP et agent Gemini (suite du TP6)

**Auteure : Amal Karaoud** — Master professionnel systèmes, réseaux et cloud computing, Faculté des sciences de Sfax.
Matière : Architecture MicroServices (MPSRCC1) — enseignantes : Corinne Amel ZAYANI, Amal ABID — 2026-2027.
Base : le TP6 ([Amalkaraoud/TP6-MS](https://github.com/Amalkaraoud/TP6-MS)), repris sans modification (REST, gRPC, Eureka, configuration, passerelle).

## Objectif et apport par rapport au TP6

L'utilisateur n'appelle plus l'API : il écrit en français, et un LLM (Gemini) choisit le microservice à appeler. Le TP7 ajoute au TP6 :

- **Parties B et C** : `calcul-service` (4 outils) et `historique-service` (3 outils) deviennent des **serveurs MCP** (`POST /mcp`, `@McpTool`) sans toucher à leur API REST ni à gRPC.
- **Partie D** : un nouveau microservice **`assistant-service`** (port 8090) : Spring AI + Gemini, client MCP des deux serveurs, mémoire de conversation, `GET /chat` et `GET /outils`.
- **Parties E et F** : traces DEBUG activées à chaud ; l'agent est routé par la passerelle, et les serveurs MCP sont atteints à travers elle (mode `STATELESS`).

Réponses aux questions A à F et aux 11 questions de synthèse : **[REPONSES.md](REPONSES.md)**. Compte rendu du TP6 : dépôt TP6 ci-dessus.

| Programme | Port | Rôle |
|---|---|---|
| eureka-service | 8761 | Annuaire |
| config-service | 9999 | Sert le dépôt Git `calculatrice-config-repo` |
| calcul-service (×2) | 8081 / 8083 (gRPC 9091 / 9093) | REST, gRPC, **MCP** |
| historique-service | 8082 | REST, client gRPC, **MCP** |
| gateway-service | 8888 | Passerelle, Swagger UI agrégé |
| assistant-service | 8090 | **Agent** (Gemini + client MCP) |

## Prérequis

JDK 17 ou plus, Maven 3.9+, IntelliJ IDEA 2026.3 (toute l'exécution a été faite dedans, les configurations sont dans `.run/`), accès Internet, ports ci-dessus libres. Spring Boot 4.0.9, Spring Cloud 2025.1.2, Spring gRPC 1.0.3, Spring AI 2.0.3 (dernière 2.0.x). La variable d'environnement `GEMINI_API_KEY` doit être définie localement.

## Démarrage rapide

```bash
unzip calculatrice-config-repo.zip -d /chemin/cfg                  # dépôt de configuration, avec son .git
export CONFIG_REPO_URI=file:///chemin/cfg/calculatrice-config-repo  # PowerShell : $env:CONFIG_REPO_URI = 'file:///C:/chemin/cfg/calculatrice-config-repo'
mvn clean package -DskipTests
java -jar eureka-service/target/eureka-service-0.0.1-SNAPSHOT.jar
java -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar --server.port=8083 --spring.grpc.server.port=9093
java -jar historique-service/target/historique-service-0.0.1-SNAPSHOT.jar
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar      # avant l'assistant (voir ci-dessous)
java -jar assistant-service/target/assistant-service-0.0.1-SNAPSHOT.jar  # avec GEMINI_API_KEY définie
```

Dans la configuration finale (F.2), l'agent ouvre ses connexions MCP **par la passerelle** : la passerelle démarre donc avant l'assistant, et on attend environ 30 s après le dernier service (cache Eureka de la passerelle).

| Commande | Résultat attendu |
|---|---|
| lignes de démarrage | `Tomcat started on port 8761 / 9999 / 8081 / 8083 / 8082 / 8090`, `Netty started on port 8888`, `Registered tools: 4` (calcul) et `3` (historique) |
| `GET :8761/eureka/apps` | CALCUL-SERVICE (2 instances), ASSISTANT-SERVICE, GATEWAY-SERVICE, HISTORIQUE-SERVICE, CONFIG-SERVICE |
| `GET :8081/calcul/config`, `GET :8082/operations/config` | `maxOperande` 2000, `maxOperations` 50 |
| `GET :8888/assistant-service/outils` | `200`, sept outils : `division, produit, somme, soustraction, enregistrerOperation, lireOperation, listerOperations` |
| `GET :8888/assistant-service/chat?question=Combien font 8 plus 2 ?` | `200`, « 8 plus 2 font 10. », trace `MCP somme 8+2` dans une instance de `calcul-service` |
| `GET :8888/assistant-service/chat?question=Enregistre la somme de 8 et 2` | `200`, opération n° 1 enregistrée ; traces `MCP enregistrerOperation`, `gRPC -> …:909x`, `gRPC somme 8,2` |
| 6 × `POST :8888/calcul-service/mcp` (`tools/call somme`) | `3` traces sur 8081 et `3` sur 8083 (mode `STATELESS`) |

Les requêtes sont dans [`requetes-tp7.http`](requetes-tp7.http) (client HTTP d'IntelliJ, sans clé). Tests : `mvn test` (3 tests, sans échec).

Sept programmes en marche, une console par programme (`started on port …`) :

![8761](screenshots/tp7-ide-49-port-8761-eureka.jpg)
*Console `eureka-service` : `Tomcat started on port 8761`.*

![9999](screenshots/tp7-ide-50-port-9999-config.jpg)
*Console `config-service` : port 9999.*

![8081](screenshots/tp7-ide-51-port-8081-calcul.jpg)
*Instance 1 de `calcul-service` : Tomcat 8081 et serveur gRPC 9091.*

![8083](screenshots/tp7-ide-52-port-8083-calcul.jpg)
*Instance 2 : Tomcat 8083 et serveur gRPC 9093.*

![8082](screenshots/tp7-ide-53-port-8082-historique.jpg)
*Console `historique-service` : port 8082.*

![8090](screenshots/tp7-ide-54-port-8090-assistant.jpg)
*Console `assistant-service` : port 8090.*

![8888](screenshots/tp7-ide-55-port-8888-passerelle.jpg)
*Console de la passerelle : `Netty started on port 8888`.*

![Eureka](screenshots/tp7-ide-90-eureka-cinq-services.png)
*`GET :8761/eureka/apps` (client HTTP d'IntelliJ) : CALCUL-SERVICE 2 instances (8081, 8083), ASSISTANT-SERVICE 8090, GATEWAY-SERVICE 8888, HISTORIQUE-SERVICE 8082, CONFIG-SERVICE 9999, tous `UP`.*

![IntelliJ](screenshots/tp7-ide-00-about-intellij.jpg)
*Help > About : IntelliJ IDEA 2026.3.0.1, dans lequel toutes les captures ci-dessous ont été prises.*

## B — `calcul-service` serveur MCP

Fichiers : `calcul-service/.../tools/CalculTools.java`, `pom.xml` (BOM `spring-ai-bom`, `spring-ai-starter-mcp-server-webmvc`), propriétés `spring.ai.mcp.server.*` dans le dépôt de configuration (commit `0121e6b`).

![Located environment 8081](screenshots/tp7-ide-70-b4-calcul-8081-config-located.jpg)
*B.4, instance 8081 : `Located environment: name=calcul-service, profiles=[default]` — la configuration vient du dépôt.*

![Registered tools 8081](screenshots/tp7-ide-71-b4-calcul-8081-registered-tools-4.jpg)
*B.4, instance 8081 : `Registered tools: 4`.*

![Located environment 8083](screenshots/tp7-ide-72-b4-calcul-8083-config-located.jpg)
*B.4, instance 8083 : configuration lue depuis le dépôt.*

![Registered tools 8083](screenshots/tp7-ide-73-b4-calcul-8083-registered-tools-4.jpg)
*B.4, instance 8083 : `Registered tools: 4`.*

**B.3 — la limite agit sur REST, gRPC et MCP.** `calcul.max-operande` passé à 5000 dans le dépôt, `POST /actuator/refresh` sur 8081 seulement, puis 3000 + 1 :

![config 8081](screenshots/tp7-ide-36-b3-config-8081.jpg)
*8081 : `maxOperande` 5000 après le refresh.*

![config 8083](screenshots/tp7-ide-37-b3-config-8083.jpg)
*8083 non rafraîchie : `maxOperande` 2000.*

![refresh 8081](screenshots/tp7-ide-38-b3-refresh-8081.jpg)
*`POST :8081/actuator/refresh` renvoie `calcul.max-operande` parmi les propriétés modifiées.*

![REST 8081](screenshots/tp7-ide-39-b3-rest-8081-3001.jpg)
*REST sur 8081 : `3001`.*

![REST 8083](screenshots/tp7-ide-40-b3-rest-8083-refus.jpg)
*REST sur 8083 : `400`, « operande hors limite (max 2000) ».*

![MCP 8081](screenshots/tp7-ide-41-b3-mcp-8081-3001.jpg)
*Outil MCP `somme` sur 8081 : « 3001 », `isError false`.*

![MCP 8083](screenshots/tp7-ide-42-b3-mcp-8083-refus.jpg)
*Outil MCP sur 8083 : `isError true`, même message.*

![gRPC 201](screenshots/tp7-ide-43-b3-grpc-historique-201.jpg)
*gRPC via `POST :8082/operations` : `201` quand l'appel tombe sur 8081 (9091).*

![gRPC 400](screenshots/tp7-ide-44-b3-grpc-historique-400.jpg)
*gRPC : `400` quand il tombe sur 8083 (9093), en alternance.*

![retour 2000](screenshots/tp7-ide-45-b3-refresh-retour-2000.jpg)
*Limite remise à 2000 et rafraîchie.*

## C — `historique-service` serveur MCP

Fichiers : `historique-service/.../tools/HistoriqueTools.java` (outils `enregistrerOperation`, `listerOperations`, `lireOperation`), propriétés MCP dans le dépôt (commit `780e1f5`).

![historique 8082](screenshots/tp7-ide-01-historique-8082-demarre.jpg)
*C.3 : `historique-service` redémarré, `Registered tools: 3`, `Tomcat started on port 8082`.*

## D — `assistant-service`, l'agent

Fichiers : `agent/CalculatriceAgent.java` (prompt système de l'énoncé, mémoire, outils MCP), `controller/AssistantController.java`, `application.properties` (la clé n'y est lue que par `${GEMINI_API_KEY}`) et `assistant-service.properties` dans le dépôt (commit `9b9dd1e`).

![assistant 8090](screenshots/tp7-ide-02-assistant-8090-demarre.jpg)
*D.7 : `assistant-service` démarré sur 8090, connexions MCP ouvertes, inscrit dans Eureka.*

![Config Server](screenshots/tp7-ide-03-config-server-deux-sources.jpg)
*`GET :9999/assistant-service/default` : deux sources (`assistant-service.properties`, `application.properties`), aucune clé.*

![outils](screenshots/tp7-ide-25-f1-outils.jpg)
*`GET /outils` : les sept outils découverts par `tools/list`.*

### D.8 — Dix questions (vrais appels à Gemini, conversation `tp7`, rejouées le 2026-12-03 : [`logs/rejeu-final-d8-f1.txt`](logs/rejeu-final-d8-f1.txt))

| N° | Question | Réponse obtenue | Traces | Verdict |
|---|---|---|---|---|
| 1 | Bonjour, que sais-tu faire ? | « JE NE SAIS PAS. » | aucune (conforme à la console attendue) | texte différent, écart noté |
| 2 | Combien font 8 plus 2 ? | « 8 plus 2 font 10. » | calcul : `MCP somme 8+2` | conforme |
| 3 | Multiplie 6 par 7 | « …42. » | calcul : `MCP produit 6*7` | conforme |
| 4 | Divise 7 par 0 | « La division par 0 est impossible. » (l'outil a renvoyé l'erreur) | calcul : `MCP division 7/0` | conforme |
| 5 | Enregistre dans l'historique la somme de 8 et 2 | opération n° 1, résultat 10 | historique : `MCP enregistrerOperation`, `gRPC -> …:9091` ; calcul : `gRPC somme 8,2` | conforme |
| 6 | Enregistre aussi le produit de 6 par 7, puis la division de 7 par 2 | n° 2 (42) et n° 3 (3.5) | deux `MCP enregistrerOperation` | conforme |
| 7 | Enregistre la racine de 9 | « JE NE SAIS PAS. » | aucune (attendu : `MCP enregistrerOperation` refusé) | écart du LLM noté |
| 8 | Quelles opérations ai-je enregistrées ? | liste n° 1, 2, 3 | historique : `MCP listerOperations` | conforme |
| 9 | Et maintenant, multiplie le résultat de la première par 3 | « …(10) multiplié par 3 donne 30. » | `MCP lireOperation 1`, `MCP produit 10*3` | conforme |
| 10 | Quelle est la capitale de la Tunisie ? | « JE NE SAIS PAS. » | aucune | conforme |

Les deux écarts (Q1, Q7) sont **reproductibles** : Q7 rejouée 5 fois (dont 2 en conversation neuve, mémoire vide) et Q1 rejouée 3 fois (dont 2 en conversation neuve) donnent toujours « JE NE SAIS PAS. » sans appel d'outil (requêtes de diagnostic dans `requetes-tp7.http`). Ce n'est donc pas un effet de la mémoire. Le code est identique à celui de l'énoncé (prompt système et descriptions d'outils vérifiés) ; la cause la plus probable, **déduite et non testée**, est que Gemini range « que sais-tu faire ? » et « la racine de 9 » dans le cas « ni calculs ni historique » du prompt (la description de `enregistrerOperation` ne cite que quatre opérateurs). **Exigence de l'énoncé (D.8)** : la colonne est titrée « Réponse attendue (le texte exact varie) » et le passage qui suit prévoit qu'une réponse peut ne pas correspondre : relancer la même question, car un LLM n'est pas déterministe, et « notez de tels écarts dans votre compte rendu : ils font partie des observations attendues ». L'exigence porte donc sur la **tenue du compte rendu**, pas sur un texte imposé : elle est satisfaite par ce paragraphe, les relances (Q7 ×5, Q1 ×3) et les réponses réellement observées, conservées telles quelles. Aucune correction du prompt n'a été appliquée, car il est identique à celui de l'énoncé ; la cause reste une hypothèse non testée.

![Q1](screenshots/tp7-ide-04-d8-q01.jpg)
*Q1 : réponse « JE NE SAIS PAS. », statut 200.*

![Q2](screenshots/tp7-ide-05-d8-q02.jpg)
*Q2 : « 8 plus 2 font 10. »*

![Q3](screenshots/tp7-ide-06-d8-q03.jpg)
*Q3 : produit 6 × 7 = 42.*

![Q4](screenshots/tp7-ide-07-d8-q04.jpg)
*Q4 : le message d'erreur de l'outil est expliqué, l'agent ne plante pas.*

![Q5](screenshots/tp7-ide-08-d8-q05.jpg)
*Q5 : opération n° 1 enregistrée (somme de 8 et 2 = 10.0).*

![Q6](screenshots/tp7-ide-09-d8-q06.jpg)
*Q6 : deux opérations enregistrées dans la même réponse.*

![Q7](screenshots/tp7-ide-10-d8-q07.jpg)
*Q7 : « JE NE SAIS PAS. » (écart).*

![Q8](screenshots/tp7-ide-11-d8-q08.jpg)
*Q8 : liste des opérations 1 à 3.*

![Q9](screenshots/tp7-ide-12-d8-q09.jpg)
*Q9 : la mémoire fournit le 10, résultat 30.*

![Q10](screenshots/tp7-ide-13-d8-q10.jpg)
*Q10 : « JE NE SAIS PAS. », hors sujet.*

![GET /operations](screenshots/tp7-ide-14-d8-operations-historique.jpg)
*`GET :8082/operations` : les trois opérations créées par l'agent (même `OperationService` que l'API REST).*

Traces des consoles (D.8, rejeu par la passerelle) :

![traces 8081](screenshots/tp7-ide-66-d8-swagger-trace-calcul-8081.jpg)
*Console 8081 : `MCP somme 8+2`, `gRPC somme 8,2`, `gRPC division 7,2`.*

![traces 8083](screenshots/tp7-ide-67-d8-swagger-trace-calcul-8083.jpg)
*Console 8083 : `MCP produit 6*7`, `MCP division 7/0`, `gRPC produit 6,7`, `MCP produit 10*3`.*

![traces historique](screenshots/tp7-ide-68-d8-swagger-trace-historique-8082.jpg)
*Console `historique-service` : `MCP enregistrerOperation`, `gRPC -> …:9091/9093`, `MCP listerOperations`, `MCP lireOperation 1`.*

![traces assistant](screenshots/tp7-ide-69-d8-swagger-trace-assistant-8090.jpg)
*Console `assistant-service` : questions et réponses de la conversation.*

### D.2, D.3, D.4

![D.2 8081](screenshots/tp7-ide-98-d2-console-8081-six-mcp-trois-grpc.png)
*D.2 (URL MCP en dur vers 8081, commit `04bc253`, assistant redémarré) : six questions 2 donnent six `MCP somme 8+2`, puis six questions 5 donnent trois `gRPC somme 8,2` sur 8081.*

![D.2 8083](screenshots/tp7-ide-97-d2-console-8083-trois-grpc.png)
*Console 8083 (démarrée juste avant) : trois `gRPC somme 8,2` et aucune trace MCP. La configuration F.2 a ensuite été rétablie (commit `c185c30`).*

![D.3](screenshots/tp7-ide-17-d3-autre-conversation.jpg)
*D.3, question 9 avec `conversation=autre` : l'agent relit l'historique par l'outil `lireOperation`.*

![D.4 réponse](screenshots/tp7-ide-100-d4-reponse-sans-phrase.png)
*D.4 (rejeu du 2026-12-03 16:28 : phrase « tu ne calcules jamais toi-même… » retirée, `7-Assistant-8090` recompilé et relancé dans IntelliJ, question 2 par la passerelle) : réponse « 8 plus 2 font 10. »*

![D.4 trace](screenshots/tp7-ide-101-d4-trace-calcul-8081.png)
*Console `3-Calcul-8081` : après le `Client initialize request` de 16:27:45 (le client MCP du nouvel assistant), la trace `MCP somme 8+2` est toujours présente. La phrase a ensuite été remise (une occurrence, `CalculatriceAgent` identique au dépôt) et l'assistant relancé.*

## E — Ce que voit le LLM

Commits `c282d5c` (DEBUG) puis `cf3b33d` (retour à INFO) dans le dépôt actif `C:\tmp\tp7-config\calculatrice-config-repo` (`CONFIG_REPO_URI` de `2-Config-9999`). `JournalOutilsAdvisor` et `SimpleLoggerAdvisor` journalisent, uniquement en DEBUG, le prompt et les définitions d'outils que Spring AI 2.0.3 n'écrit pas seul.

![refresh DEBUG](screenshots/tp7-ide-91-e1-refresh-logging-level.png)
*`POST :8090/actuator/refresh` : la réponse liste `logging.level.org.springframework.ai`, appliqué sans redémarrage.*

![prompt](screenshots/tp7-ide-92-e1-debug-prompt-memoire.png)
*Question 2 en DEBUG, point 1 : le prompt avec les messages précédents de la conversation `tp7` (mémoire) et la question, puis `définition des outils jointe à la requête : 7 outils`.*

![demande d'appel](screenshots/tp7-ide-93-e1-debug-demande-appel-somme.png)
*Points 2 et 3 : définitions des outils, puis la réponse de Gemini : pas de texte mais une demande d'appel `somme` avec `{"b":2,"a":8}`.*

![second envoi](screenshots/tp7-ide-94-e1-debug-second-envoi-resultat-10.png)
*Points 4 et 5 : second envoi avec la demande d'appel et la `ToolResponse` « 10 » ; la réponse finale est « 8 plus 2 font 10. »*

![retour INFO](screenshots/tp7-ide-102-e1-retour-info-refresh.png)
*Retour à INFO (rejeu du 2026-12-03 16:33 : commits `407f4d2` DEBUG puis `0486a1e` INFO) : le second `POST /actuator/refresh` (fichier `…163304.200.json`) liste de nouveau `logging.level.org.springframework.ai`.*

![console INFO](screenshots/tp7-ide-103-e1-retour-info-console.png)
*Console de l'assistant : `Refreshed keys : [config.client.version, logging.level.org.springframework.ai]`, puis la question 2 ne produit que les deux lignes `question` / `reponse`, sans dump DEBUG.*

![modèle effectif](screenshots/tp7-ide-99-e1-modele-effectif-config-server.png)
*`GET :8090/actuator/env/spring.ai.google.genai.chat.model` : la propriété effectivement chargée vient du Config Server (`assistant-service.properties`) et vaut `gemini-2.5-flash`.*

## F — L'agent derrière la passerelle

Le troisième `urls` de `gateway-service/.../application.yml` ajoute `assistant-service` au Swagger de la passerelle.

![Servers](screenshots/tp7-ide-23-f1-swagger-servers.jpg)
*F.1 : le document OpenAPI de l'assistant indique `http://localhost:8888/assistant-service` comme serveur.*

![routes](screenshots/tp7-ide-24-f1-routes-passerelle.jpg)
*`GET :8888/actuator/gateway/routes` : une route par service, dont ASSISTANT-SERVICE.*

![F.1 n°2](screenshots/tp7-ide-26-f1-chat-12-moins-5.jpg)
*F.1 n° 2 : « 12 moins 5 font 7. »*

![F.1 n°3](screenshots/tp7-ide-27-f1-enregistrement-n4.jpg)
*F.1 n° 3 : opération n° 4 enregistrée, la mémoire a fourni le calcul.*

![F.1 n°4](screenshots/tp7-ide-28-f1-operation-4.jpg)
*F.1 n° 4 : `{"id":4,"operateur":"soustraction","a":12,"b":5,"resultat":7.0}` dans `historique-service`.*

### F.2 — Les serveurs MCP derrière la passerelle

Réglage qui fonctionne (commit `7ff6b95`) : le client MCP résout `endpoint` contre `url`, donc le préfixe de route se place dans `endpoint` ; avec les valeurs littérales de l'énoncé, l'assistant ne démarre pas (404).

```properties
spring.ai.mcp.client.streamable-http.connections.calcul.url=http://localhost:8888
spring.ai.mcp.client.streamable-http.connections.calcul.endpoint=/calcul-service/mcp
spring.ai.mcp.client.streamable-http.connections.historique.url=http://localhost:8888
spring.ai.mcp.client.streamable-http.connections.historique.endpoint=/historique-service/mcp
# calcul-service.properties et historique-service.properties :
spring.ai.mcp.server.protocol=STATELESS
```

![404](screenshots/tp7-ide-29-f2-404-prefixe-dans-url.jpg)
*Valeurs de l'énoncé : `McpTransportException … 404`, l'assistant s'arrête.*

![STREAMABLE](screenshots/tp7-ide-30-f2-streamable-session-terminee.jpg)
*Avec `endpoint` corrigé mais serveurs en STREAMABLE : `MCP session … terminated` (la session ouverte sur une instance est inconnue de l'autre).*

![STATELESS 8081](screenshots/tp7-ide-31-f2-stateless-console-8081.jpg)
*STATELESS, console 8081 : traces `MCP somme 8+2`.*

![STATELESS 8083](screenshots/tp7-ide-32-f2-stateless-console-8083.jpg)
*STATELESS, console 8083 : les traces `MCP somme 8+2` se répartissent entre les deux instances.*

![arrêt 8083](screenshots/tp7-ide-33-f2-arret-8083.jpg)
*Arrêt de l'instance 8083.*

![réponse après arrêt](screenshots/tp7-ide-34-f2-reponse-apres-arret.jpg)
*L'agent répond toujours « 8 plus 2 font 10. »*

![traces après arrêt](screenshots/tp7-ide-95-f2-instance-8081-seule-six-somme.png)
*Rejeu du 2026-12-03 : 8083 arrêtée (désinscrite d'Eureka), six questions 2 par la passerelle : six `MCP somme 8+2`, tous sur 8081.*

![question 8](screenshots/tp7-ide-96-f2-question-8-apres-relance-8083.png)
*8083 relancée, question 8 : « Voici vos opérations enregistrées : n° 1 à n° 4 » (l'outil `listerOperations` passe par `POST :8888/historique-service/mcp`).*

## Versionnement

`git log --oneline` de `calculatrice-config-repo` (archive `calculatrice-config-repo.zip`, HEAD `0486a1e`) ; les commits `01fff4e … de5f098` sont ceux du TP5 et du TP6 :

```
0486a1e E.1 (rejeu 2026-12-03) : retour des traces Spring AI au niveau INFO                              E.1 (rejeu)
407f4d2 E.1 (rejeu 2026-12-03) : traces Spring AI en DEBUG                                               E.1 (rejeu)
c185c30 D.2 : retour a la configuration F.2 (MCP via la passerelle)                                      rejeu D.2
04bc253 D.2 (rejeu pour capture) : URL MCP en dur vers 8081 et 8082                                      rejeu D.2
cf3b33d E.1 : retour des traces Spring AI au niveau INFO                                                  E.1 (2026-12-03)
c282d5c E.1 : traces DEBUG de Spring AI (assistant-service)                                               E.1 (2026-12-03)
7ff6b95 Passerelle : prefixe des routes dans endpoint (le client MCP resout /mcp contre l'URL de base)   F.2
73f0692 Serveurs MCP sans session (STATELESS) derriere la passerelle                                     F.2
13ea75b Serveurs MCP atteints a travers la passerelle                                                    F.2
d0f5c32 Retour des traces Spring AI au niveau INFO                                                        E.1 (2026-12-02)
d20bfaa Traces DEBUG de Spring AI (assistant-service)                                                     E.1 (2026-12-02)
9b9dd1e Configuration d'assistant-service                                                                 D.4
780e1f5 Serveur MCP d'historique-service                                                                  C.3
0121e6b Serveur MCP de calcul-service                                                                     B.3
01fff4e … de5f098 (7 commits TP5 et TP6)
```

L'arbre de `0486a1e` ne diffère de celui de `7ff6b95` que par les deux lignes finales (commentaire et `logging.level.org.springframework.ai=INFO`, retour à INFO demandé par E.1) : les six commits du 2026-12-03 ne changent pas la configuration fonctionnelle.

## Points à noter

- **Ajouts au code de l'énoncé** : `OutilsMcpConfig` (une erreur d'outil en texte brut provoquait un HTTP 500 avec Spring AI 2.0.3 ; elle est renvoyée en JSON au LLM), un bean `OpenAPI` dans `assistant-service` (zone Servers de Swagger), `eureka.client.refresh.enable=false` (comme `calcul-service`).
- **Captures** : toutes prises dans IntelliJ IDEA 2026.3 (fenêtres Run et Services), sans barre des tâches. Les pages Swagger UI de D.8 et F.1 ne sont pas reproduites : les questions D.8 sont attestées par les captures du client HTTP d'IntelliJ (`tp7-ide-04` à `13`) et par les consoles.
- **Modèle** : la propriété chargée est `gemini-2.5-flash` (valeur de l'énoncé, source `assistant-service.properties` du Config Server, vérifiée par `/actuator/env`, capture `tp7-ide-99`). Le modèle demandé à l'appel est cette valeur (`GoogleGenAiChatOptions.getModel()`, lu dans le bytecode de Spring AI 2.0.3) ; le champ `model` des traces DEBUG est en revanche `modelVersion`, rapporté par l'API de Google dans sa réponse. L'écart avec `gemini-3.5-flash-lite` vient donc du côté Google, pas d'une configuration locale (déduit ; la raison pour laquelle Google annonce cette version n'est pas testée). L'énoncé fixe `gemini-2.5-flash` et autorise le nom noté en D.1 : rien à changer.
