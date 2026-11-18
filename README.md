# TP4 — Gestion bancaire avec CQRS et Event Sourcing

**Réalisé par : Majda Ait Lamouden**  
**Filière : II-BDCC 3**  
**Module : Systèmes Distribués et DevOps**

## Objectif et environnement

L'application sépare les commandes bancaires du modèle utilisé pour consulter les comptes. L'état de l'agrégat est reconstitué à partir de ses événements ; les consultations s'appuient sur des projections relationnelles. Les opérations sont également transmises au navigateur par Server-Sent Events.

Le projet utilise Java 21, Spring Boot 3.3.5, Axon Framework 4.10.3, Spring Data JPA et Springdoc OpenAPI. L'infrastructure distribuée associe PostgreSQL 17.6, pgAdmin 8.13 et Axon Server 2024.2.4.

```mermaid
flowchart LR
 UI[Navigateur / Swagger] --> CC[Contrôleur de commandes]
 CC --> CG[CommandGateway]
 CG --> Aggregate[AccountAggregate]
 Aggregate --> Store[(Event Store Axon Server)]
 Store --> Projection[AccountProjection]
 Projection --> PG[(PostgreSQL : accounts et account_operations)]
 UI --> QC[Contrôleur de requêtes]
 QC --> QG[QueryGateway]
 QG --> QH[AccountQueryHandler]
 QH --> PG
 Projection --> Emitter[QueryUpdateEmitter]
 Emitter --> SSE[Subscription Query / SSE]
 SSE --> UI
```

## Démarrage

Un JDK 21 et Maven 3.9 sont nécessaires pour compiler le projet. Les scripts de démarrage utilisent l'installation Java 21 Debian/Ubuntu ; `JAVA21_HOME` permet de sélectionner une autre installation.

```bash
mvn clean verify
# Première étape : Event Store JPA sur une base H2 en mémoire
./start.sh memory
python3 verification/check.py --mode memory
./stop.sh
# Architecture avec Event Store distribué et projections PostgreSQL
./start.sh
python3 verification/check.py --mode axon
./stop.sh
```

`scripts/prepare.py` génère les mots de passe locaux dans `.env`, exclu de Git. Les données PostgreSQL et Axon Server sont conservées dans des volumes Docker. Les PID et journaux temporaires sont placés dans `.runtime/`.

| Interface | Adresse |
|---|---|
| Tableau de bord bancaire | http://localhost:8484 |
| Swagger UI | http://localhost:8484/swagger-ui/index.html |
| Axon Server | http://localhost:8024 |
| Canal gRPC Axon | localhost:8124 |
| PostgreSQL | localhost:5434, base `cqrs`, utilisateur `majda` |
| pgAdmin | http://localhost:5054, compte `majda@example.com` |
| Console H2, profil `memory` | http://localhost:8484/h2-console |

## Première étape : Event Store local

Le profil `memory` désactive la connexion Axon Server et configure une base H2 temporaire. Axon utilise son Event Store JPA dans cette base. L'historique peut être consulté dans `DOMAIN_EVENT_ENTRY`, séparément des tables de projection.

L'URL JDBC de la console est `jdbc:h2:mem:cqrs-memory`, avec l'utilisateur `sa` et un mot de passe vide. La capture présente les événements réellement enregistrés lors du scénario de vérification.

![Événements persistés dans le store JPA local](screenshots/06-memory-event-store.png)

Les données de ce profil disparaissent à l'arrêt. Ce comportement facilite l'étude du mécanisme sans nécessiter d'infrastructure externe.

## Côté commande : décision et évolution

Les commandes sont des objets immuables portant `@TargetAggregateIdentifier`. `AccountCommandController` les transmet au `CommandGateway`. L'agrégat `AccountAggregate`, identifié par `@AggregateIdentifier`, vérifie les règles métier avant de publier un événement.

La création exige un solde initial strictement positif et une devise de trois lettres majuscules. Elle produit successivement `AccountCreatedEvent` et `AccountActivatedEvent`. Les crédits et débits exigent un compte activé et un montant positif ; un débit dépassant le solde disponible est refusé. La suspension empêche les opérations financières jusqu'à réactivation.

Les méthodes `@CommandHandler` décident des événements à produire. Les méthodes `@EventSourcingHandler` appliquent ces événements à l'état interne. Une commande refusée ne modifie donc ni l'historique ni le solde.

| Méthode | Endpoint | Fonction |
|---|---|---|
| POST | `/commands/accounts` | Créer et activer un compte |
| POST | `/commands/accounts/{id}/credit` | Créditer un montant |
| POST | `/commands/accounts/{id}/debit` | Débiter un montant |
| PUT | `/commands/accounts/{id}/status` | Suspendre ou réactiver |

Une commande traitée retourne 202. La projection de lecture étant asynchrone, ce code ne garantit pas que le navigateur a déjà reçu sa mise à jour. Les contrôles attendent explicitement l'état projeté attendu.

![Création exécutée depuis Swagger UI](screenshots/01-swagger-command.png)

## Événements et Event Store distribué

Les événements immuables décrivent la création, l'activation, le crédit, le débit et les changements de statut. Ils portent un horodatage fourni par une horloge injectée, ce qui permet des tests déterministes. La sérialisation des événements et des messages utilise Jackson JSON.

Dans le profil par défaut, Axon Server conserve les événements et assure les échanges distribués par gRPC. La base PostgreSQL héberge le modèle de lecture et les données techniques des processeurs ; elle n'est pas la source de vérité du solde de l'agrégat.

![Application connectée à Axon Server](screenshots/04-axon-server.png)

`GET /query/accounts/{id}/events` consulte l'Event Store et expose la séquence des événements du compte. Le scénario vérifie que les numéros sont ordonnés et qu'une commande refusée ne crée aucun événement supplémentaire.

## Côté lecture : projections et requêtes

`AccountProjection` écoute les événements dans le groupe de traitement `accounts`. Il met à jour les entités JPA `Account` et `AccountOperation`. Les mises à jour de solde et l'enregistrement de l'opération s'effectuent dans une transaction ; l'identifiant de l'événement sert d'identifiant à l'opération pour éviter une double application.

`AccountQueryHandler` traite les requêtes du `QueryGateway`. Les réponses contenant des collections sont encapsulées dans des DTO typés afin de conserver le type des éléments lors de leur sérialisation JSON par Axon Server. Le contrat HTTP expose toujours une liste de comptes et un relevé comprenant le compte et ses opérations.

![Relevé bancaire obtenu depuis Swagger UI](screenshots/02-swagger-statement.png)

Les principales consultations sont `/query/accounts`, `/query/accounts/{id}` et `/query/accounts/{id}/events`.

![Modèle de lecture consulté dans PostgreSQL avec pgAdmin](screenshots/05-postgresql-projections.png)

## Suivi temps réel et reconstruction

`GET /query/accounts/{id}/watch` ouvre une subscription query. Le client reçoit d'abord l'historique des opérations, puis les nouvelles opérations émises par `QueryUpdateEmitter`. Le résultat de souscription est fermé lors de la déconnexion du client.

Le tableau de bord permet de créer un compte, de créditer, débiter, suspendre et réactiver. Il affiche le solde provenant du modèle de lecture et la dernière notification SSE reçue.

![Mise à jour bancaire reçue dans le tableau de bord](screenshots/03-live-cqrs.png)

`POST /query/accounts/replay` arrête le processeur de projection, réinitialise son token, nettoie les deux tables de lecture via `@ResetHandler`, puis relance le traitement des événements. Cette opération ne modifie pas l'Event Store.

La vérification crée un compte de 1 000 MAD, le crédite de 250 MAD et le débite de 100 MAD. Un crédit supplémentaire de 25 MAD, effectué après ouverture d'une souscription SSE, porte le solde à 1 175 MAD. Après reconstruction, ce solde et les trois opérations sont retrouvés à partir des sept événements sources. La capture du navigateur comprend ensuite un crédit interactif supplémentaire de 50 MAD.

## Validation et limites

Les sept tests d'agrégat couvrent création, activation, crédit, découvert interdit, compte suspendu, réhydratation après crédit et réactivation. Les vingt contrôles HTTP ont été exécutés dans chacun des deux profils. Ils vérifient notamment les commandes refusées, les événements ordonnés, les DTO distribués, une notification reçue après ouverture du flux et la reconstruction fidèle des projections. Les résultats sont conservés dans `verification/`.

Le modèle de lecture présente une cohérence éventuelle : un décalage bref peut exister entre l'enregistrement d'une commande et sa consultation. L'infrastructure locale comporte une instance par composant ; l'authentification, la haute disponibilité et l'exploitation des processeurs sur plusieurs nœuds nécessiteraient une configuration complémentaire.
