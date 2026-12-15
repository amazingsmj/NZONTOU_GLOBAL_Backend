# NZOUNTOU GLOBAL — Backend API (Spring Boot 3 / Java 21)

Backend modulaire **NZOUNTOU GLOBAL** couvrant les 5 pôles de l'écosystème (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL AGENCY`, `P.S. (DYNZ Services)`), conçu pour un déploiement initial sur **VPS OVH** avec **PostgreSQL 16**, **Redis 7**, **MinIO (S3 Zero-Trust)** et **Transactional Outbox**.

---

## 1. Stack technique

| Composant | Version / Détail | Rôle |
| --- | --- | --- |
| **Langage & Runtime** | Java `21` | Exécution backend |
| **Framework** | Spring Boot `3.3.0` (Web, Security, Validation, Data JPA, Data Redis, Actuator) | API REST modulaire, sécurité et persistance |
| **Base de données** | PostgreSQL `16` (`postgres:16-alpine`), Flyway (`flyway-core`, `flyway-database-postgresql`) | Stockage relationnel ACID & migrations SQL versionnées |
| **Cache, OTP & Anti-bruteforce** | Redis `7` (`redis:7-alpine`) | OTP atomiques via scripts Lua, verrouillage login, anti-replay TOTP |
| **Stockage objet S3** | MinIO (`minio/minio:RELEASE.2025-02-18T16-25-55Z`, SDK `io.minio:minio:8.5.7`) | Buckets `nzountou-quarantine`, `nzountou-public-media`, `nzountou-private-vault` |
| **Authentification & Crypto** | JJWT `0.12.6` (HS256), BCrypt(12), TOTP RFC 6238, AES-256-GCM, HMAC-SHA256 | JWT access (15 min), rotation refresh token, 2FA TOTP partenaires/admins |
| **Documentation API** | `springdoc-openapi-starter-webmvc-ui:2.6.0` | Swagger UI & OpenAPI (actif hors `prod-ovh`) |
| **Utilitaires & Tests** | Guava `33.2.1-jre`, H2 `2.3.232` (test), `spring-security-test:6.2.2` | Tests d'intégration et contrôle de parité schéma |

---

## 2. Architecture & État des modules (`cm.nzountou.global`)

### Socle & Modules livrés (Sprints 0 & 1)

- `config` :
  - `NzountouProperties` : binding typé des propriétés applicatives.
  - `SecurityConfig` : politique stateless JWT, `CookieCsrfTokenRepository` (`SameSite=Lax; Secure`) pour les requêtes par cookie (exempté si en-tête `Authorization: Bearer ` ou POST publics stateless), règles RBAC et headers sécurisés.
  - `OpenApiConfig` (`@Profile("!prod-ovh")`) : exposition Swagger/OpenAPI désactivée en production.
- `common` :
  - `ApiError`, `DomainException`, `GlobalExceptionHandler` : normalisation des erreurs API.
  - `CryptoUtils` : SHA-256, HMAC-SHA256, comparaison à temps constant, chiffrement AES-256-GCM.
  - `PlatformController` : santé plateforme et métadonnées des 5 pôles.
- `domain.enums` : 16 énumérations Java alignées 1-pour-1 avec les types `ENUM` PostgreSQL de [`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql).
- `modules.auth` :
  - Entités & repositories : `UserEntity`, `UserSessionEntity`, `UserRepository`, `UserSessionRepository` (`@Lock(PESSIMISTIC_WRITE)` sur rotation de session).
  - Services & sécurité : `AuthService`, `JwtService` (HS256, TTL 15 min), `JwtAuthenticationFilter`, `AuthenticatedUser`, `TotpService` (RFC 6238 + secret chiffré AES-256-GCM).
  - Protection OTP & bruteforce : `OtpStore` (`RedisOtpStore` avec scripts Lua atomiques / `InMemoryOtpStore` hors prod), `LoginSecurityGuard` (`RedisLoginSecurityGuard` avec scripts Lua / `InMemoryLoginSecurityGuard`), `OtpStoreConfig` (fail-closed en `prod-ovh` si Redis est absent), `OtpDeliveryGateway` (`LoggingOtpDeliveryGateway`).
- `modules.catalog` :
  - Entités & repositories : `ListingEntity`, `FavoriteId`, `FavoriteEntity`, `AlertEntity`, `ListingRepository`, `FavoriteRepository`, `AlertRepository`.
  - Services & contrôleurs : `ListingService`, `ListingController`, `FavoriteService`, `FavoriteController`, `AlertService`, `AlertController`.

### Modules préparés pour le Sprint 2 (placeholders `package-info.java`)

- `modules.storage` : uploads directs MinIO Pre-Signed (`PUT` vers quarantaine), pipeline de décontamination (ClamAV, HLS, OCR, DOCX) et promotion vers `nzountou-public-media` / `nzountou-private-vault`.
- `modules.commerce` : paiements Orange Money / MTN MoMo (Campay) idempotents, génération et vérification de e-billets QR Ed25519, suivi CRM Kanban.
- `modules.outbox` : relais Transactional Outbox (`SKIP LOCKED`) vers les files Redis prioritaires `P0` / `P1` / `P2`.
- `modules.audit` : journalisation métier vers la table append-only `audit_logs` et intégration IA (Gemini Flash / anti-doublon).

---

## 3. Démarrage local (Docker Compose + Profil `dev`)

### Prérequis

- **Java 21** et **Maven 3.9+**
- **Docker** et **Docker Compose**

### Étapes de lancement

1. **Configurer les variables d'environnement** à la racine du dépôt :

```bash
cp .env.example .env
```

2. **Démarrer l'infrastructure locale** (PostgreSQL 16, Redis 7, MinIO + initialisation des 3 buckets sur `127.0.0.1`) depuis la racine du projet :

```bash
docker compose up -d
```

3. **Lancer le backend avec le profil `dev`** :

```bash
SPRING_PROFILES_ACTIVE=dev mvn -f backend/pom.xml spring-boot:run
```

> **Note importante sur les profils (`src/main/resources/application.yml`)** :
> Aucun `spring.profiles.default` n'est défini afin d'éviter un démarrage involontaire en mode développement sur un serveur de production.
> - En `dev` : des valeurs de repli locales sont actives, CORS autorise `http://localhost:3000` et `http://localhost:5173`, et Swagger UI est disponible sur `/swagger-ui.html` (`/v3/api-docs`).
> - Sans profil actif : les variables `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, `MINIO_ROOT_USER`, `MINIO_ROOT_PASSWORD`, `JWT_SECRET` (>= 32 caractères) et `OTP_HMAC_SECRET` (>= 32 caractères) sont obligatoires.

### Variables d'environnement (`.env.example`)

Les variables recensées dans [`../.env.example`](../.env.example) sont :
- **Application & Profil** : `SPRING_PROFILES_ACTIVE`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS` *(note : dans [`application.yml`](src/main/resources/application.yml), `allowed-origins` est actuellement configuré sous forme de liste YAML par profil : `dev` vs `prod-ovh`)*.
- **PostgreSQL** : `POSTGRES_HOST`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT`.
- **Redis** : `REDIS_HOST`, `REDIS_PASSWORD`, `REDIS_PORT`.
- **MinIO** : `MINIO_ENDPOINT`, `MINIO_ROOT_USER`, `MINIO_ROOT_PASSWORD`, `MINIO_API_PORT`, `MINIO_CONSOLE_PORT`, `MINIO_BUCKET_QUARANTINE`, `MINIO_BUCKET_PUBLIC`, `MINIO_BUCKET_VAULT`.
- **Sécurité** : `JWT_SECRET`, `OTP_HMAC_SECRET`.
- **Intégrations Sprint 2** : `WHATSAPP_API_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_APP_SECRET`, `GEMINI_API_KEY`, `CAMPAY_APP_USERNAME`, `CAMPAY_APP_PASSWORD`, `CAMPAY_WEBHOOK_SECRET`.

---

## 4. Endpoints API disponibles (Sprints 0 & 1)

### Plateforme & Métadonnées

| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `GET` | `/api/v1/health` | Public | Retourne `{ status, service, timestamp }` |
| `GET` | `/api/v1/meta/pillars` | Public | Retourne les 5 pôles officiels (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL`, `PS`) sans préfixe `NZOUNTOU` |
| `GET` | `/actuator/health` | Public (`details` : `ADMIN`, `SUPER_ADMIN`) | État de santé Actuator |
| `GET` | `/actuator/info` | Authentifié | Informations applicatives Actuator |

### Authentification & Sessions (`/api/v1/auth`)

| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/otp/request` | Public | Retourne `202` ; `BUYER` uniquement (Anti-SIM Swap bloque `PARTNER`/`ADMIN`/`SUPER_ADMIN` en `403`) ; max `3` req / `15 min` (`429`) |
| `POST` | `/api/v1/auth/otp/verify` | Public | Surfaces `MOBILE` ou `WEB_PUBLIC` uniquement (`BACKOFFICE` bloqué `403`) ; TTL `5 min`, max `5` tentatives (`401`) |
| `POST` | `/api/v1/auth/login` | Public | Mot de passe BCrypt(12) ; `PARTNER`/`ADMIN`/`SUPER_ADMIN` requièrent 2FA TOTP RFC 6238 ; `BUYER` bloqué sur `BACKOFFICE` (`403`) ; 5 échecs -> `429` |
| `POST` | `/api/v1/auth/refresh` | Public | Verrou `PESSIMISTIC_WRITE` sur la session ; rotation du token + révocation de la famille en cas de réutilisation (`401`) |
| `POST` | `/api/v1/auth/logout` | Public | Révoque la session refresh et retourne `204` |
| `GET` | `/api/v1/auth/me` | Authentifié | Retourne le profil courant sans jamais exposer `passwordHash` ni `totpSecretEnc` |

### Catalogue, Partage & Rétention (`/api/v1/listings`, `/api/v1/favorites`, `/api/v1/alerts`, `/r`)

| Méthode | Endpoint | Accès | Comportement clé |
| --- | --- | --- | --- |
| `GET` | `/api/v1/listings` | Public | Filtres `pillar`, `city`, `neighborhood`, `minPrice`, `maxPrice`, `q`, `page`, `size` ; statuts `ACTIVE`/`RESERVED`/`SOLD` uniquement ; `commissionFcfa` absent |
| `GET` | `/api/v1/listings/{refOrSlug}` | Public | `404` si `PENDING`/`REJECTED` ; `commissionFcfa` absent |
| `POST` | `/api/v1/listings` | `PARTNER`, `ADMIN`, `SUPER_ADMIN` | `PARTNER` -> forcé à `PENDING` ; `ADMIN`/`SUPER_ADMIN` -> `ACTIVE` ; `BUYER` -> `403` |
| `PATCH` | `/api/v1/listings/{id}/status` | `PARTNER` (propriétaire), `ADMIN`, `SUPER_ADMIN` | `PARTNER` limité à ses annonces actives/réservées (ne peut ni quitter `PENDING`/`REJECTED` ni les définir) ; `ADMIN`/`SUPER_ADMIN` toutes transitions |
| `GET` | `/api/v1/listings/{refCode}/share?hideCommission=true` | Public | Masque toujours la commission pour `anonymous` et `BUYER` même si `hideCommission=false` |
| `POST` | `/api/v1/listings/{refCode}/wa-click` | Public | Incrément atomique sur annonces publiques uniquement (`404` sur `PENDING`/`REJECTED`) |
| `GET` | `/r/{refCode}` | Public | Redirection `302` vers `/catalogue/{pillar}/{slug}` |
| `POST` | `/api/v1/favorites` | Authentifié | Retourne `201` (`404` si annonce non publique) |
| `GET` | `/api/v1/favorites` | Authentifié | Liste des favoris avec calcul dynamique `priceDropped` et `priceDeltaFcfa` |
| `DELETE` | `/api/v1/favorites/{listingId}` | Authentifié | Suppression du favori (`204`) |
| `POST` | `/api/v1/alerts` | Authentifié | Création d'alerte ciblée (`201`) |
| `GET` | `/api/v1/alerts` | Authentifié | Liste des alertes de l'utilisateur |
| `DELETE` | `/api/v1/alerts/{id}` | Authentifié (propriétaire) | Suppression (`204`) avec contrôle BOLA (`403` si non-propriétaire) |

---

## 5. Garanties de sécurité implémentées

- **Anti-SIM Swap (OTP)** : la demande OTP SMS est strictement limitée au rôle `BUYER` ; les comptes `PARTNER`, `ADMIN` et `SUPER_ADMIN` reçoivent `403` et doivent s'authentifier par mot de passe + TOTP RFC 6238 (secret chiffré en AES-256-GCM).
- **Séparation des surfaces** : `BUYER` ne peut pas se connecter sur `BACKOFFICE` (`403`), et l'OTP est interdit sur `BACKOFFICE` (`403`).
- **Atomicité & Anti-bruteforce** : sous Redis (`RedisOtpStore`, `RedisLoginSecurityGuard`), les compteurs OTP (3 requêtes / 15 min, TTL 5 min, 5 tentatives), le verrouillage de login (5 échecs) et l'anti-replay TOTP s'exécutent via scripts Lua atomiques.
- **Rotation sécurisée des Refresh Tokens** : verrou pessimiste `PESSIMISTIC_WRITE` sur `UserSessionRepository` ; toute réutilisation d'un refresh token déjà tourné révoque immédiatement la famille de sessions (`401`).
- **Confidentialité financière & BOLA** : `commissionFcfa` est exclu des réponses publiques (`GET /listings`, `GET /listings/{refOrSlug}`) et forcé à masqué dans `/share` pour les anonymes et acheteurs ; les favoris et alertes appliquent une vérification stricte du propriétaire.
- **CSRF hybride** : `CookieCsrfTokenRepository` (`SameSite=Lax; Secure`) activé pour l'authentification par cookie, avec exemption pour les clients Bearer (`Authorization: Bearer `) et les `POST` publics stateless.

---

## 6. Tests & Vérification

### Suite de tests existante (`19` tests répartis sur `6` classes)

- `NzountouGlobalApplicationTests` (`1` test) : chargement du contexte Spring.
- `SchemaMigrationConsistencyTest` (`3` tests) : parité stricte entre [`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql) et [`../schema.sql`](../schema.sql).
- `PlatformMetaAndHealthControllerTest` (`6` tests) : `/api/v1/health`, `/api/v1/meta/pillars`, validation des 5 pôles.
- `ProdProfileSecurityTest` (`2` tests) : durcissement du profil `prod-ovh` (Swagger désactivé, fail-closed sans Redis).
- `AuthFlowIntegrationTest` (`5` tests) : flux OTP acheteur, anti-SIM swap, login + 2FA TOTP, rotation/révocation refresh token, séparation de surface.
- `CatalogAndRetentionIntegrationTest` (`2` tests) : cycle de vie annonces, masquage de commission, favoris (`priceDropped`) et alertes BOLA.

### Commandes d'exécution

```bash
# Exécution standard (avec accès réseau / dépôt Maven distant)
mvn -f backend/pom.xml test

# Exécution en mode hors-ligne / sandbox (recommandé si ~/.m2 utilise _remote.repositories)
mvn -llr -o -f backend/pom.xml test
```

> **Avertissement de périmètre (H2 vs PostgreSQL / Redis)** :
> Les tests automatisés actuels utilisent le profil `test` ([`application-test.yml`](src/test/resources/application-test.yml)) sur **H2 en mode PostgreSQL** (`ddl-auto: create-drop`, `flyway.enabled: false`, autoconfiguration Redis exclue et implémentations `InMemoryOtpStore` / `InMemoryLoginSecurityGuard`). L'exécution réelle des migrations Flyway [`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql) sur PostgreSQL 16 et des scripts Lua sur Redis 7 doit être validée contre les conteneurs de [`../docker-compose.yml`](../docker-compose.yml) (ou Testcontainers) en environnement avec daemon Docker actif.

---

## 7. Checklist déploiement VPS OVH (`prod-ovh`)

- Définir `SPRING_PROFILES_ACTIVE=prod-ovh`.
- Fournir des secrets robustes (>= 32 caractères pour `JWT_SECRET` et `OTP_HMAC_SECRET`) et des mots de passe distincts pour PostgreSQL, Redis et MinIO.
- S'assurer que **Redis 7** est joignable au démarrage : `OtpStoreConfig` bloque le démarrage (fail-closed) si `StringRedisTemplate` est indisponible sous `prod-ovh`.
- Vérifier que le reverse proxy (Nginx / Caddy / Cloudflare WAF) transmet les en-têtes `X-Forwarded-*` (`server.forward-headers-strategy: framework` est activé) et termine TLS pour les origines `https://nzountou.cm` et `https://admin.nzountou.cm`.
- Vérifier l'application de [`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql) (dont le trigger append-only sur `audit_logs`) et le maintien de la chaîne `?stringtype=unspecified` sur l'URL JDBC PostgreSQL pour le mapping des `ENUM`.
- Confirmer que `/swagger-ui.html` et `/v3/api-docs` restent désactivés en `prod-ovh`.

---

## 8. Liens vers la documentation du projet

- [Suivi d'avancement quotidien (`PROGRESSION.md`)](../PROGRESSION.md)
- [Cahier des charges (`Cahier_des_Charges_NZOUNTOU_GLOBAL.md`)](../Cahier_des_Charges_NZOUNTOU_GLOBAL.md)
- [Architecture interactive (`architecture_NZOUNTOU_GLOBAL.html`)](../architecture_NZOUNTOU_GLOBAL.html) et [vue HD (`architecture_NZOUNTOU_GLOBAL_HD.png`)](../architecture_NZOUNTOU_GLOBAL_HD.png)
- [Modèle de données HD (`modele_donnees_NZOUNTOU_GLOBAL_HD.png`)](../modele_donnees_NZOUNTOU_GLOBAL_HD.png)
- [Schéma SQL racine (`schema.sql`)](../schema.sql) & [Migration Flyway (`V1__init_schema.sql`)](src/main/resources/db/migration/V1__init_schema.sql)
- [Infrastructure locale (`docker-compose.yml`)](../docker-compose.yml) & [modèle d'environnement (`.env.example`)](../.env.example)
