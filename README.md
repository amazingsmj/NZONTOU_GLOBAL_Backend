# NZOUNTOU GLOBAL — Backend API (Monolithe Modulaire Option A • Spring Boot 3 / Java 21)

Backend modulaire **NZOUNTOU GLOBAL** (*« Une Vision Sans Limite »*) structuré selon l'**Architecture Option A** : **1 seul conteneur Spring Boot 3 / Java 21** regroupant **8 modules métier étanches** (`iam`, `media`, `feed`, `immo`, `auto`, `events`, `travel`, `ps`) et un module technique **Transactional Outbox (`outbox`)**, chacun cloisonné sur son propre **schéma PostgreSQL 16** sans aucune clé étrangère inter-schémas ni colonne `JSONB`.

> Les paiements en ligne Orange Money / MTN MoMo sont différés en Phase 2/3 : la plateforme se concentre sur l'indexation des 5 pôles officiels (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL AGENCY`, `P.S. (DYNZ Services)`), la mise en relation directe (WhatsApp, suivi de dossiers, billetterie QR, calculateur de devis) et la fraîcheur automatique des annonces (`J+15`).

---

## 1. Stack technique

| Composant | Version / Détail | Rôle |
| --- | --- | --- |
| **Langage & Runtime** | Java `21` | Exécution backend |
| **Framework** | Spring Boot `3.3.0` (Web, Security, Validation, Data JPA, Data Redis, Actuator, Scheduling) | API REST modulaire, sécurité et persistance |
| **Base de données** | PostgreSQL `16` (`postgres:16-alpine`), Flyway (`flyway-core`, `flyway-database-postgresql`) | 9 schémas logiques isolés (`V1`–`V9`), 16 tables métier + `outbox_events`, 26 `ENUM`s |
| **Cache, OTP, Streams & Rate-Limit** | Redis `7` (`redis:7-alpine`) | OTP atomiques (Lua), verrouillage multi-clés login (compte + IP), anti-replay TOTP, Redis Streams `P0`/`P1`/`P2` (`MAXLEN ~ 10000`) |
| **Stockage objet S3** | MinIO (`io.minio:minio:8.5.7`) | 3 buckets Zero-Trust : `nzountou-quarantine`, `nzountou-public-media`, `nzountou-private-vault` |
| **Authentification & Crypto** | JJWT `0.12.6` (HS256 `iss`/`aud`), BCrypt(12), TOTP RFC 6238, AES-256-GCM (`TOTP_ENCRYPTION_SECRET`), HMAC-SHA256 | JWT access (15 min), rotation & révocation famille refresh token, 2FA TOTP partenaires/admins, Meta WhatsApp Cloud API (`RestClient`) |
| **Documentation API** | `springdoc-openapi-starter-webmvc-ui:2.6.0` | Swagger UI & OpenAPI (actif hors `prod-ovh`) |
| **Utilitaires & Tests** | Guava `33.2.1-jre`, H2 `2.3.232` (mode PostgreSQL), `spring-security-test:6.2.2` | Suite d'intégration complète (`22` tests sur `8` classes) |

---

## 2. Architecture Option A : 8 Modules & 9 Schémas SQL (`V1`–`V9`)

| Module Java (`cm.nzountou.global`) | Schéma SQL & Migration | Tables | Responsabilité clé |
| --- | --- | --- | --- |
| `modules.iam` | `iam_db` ([`V1__iam_db.sql`](src/main/resources/db/migration/V1__iam_db.sql)) | `users`, `user_sessions` | OTP acheteur, mot de passe + TOTP RFC 6238, JWT HS256, rotation sessions |
| `modules.media` | `media_db` ([`V2__media_db.sql`](src/main/resources/db/migration/V2__media_db.sql)) | `media_assets`, `duplicate_flags` | URL pré-signées MinIO, quarantaine `PENDING -> CLEAN`, détection doublons pHash |
| `modules.feed` | `feed_db` ([`V3__feed_db.sql`](src/main/resources/db/migration/V3__feed_db.sql)) | `feed_items`, `favorites`, `alerts`, `contact_leads` | Fil unifié (CQRS depuis Outbox), clics WhatsApp, `/r/{refCode}`, favoris, alertes, leads |
| `modules.immo` | `immo_db` ([`V4__immo_db.sql`](src/main/resources/db/migration/V4__immo_db.sql)) | `properties` | Immobilier (terrains, villas, immeubles, lotissement), rendement locatif, `J+15` |
| `modules.auto` | `auto_db` ([`V5__auto_db.sql`](src/main/resources/db/migration/V5__auto_db.sql)) | `vehicles` | Véhicules (`LHD_DIRECT` vs `CONVERTED`, moteur non ouvert, jamais taxi), `J+15` |
| `modules.events` | `events_db` ([`V6__events_db.sql`](src/main/resources/db/migration/V6__events_db.sql)) | `event_offers`, `event_registrations` | Événements, places atomiques (`PESSIMISTIC_WRITE`), annulation, e-billets QR |
| `modules.travel` | `travel_db` ([`V7__travel_db.sql`](src/main/resources/db/migration/V7__travel_db.sql)) | `travel_offers`, `travel_files` | Programmes Études/Travail/Formations/Visas/Navettes & suivi dossiers candidats |
| `modules.ps` | `ps_db` ([`V8__ps_db.sql`](src/main/resources/db/migration/V8__ps_db.sql)) | `service_packages`, `service_options` | Packs P.S. / DYNZ Services et calculateur de devis instantané côté serveur |
| `modules.outbox` | `outbox_db` ([`V9__outbox_events.sql`](src/main/resources/db/migration/V9__outbox_events.sql)) | `outbox_events` | Relai asynchrone `AFTER_COMMIT` + `REQUIRES_NEW` (`PESSIMISTIC_WRITE`, ordre par agrégat, isolation poison-pill `FAILED`), Redis Streams `P0`/`P1`/`P2`, propagation `cover_url` & job `J+15` |

### Socle commun (`config` & `common`)
- **`config`** : `NzountouProperties` (`Security` avec `totpEncryptionSecret` distinct, `Whatsapp`, `Outbox`), `SecurityConfig` (stateless JWT, CSRF cookie `SameSite=Lax; Secure`, CORS, headers de sécurité), `HttpClientConfig` (`RestClientCustomizer` timeouts `3s`/`5s`), `OpenApiConfig` (`@Profile("!prod-ovh")`).
- **`common`** : `ApiError`, `DomainException`, `GlobalExceptionHandler` (incluant `ArithmeticException` 400 & `DataIntegrityViolationException` 409), `CryptoUtils`, `OfferCodeUtils` (génération codes `NG-*`, slugs SEO, contrôle BOLA et masquage de `commissionFcfa`), `OfferOwnershipProvider` & `ExpirableOfferService`, `PlatformController`.

---

## 3. Démarrage local (Docker Compose complet ou hybride)

### Option A — Tout le système en 1 commande (`backend/docker-compose.yml`)
Le fichier [`docker-compose.yml`](docker-compose.yml) démarre les **10 services** de l'écosystème NZOUNTOU GLOBAL sur un réseau Docker unifié (`postgres`, `pgadmin`, `redis`, `minio`, `minio-init`, `clamav`, `backend`, `workers`, `frontend-web`, `frontend-admin`).

1. Copier [`backend/.env.example`](.env.example) vers `backend/.env` (ou réutiliser `../.env`) et remplacer les valeurs `CHANGE_ME_*` :
   ```bash
   cd backend
   cp .env.example .env
   ```
2. Construire et démarrer tout le système :
   ```bash
   docker compose --env-file .env up -d --build
   ```
   *(Ou depuis la racine du dépôt en réutilisant le `.env` racine : `docker compose -f backend/docker-compose.yml --env-file .env up -d --build`)*
3. Vérifier l'état des conteneurs et des services :
   ```bash
   docker compose -f backend/docker-compose.yml --env-file .env ps -a
   ```

| Service | URL locale | Rôle |
| --- | --- | --- |
| **Portail Web & PWA (`frontend-web`)** | `http://localhost:5173` | Vitrine publique `W01–W04` (proxy Nginx `/api/` & `/r/` → `backend:8080`) |
| **Console Back-Office (`frontend-admin`)** | `http://localhost:5174` | Admin & Partenaires `W05–W08` (proxy Nginx `/api/` → `backend:8080`) |
| **Backend API & Swagger (`backend`)** | `http://localhost:8080` | Redirige automatiquement `/` vers `/swagger-ui/index.html` en profil `dev` (`401` en `prod-ovh`) |
| **pgAdmin 4 (`pgadmin`)** | `http://localhost:5050` | Administration PostgreSQL 16 (serveur `NZOUNTOU GLOBAL` pré-configuré via `docker/pgadmin/servers.json`) |
| **Console MinIO (`minio`)** | `http://localhost:9001` | Stockage S3 3 buckets (API S3 sur `http://localhost:9000`) |
| **PostgreSQL 16 / Redis 7** | `127.0.0.1:15432` / `127.0.0.1:16379` | Ports hôtes décalés pour éviter toute collision avec PG/Redis locaux |

> **Comptes locaux de développement (`dev` uniquement)** :
> - `DEV_BOOTSTRAP_*` (`DevBootstrapUserRunner`, `@Profile("dev")`) + `nzountou.security.dev-allow-no-totp: true` (désactivés explicitement en `prod-ovh`) permettent de se connecter avec un identifiant simple (ex. `Smj`) sur `frontend-web` (`WEB_PUBLIC`, onglet *Compte*) et `frontend-admin` (`BACKOFFICE`) sans code TOTP tant que la 2FA n'est pas enrôlée.
> - **pgAdmin 4** tourne en mode desktop direct (`PGADMIN_CONFIG_SERVER_MODE=False`, aucun écran de connexion pgAdmin) ; pour ouvrir le serveur PostgreSQL pré-configuré (`NZOUNTOU GLOBAL`), saisissez `POSTGRES_PASSWORD`.
> - **OTP WhatsApp en `dev` (`WHATSAPP_ENABLED=false`)** : aucun SMS/message Meta réel n'est envoyé ; le code OTP à 6 chiffres s'affiche dans les logs backend (`docker logs nzountou-backend | grep DEV-OTP`), uniquement sous le profil `dev`. Pour un envoi réel, configurez `WHATSAPP_ENABLED=true`, `WHATSAPP_PHONE_NUMBER_ID` et `WHATSAPP_API_TOKEN` (template Meta `nzountou_otp_auth`).

> **Variables utiles dans `backend/.env.example`** :
> - `MINIO_PUBLIC_ENDPOINT` (défaut `http://localhost:9000`) : permet au backend conteneurisé de signer les URLs pré-signées MinIO hors-ligne (`region="us-east-1"`) avec un hôte joignable depuis le navigateur.
> - `WORKERS_CONTEXT`, `FRONTEND_WEB_CONTEXT`, `FRONTEND_ADMIN_CONTEXT` : chemins de build relatifs à `backend/` (défauts `../workers`, `../frontend-web`, `../frontend-admin`).
> - `VITE_MEDIA_PUBLIC_BASE_URL`, `VITE_WHATSAPP_NUMBER`, `VITE_PUBLIC_SITE_URL` : arguments build-time transmis aux Dockerfiles frontends.

### Option B — Développement backend sur l'hôte (Maven)
1. Copier le fichier d'environnement à la racine :
   ```bash
   cp .env.example .env
   ```
2. Démarrer uniquement l'infrastructure (`PostgreSQL 16`, `Redis 7`, `MinIO`) :
   ```bash
   docker compose up -d
   ```
3. Lancer l'API avec le profil `dev` :
   ```bash
   SPRING_PROFILES_ACTIVE=dev mvn -f backend/pom.xml spring-boot:run
   ```

> **Profils Spring Boot ([`application.yml`](src/main/resources/application.yml))** :
> - Aucun profil par défaut (`spring.profiles.default` absent) pour prévenir tout démarrage en mode dev sur un serveur de production.
> - En `prod-ovh` : Swagger UI (`/swagger-ui.html`, `/v3/api-docs`) est désactivé, `localhost` est rejeté en CORS, et `OtpStoreConfig` / `OutboxConfig` échouent au démarrage hors `dev`/`test` si Redis n'est pas disponible.
> - La passerelle WhatsApp Cloud API (`WhatsAppCloudOtpDeliveryGateway`) s'active avec `nzountou.whatsapp.enabled=true` (URL HTTPS publique + `WHATSAPP_PHONE_NUMBER_ID` numérique + `WHATSAPP_API_TOKEN` requis) ; sinon `LoggingOtpDeliveryGateway` sert de repli sûr.
> - `server.forward-headers-strategy: native` permet à Tomcat `RemoteIpValve` d'appliquer `internal-proxies` pour la fiabilité du rate-limit IP.
> - La propriété `hibernate.type.prefer_native_enum_types: true` + `?stringtype=unspecified` assure l'alignement de `ddl-auto: validate` avec les 26 `ENUM`s PostgreSQL natifs des migrations `V1`–`V9`.

### Conteneurisation & CI/CD (`backend/`)
- [`Dockerfile`](Dockerfile) : build multi-stage (`maven:3.9-eclipse-temurin-21-alpine` → runtime `eclipse-temurin:21-jre-alpine`), exécution non-root (`nzountou`), `-XX:MaxRAMPercentage=75.0`, `HEALTHCHECK` sur `/actuator/health`.
- [`.dockerignore`](.dockerignore) & [`.gitignore`](.gitignore) : exclusion stricte de `target/`, `.git/`, `.env*`, clés/certificats (`*.pem`, `*.key`, `*.p12`, `*.jks`).
- [`.github/workflows/ci.yml`](.github/workflows/ci.yml) : pipeline GitHub Actions (`permissions: contents: read`, Temurin Java 21, cache Maven, `mvn -B package`).

---

## 4. Endpoints API implémentés (`/api/v1`)

### Plateforme & Métadonnées
| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `GET` | `/api/v1/health` | Public | Santé API (`{ status, service, timestamp }`) |
| `GET` | `/api/v1/meta/pillars` | Public | Retourne les 5 pôles officiels (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL`, `PS`) sans préfixe `NZOUNTOU` |
| `GET` | `/actuator/health`, `/actuator/info` | Public (`health`), Authentifié (`info`) | Détails `health` réservés à `ADMIN` / `SUPER_ADMIN` |

### IAM & Sessions (`/api/v1/auth`)
| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/otp/request` | Public | Retourne toujours `202 OTP_SENT` (anti-énumération : aucun OTP émis pour `PARTNER`/`ADMIN`/suspendus) ; envoi Meta WhatsApp Cloud API si activé ; normalisation CM (`655190279` → `+237655190279`) ; rate-limit IP |
| `POST` | `/api/v1/auth/otp/verify` | Public | Surfaces `MOBILE` ou `WEB_PUBLIC` uniquement (`BACKOFFICE` -> `403`) ; crée/authentifie `BUYER` ; rate-limit IP |
| `POST` | `/api/v1/auth/register` | Public | Inscription directe `BUYER` par mot de passe (≥ 8 chars, lettre + chiffre), `BACKOFFICE` interdit (`403`), normalisation CM, rate-limit IP |
| `POST` | `/api/v1/auth/login` | Public | BCrypt(12) à temps constant ; 2FA TOTP obligatoire hors `BUYER` (sauf `dev-allow-no-totp` en `dev`) ; verrouillage double (`compte` + `IP`) ; message uniforme |
| `POST` | `/api/v1/auth/refresh` | Public | Verrou `PESSIMISTIC_WRITE`, rotation + révocation famille complète en cas de réutilisation (`401`) ; rate-limit IP |
| `POST` | `/api/v1/auth/logout` | Public | Révoque toute la famille de sessions associée (`204`) |
| `GET`/`PATCH` | `/api/v1/auth/me` | Authentifié | Lecture et mise à jour du profil (`fullName`, `city`) sans modifier le rôle |
| `POST` | `/api/v1/auth/change-password` | Authentifié | Changement de mot de passe + révocation de toutes les sessions actives (`204`) |
| `POST` | `/api/v1/auth/totp/setup`, `/totp/confirm` | Authentifié | Enrôlement 2FA TOTP (jeton temporaire AES-GCM 10 min + validation code 6 chiffres) |
| `GET`/`POST`/`PATCH` | `/api/v1/admin/users`, `/api/v1/admin/users/{userId}` | `ADMIN`/`SUPER_ADMIN` | Liste filtrable (`role`, `active`, `q`), création, certification partenaire, suspension/rôle (anti-escalade RBAC, anti-auto-lockout, révocation sessions) |
| `POST` | `/api/v1/admin/users/{userId}/reset-password` | `ADMIN`/`SUPER_ADMIN` | Réinitialisation mot de passe + révocation sessions (anti-escalade RBAC) |
| `POST` | `/api/v1/admin/users/{userId}/reset-totp` | `SUPER_ADMIN` | Réinitialisation 2FA TOTP + révocation sessions |

### Fil Unifié, Redirection & Rétention (`feed`, `favorites`, `alerts`, `leads`, `r`)
| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `GET` | `/api/v1/feed`, `/api/v1/feed/{refOrSlug}` | Public | Recherche multi-pôles (`pillar`, `city`, `neighborhood`, `maxPrice`, `q`, `includeClosed`, pagination) |
| `POST` | `/api/v1/feed/{refCode}/wa-click` | Public | Incrément atomique des clics WhatsApp sur offres ouvertes |
| `POST` | `/api/v1/feed/{refCode}/report-unavailable` | Public / Authentifié | Crée un signalement `ContactLead` sur offre ouverte |
| `GET` | `/r/{refCode}` | Public | Redirection `302` sécurisée vers `/catalogue/{pillar}/{safeSlug}` |
| `POST`/`GET`/`DELETE` | `/api/v1/favorites`, `/api/v1/favorites/{feedItemId}` | Authentifié | Favoris cloisonnés à l'utilisateur avec calcul dynamique `priceDropped` |
| `POST`/`GET`/`PATCH`/`DELETE` | `/api/v1/alerts`, `/api/v1/alerts/matches`, `/api/v1/alerts/{alertId}/matches`, `/api/v1/alerts/{alertId}` | Authentifié | Alertes ciblées (`toggle` actif/inactif, matching in-app PG16-safe) avec contrôle BOLA strict |
| `POST` | `/api/v1/ai/extract-offer` | `PARTNER`/`ADMIN`/`SUPER_ADMIN` | Extraction structurée WhatsApp → JSON (Gemini Interactions API si `GEMINI_API_KEY` présent, sinon heuristique Cameroun ; rate-limit 30/15 min) |
| `POST`/`GET`/`PATCH` | `/api/v1/leads`, `/api/v1/leads/{leadId}/stage` | Public (`POST`), `PARTNER`/`ADMIN` (`GET`/`PATCH`) | Suivi CRM des prospects cloisonné au partenaire propriétaire |

### Pôles Métiers & Médias
| Pôle | Endpoints principaux | Règles clés |
| --- | --- | --- |
| **IMMO** (`/api/v1/immo`) | `GET`, `GET /{refCode}`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `PATCH /{id}/status` | `PARTNER` créé/édité en `PENDING`, `commissionFcfa` masqué hors propriétaire/admin, transitions strictes (`ACTIVE <-> RESERVED -> SOLD`), expiration `J+15` |
| **AUTO** (`/api/v1/auto`) | `GET`, `GET /{refCode}`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `PATCH /{id}/status` | Idem IMMO + filtres `brand`, `steering` (`LHD_DIRECT` / `CONVERTED`) |
| **EVENTS** (`/api/v1/events`) | `GET`, `GET /{refCode}`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `PATCH /{id}/status`, `POST /{refCode}/registrations`, `GET /{eventId}/registrations`, `POST /registrations/verify-qr`, `PATCH /registrations/{id}/confirm`, `PATCH /registrations/{id}/cancel` | Verrou pessimiste `seatsRemaining`, garde capacité/suppression si inscrits, anti-doublon téléphone + rate-limit IP, transition auto `FULL <-> ACTIVE`, token QR 128-bit & check-in `CHECKED_IN` anti-double-scan |
| **TRAVEL** (`/api/v1/travel`) | `GET`, `GET /{refCode}`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `PATCH /{id}/status`, `POST /{refCode}/files`, `GET /{offerId}/files`, `PATCH /files/{fileId}/stage` | Garde suppression si dossiers (`409`), liste et avancement de dossiers réservés au propriétaire de l'offre ou admin (anti-BOLA PII) |
| **P.S. (DYNZ Services)** (`/api/v1/ps`) | `GET`, `GET /{refCode}`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `PATCH /{id}/status`, `POST /{packageId}/options`, `DELETE /{packageId}/options/{optionId}`, `POST /{refCode}/quote` | Ajout/édition par un partenaire repasse le pack en `PENDING` ; suppression options incluse ; calcul de devis serveur (`basePrice` + obligatoires + choisies) |
| **Médias & Webhooks Workers** (`/api/v1/media`, `/api/v1/webhooks/workers`) | `POST /presign`, `POST /assets/{assetId}/uploaded`, `GET /assets/{domain}/{entityId}`, `GET /assets/{assetId}/download-url`, `PATCH /assets/{assetId}`, `DELETE /assets/{assetId}`, `PATCH /assets/{assetId}/scan`, `POST /api/v1/webhooks/workers/media-scan`, `GET /duplicates`, `POST /duplicates/{flagId}/resolve` | Contrôle d'ownership SPI, URL de lecture pré-signée court TTL (`300s` `PRIVATE_VAULT` bloqué si `PENDING`/`INFECTED`), gestion `isCover`/`sortOrder` et recalcul auto de `coverUrl` à la suppression, whitelist MIME + extension, webhook HMAC + `X-Worker-Nonce`, transition `INFECTED -> CLEAN` interdite (`409`), `PDF`/`DOCX` forcés en `PRIVATE_VAULT`, alerte anti-doublon `pHash` |

---

## 5. Tests & Vérification

### Suite automatisée actuelle (`45` tests sur `16` classes)
- [`SchemaMigrationConsistencyTest`](src/test/java/cm/nzountou/global/SchemaMigrationConsistencyTest.java) (`3` tests) : parité entre `V1..V8` et `../schemas/01..08_*.sql` (lorsque le répertoire parent est présent), vérification de `V9__outbox_events.sql`, des 16 tables métier (+ `outbox_events`), des 26 `ENUM`s Java↔SQL, zéro FK inter-schémas et zéro `JSONB`.
- [`PlatformMetaAndHealthControllerTest`](src/test/java/cm/nzountou/global/PlatformMetaAndHealthControllerTest.java) (`6` tests) : `/api/v1/health`, `/actuator/health` vs `/actuator/info`, 5 pôles sans préfixe `NZOUNTOU`, CORS.
- [`Phase2ProductionReadinessTest`](src/test/java/cm/nzountou/global/Phase2ProductionReadinessTest.java) (`5` tests) : routage Redis Streams `P0`/`P1`/`P2`, reprise `PENDING -> PUBLISHED`, isolation poison-pill `FAILED`, synchronisation `cover_url` (`CLEAN` / `INFECTED`), whitelist MIME & extension, accès propriétaire `listAssets`, validations `LOW-01`, fail-closed `OtpStoreConfig` / `OutboxConfig`, cycle `/uploaded` -> webhook HMAC + `X-Worker-Nonce` (rejet signature invalide/expirée, blocage rejeu nonce `401`, interdiction `INFECTED -> CLEAN` `409`, `ALREADY_SCANNED` `409`, détection doublon `pHash`).
- [`AuthFlowIntegrationTest`](src/test/java/cm/nzountou/global/modules/iam/AuthFlowIntegrationTest.java) (`2` tests) : OTP acheteur, anti-énumération `/otp/request` sur `ADMIN`, login + TOTP + message uniforme, rotation et révocation famille `refresh_token`, logout.
- [`WhatsAppCloudOtpDeliveryGatewayTest`](src/test/java/cm/nzountou/global/modules/iam/WhatsAppCloudOtpDeliveryGatewayTest.java) (`2` tests) : appel Meta Graph API (`MockRestServiceServer`), Bearer token, validation URL HTTPS & credentials.
- [`ProdProfileSecurityTest`](src/test/java/cm/nzountou/global/ProdProfileSecurityTest.java) (`2` tests) : blocage Swagger/OpenAPI et CORS `localhost` sous `prod-ovh`.
- [`OptionAModularMonolithIntegrationTest`](src/test/java/cm/nzountou/global/OptionAModularMonolithIntegrationTest.java) (`2` tests) : cycle complet des 8 modules, masquage `commissionFcfa`, Outbox CQRS vers `feed_db`, expiration `J+15`, blocage réactivation `EXPIRED` par `PARTNER`, places atomiques `events` + annulation `FULL -> ACTIVE` + anti-doublon téléphone, dossiers `travel` anti-BOLA, devis serveur `ps`, `wa-click`, `/r/{refCode}`, favoris, alertes, signalement indisponible, `media/presign` anti-BOLA `403`, quarantaine `PENDING -> CLEAN` et détection doublon `pHash`.
- [`MinioPresignedUrlGatewayTest`](src/test/java/cm/nzountou/global/modules/media/MinioPresignedUrlGatewayTest.java) (`2` tests) : signature AWS SigV4 hors-ligne (`region="us-east-1"`) sur `MINIO_PUBLIC_ENDPOINT` et fallback vers `MINIO_ENDPOINT`.
- [`DevLoginAndSwaggerTest`](src/test/java/cm/nzountou/global/DevLoginAndSwaggerTest.java) (`3` tests) : redirection `GET /` → `/swagger-ui/index.html` sous `dev`, login bootstrap `Smj` sans TOTP sur `BACKOFFICE` & `WEB_PUBLIC`, rejet mot de passe erroné.
- [`LoggingOtpDeliveryGatewayTest`](src/test/java/cm/nzountou/global/modules/iam/LoggingOtpDeliveryGatewayTest.java) (`1` test) : vérifie que le log `[DEV-OTP]` n'est activé que sous le profil `dev`.
- [`PhoneNormalizerTest`](src/test/java/cm/nzountou/global/modules/iam/PhoneNormalizerTest.java) (`2` tests) : normalisation camerounaise (`655190279` → `+237655190279`) dans les DTOs IAM.
- [`LotB1UserAndAuthIntegrationTest`](src/test/java/cm/nzountou/global/modules/iam/LotB1UserAndAuthIntegrationTest.java) (`4` tests) : `register`, `PATCH /me`, `change-password` (révocation sessions), enrôlement 2FA TOTP (`setup`/`confirm`), CRUD `/api/v1/admin/users` (anti-escalade RBAC, anti-auto-lockout, filtres, `reset-password`, `reset-totp`).
- [`LotB2CrudMediaEventsIntegrationTest`](src/test/java/cm/nzountou/global/LotB2CrudMediaEventsIntegrationTest.java) (`3` tests) : `PATCH`/`DELETE` sur les 5 pôles (modération partenaire, BOLA, sync CQRS `OfferDeleted`, gardes d'intégrité `409`), liste inscrits & check-in QR `EVENTS`, `PATCH`/`DELETE` médias avec recalcul `coverUrl`.
- [`LotB3VaultAiAlertsIntegrationTest`](src/test/java/cm/nzountou/global/LotB3VaultAiAlertsIntegrationTest.java) (`3` tests) : URL pré-signée `PRIVATE_VAULT` (Zero-Trust `PENDING`/`INFECTED`/BOLA), `/api/v1/ai/extract-offer`, matching d'alertes in-app & `toggle` BOLA.
- [`AiOfferExtractionServiceTest`](src/test/java/cm/nzountou/global/modules/ai/AiOfferExtractionServiceTest.java) (`2` tests) : appel Gemini Interactions API (`MockRestServiceServer`), rejet des modèles legacy et fallback heuristique.
- [`NzountouGlobalApplicationTests`](src/test/java/cm/nzountou/global/NzountouGlobalApplicationTests.java) (`1` test) : chargement complet du contexte Spring Boot Option A.

### Commandes d'exécution
```bash
mvn -f backend/pom.xml test
# Mode hors-ligne / sandbox :
mvn -llr -o -f backend/pom.xml test
```

> **Périmètre des tests actuels (H2 vs PostgreSQL 16 / Redis 7 / MinIO)** :
> Les tests automatisés utilisent le profil `test` ([`application-test.yml`](src/test/resources/application-test.yml)) sur **H2 en mode PostgreSQL** (`ddl-auto: create-drop`, `flyway.enabled: false`, `prefer_native_enum_types: false`, autoconfiguration Redis exclue avec `InMemoryOtpStore` / `InMemoryLoginSecurityGuard`, et `StubPresignedUrlGateway` pour MinIO). L'exécution de Flyway `V1..V9` + Hibernate `ddl-auto: validate` contre un PostgreSQL 16 réel (avec extensions `pgcrypto`, `pg_trgm`, `unaccent`), des scripts Lua Redis 7 et de MinIO S3 doit être validée en CI/environnement Docker (`../docker-compose.yml` ou Testcontainers).

---

## 6. Liens vers la documentation du projet
- [Journal de progression (`PROGRESSION.md`)](../PROGRESSION.md)
- [Schémas isolés Option A (`schemas/README.md`)](../schemas/README.md)
- [Cahier des charges (`Cahier_des_Charges_NZOUNTOU_GLOBAL.md`)](../Cahier_des_Charges_NZOUNTOU_GLOBAL.md)
- [Architecture interactive (`architecture_NZOUNTOU_GLOBAL.html`)](../architecture_NZOUNTOU_GLOBAL.html) & [Blueprint HD (`architecture_NZOUNTOU_GLOBAL_HD.png`)](../architecture_NZOUNTOU_GLOBAL_HD.png)
- [Infrastructure locale (`docker-compose.yml`)](../docker-compose.yml) & [Variables (`.env.example`)](../.env.example)
