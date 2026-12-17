# Journal de Progression — NZOUNTOU GLOBAL

> **Projet** : Plateforme Omnicanale **NZOUNTOU GLOBAL** (*« Une Vision Sans Limite »*)  
> **Pôles** : `IMMO` • `AUTO` • `EVENTS` • `TRAVEL AGENCY` • `P.S. (DYNZ Services)`  
> **Stack Backend validée** : **Spring Boot 3.3 (Java 21 / Maven)** • PostgreSQL 16 (Flyway) • Redis/Valkey • MinIO S3 (3 buckets Zero-Trust) • Déploiement cible **VPS OVH (Docker Compose)**

---

## 📊 Tableau de Bord des Sprints Backend

| Sprint | Périmètre & Agents | Statut | Vérifications / Preuves |
| :--- | :--- | :---: | :--- |
| **Sprint 0 — Fondations** | Infra Docker (`PG16`, `Redis`, `MinIO`), Squelette `backend/` Spring Boot 3 + OpenAPI + Sécurité fail-closed + `PROGRESSION.md` | ✅ **Terminé** | `12/12` tests initiaux + Revue sécurité |
| **Sprint 1 — Auth & Catalogue** | Auth (`OTP`, `2FA TOTP AES-GCM`, `JWT + Refresh rotatif`) & socle catalogue initial | ✅ **Terminé** | `19/19` tests initiaux + Revue sécurité |
| **Option A — Monolithe Modulaire (8 Schémas)** | Refactoring complet `backend/` sur **8 modules étanches** (`iam`, `media`, `feed`, `immo`, `auto`, `events`, `travel`, `ps`) + `outbox` CQRS + `J+15` + migrations `V1..V9` (`16 tables`, `26 ENUMs`) | ✅ **Terminé** | `16/16` tests (`mvn -llr -o test`) + Audit Sécurité (`CRITICAL-01/02`, `HIGH-01..04` corrigés) |
| **Phase 2 Backend — Production-Ready** | Relai Outbox `AFTER_COMMIT` + Redis Streams `P0`/`P1`/`P2`, sync `cover_url`, passerelle WhatsApp Cloud API (`RestClient`), durcissements `MEDIUM`/`LOW`, `Dockerfile` + `.dockerignore` + CI GitHub Actions | ✅ **Terminé** | `22/22` tests (`mvn -llr -o test`) + Audit Sécurité/DevOps (`0 CRITICAL`, `HIGH-01`, `MEDIUM-01..06`, `LOW-01..05` corrigés) |
| **Phase 3a — Workers Médias & IA (`workers/`)** | Couplage backend HMAC+Nonce (`POST /uploaded`, `POST /webhooks/workers/media-scan`), conteneur Python `workers/` (`Redis Streams P0>P1>P2`, PEL/`XAUTOCLAIM`/DLQ, streaming disque MinIO moindre privilège, `ClamAV` `zINSTREAM`, `WebP`/EXIF strip, `ffprobe`+`ffmpeg` `HLS`, `dHash 256-bit`, validation DOCX/PDF, `GeminiOfferExtractor` `gemini-3.5-flash-lite`) | ✅ **Terminé** | `23/23` tests Maven + `18/18` tests `pytest` + Audit Sécurité (`0 CRITICAL`, `HIGH-01..04`, `MEDIUM-01..07`, `LOW-01..03` corrigés) |
| **Phase 3b — Frontends & Déploiement OVH** | Frontend Web/PWA (`W01–W08`), App Mobile, Console Admin, déploiement VPS OVH & validation PG16/Redis7/MinIO/ClamAV réels | ⏳ À faire | Tests E2E + Docker Compose `--profile workers` |

---

## 📅 Historique Journalier des Avancées

### 🗓️ 2026-12-17 (Suite) — Phase 3a : Conteneur Workers Médias & IA (`workers/`) + Audit & Durcissement
- **Couplage Backend Signé & Anti-Rejeu (`backend/`)** :
  - Ajout des endpoints [`MediaController.notifyUploaded`](backend/src/main/java/cm/nzountou/global/modules/media/MediaController.java) (`POST /api/v1/media/assets/{assetId}/uploaded` → Outbox `nzountou:stream:p2`, rejet `409 ALREADY_SCANNED` hors `PENDING`) et [`WorkerMediaCallbackController`](backend/src/main/java/cm/nzountou/global/modules/media/WorkerMediaCallbackController.java) (`POST /api/v1/webhooks/workers/media-scan` signé HMAC-SHA256 sur `"{ts}.{nonce}.{body}"`).
  - Ajout de [`WorkerNonceStore`](backend/src/main/java/cm/nzountou/global/modules/media/WorkerNonceStore.java) (`SETNX` Redis TTL 310s, fail-closed hors `dev`/`test`), verrou `PESSIMISTIC_WRITE` dans [`MediaAssetRepository`](backend/src/main/java/cm/nzountou/global/modules/media/MediaAssetRepository.java) & [`MediaService`](backend/src/main/java/cm/nzountou/global/modules/media/MediaService.java) (immuabilité `INFECTED`, idempotence `CLEAN`), et désactivation par défaut de Swagger UI (`springdoc.swagger-ui.enabled: false` hors `dev`).
- **Conteneur Python Isolé [`workers/`](workers/) & Docker Compose** :
  - Package [`nzountou_workers/`](workers/nzountou_workers/) : [`config.py`](workers/nzountou_workers/config.py) (`repr=False` sur secrets, `consumer_name` stable, `MINIO_WORKER_USER`), [`storage.py`](workers/nzountou_workers/storage.py) (`stat_size`, `stream_to_file` borné anti-OOM), [`clamav.py`](workers/nzountou_workers/clamav.py) (`scan_file` TCP streaming), [`media_processor.py`](workers/nzountou_workers/media_processor.py) (WebP EXIF-free, garde `MAX_IMAGE_PIXELS=12.5M`/multi-frames, `ffprobe` + `ffmpeg` HLS durci, validation ZIP DOCX en streaming/XXE/TargetMode/macros, rejet PDF actif), [`phash.py`](workers/nzountou_workers/phash.py) (`dHash` 64-hex), [`backend_client.py`](workers/nzountou_workers/backend_client.py) (`X-Worker-Nonce`), [`gemini_extractor.py`](workers/nzountou_workers/gemini_extractor.py) (`google-genai` `gemini-3.5-flash-lite`, allowlist modèles, délimiteur `<raw_listing>`, bornes `BIGINT`), [`stream_consumer.py`](workers/nzountou_workers/stream_consumer.py) (`P0 > P1 > P2`, reprise PEL `'0'` + `XAUTOCLAIM`, retries Redis `INCR`/`EXPIRE`, DLQ).
  - [`docker-compose.yml`](docker-compose.yml) & [`workers/Dockerfile`](workers/Dockerfile) : service `minio-init` créant `MINIO_WORKER_USER` moindre privilège, service `clamav` configuré `100 MiB`, conteneur `workers` durci (`read_only`, `cap_drop: ALL`, `no-new-privileges`, `tmpfs /tmp`, `HEALTHCHECK`), séparation [`requirements-dev.txt`](workers/requirements-dev.txt).
- **Vérification & Audit Indépendant** :
  - Audit `Workers Security & Pipeline Reviewer` : **0 `CRITICAL`**, **4 `HIGH`**, **7 `MEDIUM`**, **4 `LOW`** — tous corrigés et re-testés (`workers/README.md`, `backend/README.md` mis à jour).
  - Suites exécutées après dernière modification : `mvn -llr -o -f backend/pom.xml test` (**`23/23` passés**, H2/stubs) et `PYTHONPATH=workers python3 -m pytest -v workers/tests` (**`18/18` passés**, doubles InMemory/Socket + `ffmpeg`/`ffprobe` locaux).

### 🗓️ 2026-12-17 — Phase 2 Backend (« Production-Ready » : Outbox Redis Streams, WhatsApp Cloud API, Durcissements & CI/Docker)
- **Hygiène Git & Configuration (`backend/`)** :
  - Création de [`backend/.gitignore`](./backend/.gitignore) et désindexage local de `backend/target/` dans le dépôt Git `backend/` (`git -C backend rm -r --cached target`, prêt à être commité).
  - Enrichissement de [`NzountouProperties`](./backend/src/main/java/cm/nzountou/global/config/NzountouProperties.java), [`application.yml`](./backend/src/main/resources/application.yml), [`application-test.yml`](./backend/src/test/resources/application-test.yml) et [`.env.example`](./.env.example) : clé AES distincte `TOTP_ENCRYPTION_SECRET`, bloc `nzountou.whatsapp.*`, bloc `nzountou.outbox.*`.
- **Relai Outbox Asynchrone Redis Streams (`P0`/`P1`/`P2`) & Sync `cover_url`** :
  - [`OutboxPublisher`](./backend/src/main/java/cm/nzountou/global/modules/outbox/OutboxPublisher.java) persiste uniquement en `PENDING` puis émet `OutboxPersistedEvent` déclenché en `AFTER_COMMIT` par [`OutboxRelayService`](./backend/src/main/java/cm/nzountou/global/modules/outbox/OutboxRelayService.java) (complété par `@Scheduled` toutes les 5 s).
  - [`OutboxSingleDispatcher`](./backend/src/main/java/cm/nzountou/global/modules/outbox/OutboxSingleDispatcher.java) exécute chaque événement en `REQUIRES_NEW` sous verrou `PESSIMISTIC_WRITE`, préserve l'ordre strict par `aggregate_id`, ignore la projection locale si un événement plus récent est déjà `PUBLISHED`, et isole les poison-pills en `OutboxStatus.FAILED`.
  - [`RedisOutboxStreamPublisher`](./backend/src/main/java/cm/nzountou/global/modules/outbox/RedisOutboxStreamPublisher.java) publie vers `nzountou:stream:p0` (`EVENTS`), `p1` (`IMMO`/`AUTO`/`TRAVEL`/`PS`), `p2` (`MEDIA`) avec bornage approximatif `trim(streamKey, 10_000, true)`, et [`InMemoryOutboxStreamPublisher`](./backend/src/main/java/cm/nzountou/global/modules/outbox/InMemoryOutboxStreamPublisher.java) sert de repli en `dev`/`test`.
  - [`MediaService`](./backend/src/main/java/cm/nzountou/global/modules/media/MediaService.java) propage `MediaCoverUpdatedEvent` vers [`FeedProjectionService`](./backend/src/main/java/cm/nzountou/global/modules/feed/FeedProjectionService.java) lors du passage `CLEAN` (et efface `cover_url` si `INFECTED`).
- **Passerelle WhatsApp Cloud API & Durcissements Sécurité (`MEDIUM`/`LOW`)** :
  - Création de [`WhatsAppCloudOtpDeliveryGateway`](./backend/src/main/java/cm/nzountou/global/modules/iam/WhatsAppCloudOtpDeliveryGateway.java) (`RestClient` avec validation URL HTTPS publique & ID numérique, timeouts HTTP `3s`/`5s` via [`HttpClientConfig`](./backend/src/main/java/cm/nzountou/global/config/HttpClientConfig.java)) et repli conditionnel [`LoggingOtpDeliveryGateway`](./backend/src/main/java/cm/nzountou/global/modules/iam/LoggingOtpDeliveryGateway.java).
  - Clé dédiée `totpEncryptionSecret` (`TotpService`), `issuer`/`audience` vérifiés (`JwtService`), révocation famille complète au `logout` (`AuthService`), fail-closed `OtpStoreConfig` / `OutboxConfig` hors `dev`/`test`, `server.forward-headers-strategy: native`, troncature `FeedProjectionService` (`neighborhood` ≤ 80 chars), whitelist MIME + extension et garde `BUYER` sur `MediaService`, rate-limit IP sur `wa-click`/`report-unavailable`, bornes DTO + `page <= 1000` sur les 5 pôles et handlers `ArithmeticException`/`DataIntegrityViolationException` (`GlobalExceptionHandler`).
- **Conteneurisation & CI/CD** :
  - Création de [`backend/Dockerfile`](./backend/Dockerfile) (multi-stage JRE 21 Alpine non-root + `HEALTHCHECK`), [`backend/.dockerignore`](./backend/.dockerignore) et [`backend/.github/workflows/ci.yml`](./backend/.github/workflows/ci.yml) (`permissions: contents: read`, `mvn -B package`).
- **Vérification & Audit Indépendant** :
  - Audit `Phase 2 Backend Security & DevOps Reviewer` : **0 `CRITICAL`**, **1 `HIGH`** (`HIGH-01` Outbox), **6 `MEDIUM`**, **5 `LOW`** — tous corrigés avant la validation finale.
  - Exécution finale `mvn -llr -o -f backend/pom.xml test` : **`22/22` tests passés** (`0` échec, `0` erreur, `0` ignoré) sur H2 mode PostgreSQL + stubs in-memory + `MockRestServiceServer` (`SchemaMigrationConsistencyTest` `3`, `PlatformMetaAndHealthControllerTest` `6`, `Phase2ProductionReadinessTest` `4`, `AuthFlowIntegrationTest` `2`, `WhatsAppCloudOtpDeliveryGatewayTest` `2`, `ProdProfileSecurityTest` `2`, `OptionAModularMonolithIntegrationTest` `2`, `NzountouGlobalApplicationTests` `1`).
  - Mise à jour de [`backend/README.md`](./backend/README.md).

### 🗓️ 2026-12-16 — Pivot Produit & Architecture Option A (Monolithe Modulaire 8 Schémas + Workers Séparés)
- **Recentrage Produit (Remplacement du groupe WhatsApp NZOUNTOU GLOBAL)** :
  - Positionnement clarifié autour de la **mise en relation directe** sur les 5 pôles (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL AGENCY`, `P.S. (DYNZ Services)`) ; **les paiements en ligne OM/MoMo (`payment`) sont différés en Phase 2/3**.
  - Renforcement de la **fiabilité des statuts terrain** : bascule 1-clic, relance/auto-expiration automatique à **J+15** (`expires_at`) et signalement d'annonces déjà vendues (`reported_unavailable`).
- **Arbitrage Architecture Validé — Option A (Monolithe Modulaire 8 Schémas + Workers Séparés)** :
  - Éviction des « nano-services » (inutile de déployer 9 JVM séparées pour des pôles de 1–2 tables) : **1 seul Backend Spring Boot 3 (~512 Mo RAM)** regroupant **8 modules internes étanches** (`iam`, `media`, `feed`, `immo`, `auto`, `events`, `travel`, `ps`), chacun cloisonné sur son propre schéma PostgreSQL 16 (extractible en microservice si nécessaire).
  - **1 conteneur Workers Médias & IA séparé** (`ClamAV`, `WebP/HLS`, `pHash`, `Gemini Flash`) + **Cloudflare Free & Traefik/Caddy** (sans `api-gateway` JVM séparé) : empreinte totale adaptée à un **VPS OVH 4–8 Go RAM**.
- **Modèles de Données Concis (`schemas/`) & Plans HD DrawSQL** :
  - Rédaction de **8 schémas PostgreSQL 16 strictement isolés** (**16 tables**, **25 ENUMs**, zéro `FOREIGN KEY` inter-schémas, zéro `JSONB` fourre-tout) + synthèse [`schemas/README.md`](./schemas/README.md).
  - Génération des modèles de données HD en **style DrawSQL (`drawsql.app`)** : vue globale [`modele_donnees_NZOUNTOU_GLOBAL_HD.png`](./modele_donnees_NZOUNTOU_GLOBAL_HD.png) (`3360 × 2190 px`) et **8 planches individuelles par schéma** à la racine du projet : [`modele_donnees_iam_db_HD.png`](./modele_donnees_iam_db_HD.png), [`modele_donnees_media_db_HD.png`](./modele_donnees_media_db_HD.png), [`modele_donnees_feed_db_HD.png`](./modele_donnees_feed_db_HD.png), [`modele_donnees_immo_db_HD.png`](./modele_donnees_immo_db_HD.png), [`modele_donnees_auto_db_HD.png`](./modele_donnees_auto_db_HD.png), [`modele_donnees_events_db_HD.png`](./modele_donnees_events_db_HD.png), [`modele_donnees_travel_db_HD.png`](./modele_donnees_travel_db_HD.png), [`modele_donnees_ps_db_HD.png`](./modele_donnees_ps_db_HD.png).
- **Architecture Interactive & HD Option A** :
  - Mise à jour de [`architecture_NZOUNTOU_GLOBAL.html`](./architecture_NZOUNTOU_GLOBAL.html) et de [`architecture_NZOUNTOU_GLOBAL_HD.png`](./architecture_NZOUNTOU_GLOBAL_HD.png) (`2490 × 1485 px`) autour du conteneur unique `Backend Modulaire` à 8 modules, `Cloudflare + Traefik`, `Outbox → Redis Streams`, `Cron Fraîcheur J+15` et `Workers` isolés.
- **Implémentation complète du Backend Option A (`backend/`)** :
  - **Migrations Flyway `V1`–`V9`** ([`db/migration/`](./backend/src/main/resources/db/migration/)) : alignement exact de `V1__iam_db.sql` .. `V8__ps_db.sql` sur [`schemas/01..08_*.sql`](./schemas/) (`16 tables`, `25 ENUMs`, zéro FK inter-schémas, zéro `JSONB`) + `V9__outbox_events.sql` (`outbox_db.outbox_events`, `outbox_status`).
  - **8 modules isolés + `outbox`** (`cm.nzountou.global.modules.*`) :
    - `iam` (12 colonnes `users`, `user_sessions`, OTP, mot de passe BCrypt(12) + TOTP RFC 6238, JWT HS256, rotation sessions).
    - `outbox` (`OutboxPublisher` + projection CQRS vers `feed_db` + `FreshnessExpirationService` `@Scheduled` `J+15` découplé via SPI `ExpirableOfferService`).
    - `feed` (fil unifié, clics WhatsApp, `/r/{refCode}`, signalement `report-unavailable`, favoris avec `priceDropped`, alertes, suivi `contact_leads`).
    - `media` (URL pré-signées MinIO `StubPresignedUrlGateway` en test / `MinioPresignedUrlGateway` hors test, quarantaine `PENDING -> CLEAN`, coffre `PRIVATE_VAULT` pour PDF/DOCX, détection de doublons `pHash`).
    - `immo`, `auto`, `events` (décrémentation atomique `seats_remaining`, annulation avec restauration `FULL -> ACTIVE`, QR token), `travel` (dossiers candidats protégés BOLA), `ps` (packs & devis instantané côté serveur).
  - **Revue indépendante Sécurité & Architecture (`Option A Security & Architecture Reviewer`) et correctifs appliqués** :
    - `CRITICAL-01` : ajout du SPI `OfferOwnershipProvider` pour vérifier l'existence et l'ownership de l'offre cible avant tout `POST /api/v1/media/presign` (et retrait automatique de `isCover` si scan `INFECTED`).
    - `CRITICAL-02` : ajout de `hibernate.type.prefer_native_enum_types: true` dans `application.yml` (`false` sous profil H2 `test`) et `columnDefinition = "CHAR(64)"` / `"TEXT"` pour compatibilité PostgreSQL `ddl-auto: validate`.
    - `HIGH-01` : anti-doublon téléphone, rate-limit IP sur `POST /api/v1/events/{refCode}/registrations` et ajout de `PATCH /api/v1/events/registrations/{id}/cancel` restituant atomiquement les places.
    - `HIGH-02` & `HIGH-03` : suppression de l'oracle d'énumération sur `/auth/otp/request` (`202` uniforme sans émission d'OTP), BCrypt temps constant + message uniforme sur `/login`, double verrouillage `compte` + `IP`, rate-limit IP sur OTP/refresh et restriction `server.tomcat.remoteip.internal-proxies`.
    - `HIGH-04` : machines à états strictes interdisant aux `PARTNER` de réactiver des offres `EXPIRED`/`SOLD`/`REJECTED`/`ARCHIVED`/`FULL` (si `seatsRemaining == 0`), et passage en `PENDING` si un partenaire ajoute une option tarifaire sur un pack `P.S.` actif.
  - **Vérification & Documentation** :
    - Exécution finale `mvn -llr -o -f backend/pom.xml test` : **`16/16` tests passés** (`0` échec, `0` erreur, `0` ignoré) sur H2 mode PostgreSQL + stubs in-memory (`SchemaMigrationConsistencyTest` `3`, `PlatformMetaAndHealthControllerTest` `6`, `AuthFlowIntegrationTest` `2`, `ProdProfileSecurityTest` `2`, `OptionAModularMonolithIntegrationTest` `2`, `NzountouGlobalApplicationTests` `1`).
    - Mise à jour de [`backend/README.md`](./backend/README.md).

### 🗓️ 2026-12-15 — Architecture Système Pro (VPS OVH) & Lancement Sprint 0 Backend
- **Architecture Système Pro (`standards 2026`)** :
  - Création du studio d'architecture interactif autonome [architecture_NZOUNTOU_GLOBAL.html](./architecture_NZOUNTOU_GLOBAL.html) avec **18 composants vectoriels**, **21 flux colorés animés en continu sur la Vue Globale**, filtres par catégorie de flux, **5 scénarios pas-à-pas** et inspecteur technique.
  - Génération du blueprint statique HD [architecture_NZOUNTOU_GLOBAL_HD.png](./architecture_NZOUNTOU_GLOBAL_HD.png) (`2340 × 1440 px`).
- **Décisions d'architecture validées pour VPS OVH (16 Go RAM)** :
  - **Stockage S3** : **MinIO** auto-hébergé en 3 buckets Zero-Trust (`quarantine`, `public-media` derrière cache Cloudflare Free, `private-vault` répliqué hors-VPS).
  - **IAM / Sécurité** : **Auth Native Spring Security** au Jour 1 *(OTP WhatsApp hashé HMAC-SHA256 Redis + 2FA TOTP Admins, sans la surcharge RAM/SPI de Keycloak)*.
  - **Asynchrone** : **PostgreSQL Transactional Outbox (`outbox_events`) + Redis Queues (`P0`/`P1`/`P2`)** *(au lieu de Kafka, trop lourd sur un VPS unique)*.
  - **Backend** : **Spring Boot 3.3 (Java 21 / Maven)** dans [`backend/`](./backend/).
- **Avancées Sprint 0 (Terminé ✅)** :
  - Mise en place du journal [`PROGRESSION.md`](./PROGRESSION.md) et du fichier [`.gitignore`](./.gitignore) protégeant `.env` et `backend/target/`.
  - Initialisation [`docker-compose.yml`](./docker-compose.yml) (PostgreSQL 16, Redis 7 AOF, MinIO tags épinglés + init 3 buckets Zero-Trust avec `set -eu` et versioning sur le coffre privé) et [`.env.example`](./.env.example).
  - Évolution SQL **v2.0** dans [`V1__init_schema.sql`](./backend/src/main/resources/db/migration/V1__init_schema.sql) et [`schema.sql`](./schema.sql) : `10 tables`, `16 ENUMs`, contrainte `UNIQUE` sur `storage_key`/`bucket_key`, unicité email insensible à la casse, vérification `idempotency_key` sur paiements `OM`/`MOMO`, bornes de stock `EVENTS`, rotation de famille de sessions et trigger **append-only immuable sur `audit_logs`**.
  - Initialisation [`backend/`](./backend/) (Spring Boot `3.3.0` / Java `21` / Maven) avec architecture modulaire (`auth`, `catalog`, `storage`, `commerce`, `outbox`, `audit`), validation stricte `@Validated` de `NzountouProperties`, sécurité stateless fail-closed (`SecurityConfig` avec CSRF cookies `Lax/Secure`, désactivation Swagger & `localhost` CORS sous `prod-ovh`, en-têtes `Referrer-Policy` / `X-Frame-Options: DENY`), et gestion d'erreurs `GlobalExceptionHandler` étendant `ResponseEntityExceptionHandler`.
  - **Vérification & Revue indépendante** : cycle TDD strict (`RED` → `GREEN` → `Security & Spring Boot Code Reviewer` → corrections appliquées sur les 7 points critiques) → **`mvn -llr -o test` : 12/12 tests passés (`0` échec, `0` ignoré)** (`SchemaMigrationConsistencyTest`, `PlatformMetaAndHealthControllerTest`, `ProdProfileSecurityTest`, `NzountouGlobalApplicationTests`).
- **Avancées Sprint 1 (Terminé ✅)** :
  - **Module Auth & IAM** ([`modules/auth/`](./backend/src/main/java/cm/nzountou/global/modules/auth/)) :
    - Endpoints [`AuthController`](./backend/src/main/java/cm/nzountou/global/modules/auth/AuthController.java) : `POST /api/v1/auth/otp/request`, `/otp/verify`, `/login`, `/refresh`, `/logout`, `GET /api/v1/auth/me`.
    - Sécurité durcie : **OTP hashé HMAC-SHA256** stocké par scripts **Lua atomiques Redis** (`RedisOtpStore`, anti-TOCTOU, max 5 essais, rate-limit `3 / 15 min`), sélection déterministe `OtpStoreConfig` (fail-closed sans Redis en `prod-ovh`), **Anti-SIM Swap** (OTP interdit pour `PARTNER`/`ADMIN`/`SUPER_ADMIN`), **2FA TOTP (RFC 6238)** chiffré **AES-256-GCM** au repos avec blocage anti-replay de step et verrouillage anti-bruteforce login (`LoginSecurityGuard`), **JWT HS256 (15 min)** + **Refresh Token rotatif verrouillé (`PESSIMISTIC_WRITE`)** avec détection de réutilisation révoquant toute la famille (`user_sessions`).
  - **Module Catalogue 5 Pôles, Favoris & Alertes** ([`modules/catalog/`](./backend/src/main/java/cm/nzountou/global/modules/catalog/)) :
    - Endpoints [`ListingController`](./backend/src/main/java/cm/nzountou/global/modules/catalog/ListingController.java), [`FavoriteController`](./backend/src/main/java/cm/nzountou/global/modules/catalog/FavoriteController.java), [`AlertController`](./backend/src/main/java/cm/nzountou/global/modules/catalog/AlertController.java) : `GET`/`POST /api/v1/listings`, `GET /api/v1/listings/{refOrSlug}`, `PATCH /api/v1/listings/{id}/status`, `GET /api/v1/listings/{refCode}/share`, `POST /api/v1/listings/{refCode}/wa-click`, `GET /r/{refCode}`, `POST`/`GET`/`DELETE /api/v1/favorites` (détection automatique baisse de prix), `POST`/`GET`/`DELETE /api/v1/alerts`.
    - Protection métier & BOLA : `PARTNER` forcé en `PENDING` à la création et bloqué sur toute sortie de `PENDING`/`REJECTED`, `commission_fcfa` jamais exposée dans le DTO public ni au rôle `BUYER`, échappement wildcards `LIKE`, anti-probing sur favoris & `wa-click` (404 sur annonces non publiques).
  - **Vérification & Revue indépendante** : cycle TDD (`RED` → `GREEN` → `Sprint 1 Security & Code Reviewer` → 7 points CRITICAL/HIGH + durcissements appliqués) → **`mvn -llr -o test` : 19/19 tests passés (`0` échec, `0` ignoré)** sur H2 mode PostgreSQL.
  - **Documentation Backend** : rédaction de [`backend/README.md`](backend/README.md) (stack Java 21 / Spring Boot 3.3.0, modules Sprints 0–1 & placeholders Sprint 2, démarrage Docker Compose + profil `dev`, tableau complet des endpoints, garanties de sécurité, commandes & périmètre des tests H2 vs PostgreSQL/Redis, checklist `prod-ovh`).
  - **Prochaine étape (Sprint 2)** : Agents *Storage/Outbox/IA* (`MinIO Pre-Signed`, `Outbox SKIP LOCKED → Redis P0/P1/P2`, workers `ClamAV/HLS/OCR/DOCX`, `Gemini Flash`) & *Commerce/CRM* (`OM/MoMo idempotent`, `QR Ed25519`, `CRM Kanban`, `Anti-doublon`).

### 🗓️ 2026-12-14 — Modèle de Données Minimaliste, Option A & Diagramme HD
- Validation du schéma minimaliste Lean (`users`, `listings`, `media`, `favorites`, `alerts`, `transactions`), puis application de l'**Option A** (remplacement de `transactions.user_id` ambigu par `buyer_id` et `broker_id` explicites → `51 colonnes`, `7 ENUMs`).
- Mise à jour de [modele_donnees_NZOUNTOU_GLOBAL_HD.png](./modele_donnees_NZOUNTOU_GLOBAL_HD.png) (`2490 × 1590 px`) avec les 7 ENUMs complets et 8 connexions colorées distinctes, et synchronisation de [Cahier_des_Charges_NZOUNTOU_GLOBAL.pdf](./Cahier_des_Charges_NZOUNTOU_GLOBAL.pdf) (`v1.3`).

### 🗓️ 2026-12-13 — Spécifications Officielles des 5 Pôles & Écosystème Social (`v1.2`)
- Intégration des 5 pôles finaux (`IMMO` incl. *immatriculation & lotissement*, `AUTO`, `EVENTS`, `TRAVEL AGENCY` *Études • Travail • Formations • Voyages*, `P.S. DYNZ Services`) et des pages Facebook officielles dans le Cahier des Charges (`v1.2`) et le Cahier des Vues (`v1.2`).

### 🗓️ 2026-12-03 & 2026-12-04 — Maquettes Visuelles Mobile & Desktop Web (`32 Écrans`)
- Réalisation des **12 planches Mobile (`V01–V24`)** et **8 planches Desktop Web (`W01–W08`)** dans [`maquettes_NZONTOU_App/`](./maquettes_NZONTOU_App/) et génération des 3 dossiers complets (`.md` + `.pdf`).
