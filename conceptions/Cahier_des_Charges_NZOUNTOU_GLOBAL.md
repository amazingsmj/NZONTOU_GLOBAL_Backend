# Cahier des Charges Fonctionnel & Technique
## Plateforme Omnicanale Mobile, Portail Web & Back-Office — NZOUNTOU GLOBAL

![Logo Officiel NZOUNTOU GLOBAL](./maquettes_NZONTOU_App/logo_nzountou_global_medaillon_transparent.png)

| Métadonnée | Détail |
| :--- | :--- |
| **Projet** | Plateforme **NZOUNTOU GLOBAL** : Application Mobile (PWA / Natif) + Portail Web Public SEO + Console Back-Office Web |
| **Slogan & Valeurs** | *Une Vision Sans Limite* • *Discipline • Persévérance • Excellence* • Variante 2A (Bleu Nuit `#0A1D56` & Or `#C89B3C`) |
| **Zone cible** | Yaoundé & Cameroun (extension Douala, Kribi, Bafoussam) + **Investisseurs Diaspora** (Europe, Amérique du Nord, Afrique) |
| **Devise & Canaux clés** | Franc CFA (FCFA / XAF) • WhatsApp `+237` • Orange Money & MTN MoMo • Pages Facebook / Instagram / YouTube / TikTok |
| **Couverture fonctionnelle** | **12 Modules (`M1` à `M12`) • 32 Écrans (24 Mobile `V01–V24` + 8 Web Desktop `W01–W08`) • 5 Pôles** |
| **Version & Date** | **v1.3** — Décembre 2026 *(Modèle de données minimaliste 6 tables intégré + script PostgreSQL `schema.sql`)* |

---

## 1. Contexte, Genèse & Vision Omnicanale

### 1.1 Origine du besoin
L'écosystème **NZOUNTOU GLOBAL** anime aujourd'hui une communauté active sur WhatsApp (groupe en mode *« Seulement les admins peuvent envoyer des messages »*) regroupant des courtiers, des partenaires métiers (*PEINTA AUTO*, *Dylane EPSC*, *Innov Industry Consulting*…) et des centaines d'acheteurs/investisseurs basés au Cameroun et dans la diaspora.

Chaque jour, de nombreuses opportunités commerciales à forte valeur (immeubles de rapport à 30–65 millions FCFA, villas titrées, terrains en liquidation urgente au m², immatriculation et lotissement foncier, véhicules VTC/Yango, prestations professionnelles **DYNZ Services**, programmes **Études / Travail / Formations / Voyages** et prestations événementielles) transitent par WhatsApp et les pages sociales dédiées de chaque pôle.

### 1.2 Limites structurelles de WhatsApp constatées sur le terrain
1. **Texte et médias dissociés** : la description est postée dans un message, et les photos (parfois jusqu'à `+29 photos` en vrac) dans un ou plusieurs autres messages séparés.
2. **Absence totale de filtrage métier & d'indexation Google** : impossible de trier par quartier (*Odza*, *Ekoumdoum*, *Mballa 2*, *Nkolbisson*, *PK0 Famassi*, *Mkométou*), budget FCFA, prix/m², rendement locatif ou statut foncier (*Titre Foncier à main*, *1 seul signataire*, *Devant Notaire*), ni d'être découvert depuis une recherche Web par la diaspora.
3. **Éphémérité & obsolescence** : une opportunité publiée la veille est rapidement enfouie sous de nouveaux messages ; aucun indicateur temps réel ne précise si un bien est encore **Disponible**, **Réservé** ou **Vendu**.
4. **Friction de saisie & d'administration** : la majorité des offres sont transférées depuis d'autres groupes WhatsApp ; les courtiers et la direction manquent d'un poste de travail Web structuré pour importer rapidement, modérer et piloter les commissions.
5. **Risque de doublons & d'opacité sur les commissions** : un même bien peut être republié par plusieurs intermédiaires à des prix divergents (ex. `65M` vs `68M FCFA`), nuisant à la crédibilité du réseau.

### 1.3 Vision & Articulation des 3 Canaux (WhatsApp & Réseaux Sociaux • Mobile • Web)
Plutôt que de remplacer l'usage naturel de WhatsApp et des réseaux sociaux (**Facebook, Instagram, YouTube, TikTok**) au Cameroun, la plateforme **NZOUNTOU GLOBAL** (*« Une équipe, une vision, des résultats »*) fédère un **écosystème omnicanal unifié** :
- **Canal 1 — Application Mobile / PWA (`V01–V24`)** : l'outil **terrain et instantané** dans la poche des acheteurs et courtiers (ouverture immédiate depuis un lien WhatsApp, navigation tactile, Import IA express sur le terrain, bascule *Vendu* en 1 tap, alertes push).
- **Canal 2 — Portail Web Public Desktop & SEO (`nzountou.cm`, `W01–W04`)** : la **vitrine de référence indexée sur Google** pour les acheteurs au bureau et la **Diaspora** (recherche multi-critères avec panneau latéral persistant, galerie HD `1+4`, simulateurs investisseur, comparateur côte-à-côte de 3 biens exportable en PDF, tunnels billetterie & devis B2B).
- **Canal 3 — Console Back-Office Web Pro & Direction (`admin.nzountou.cm`, `W05–W08`)** : le **poste de commandement opérationnel** des courtiers, partenaires et Super-Admins (Studio Import IA split-screen avec glisser-déposer de 30 photos WebP, console de modération anti-doublon côte-à-côte, pipeline CRM Kanban 4 étapes et exports financiers CSV/PDF).

---

## 2. Périmètre Métier : 5 Pôles d'Activité & Répartition des Surfaces

### 2.1 Les 5 pôles de l'écosystème

| Pôle | Code Couleur | Offres & Sous-catégories couvertes | Spécificités métier clés |
| :--- | :---: | :--- | :--- |
| **IMMO** | `#C8921F` (Or) | Achat, vente, **immatriculation** et **lotissement** de terrains et maisons, Immeubles de rapport, Villas, Liquidations « Chaud Chaud », Locations | Superficie (`m²` / `Ha`), prix global ou `/m²`, simulateur surface morcelable & amortissement, **revenu locatif mensuel/annuel**, statut juridique (*TF à main*, *Immatriculation*, *Lotissement*, *1 seul signataire*, *Devant Notaire*) |
| **AUTO** | `#1D4ED8` (Bleu) | Achat, vente et location de véhicules, Spécial VTC/Yango, Location avec chauffeur, 4x4/SUV, Pièces | Marque/Modèle, Année, Puissance (`CV`), Boîte, **Volant Direct (LHD) vs Converti**, *Moteur d'origine non ouvert*, *Jamais fait le taxi*, **transparence commission intermédiaire** |
| **EVENTS** | `#9333EA` (Violet) | Photo, Vidéo 4K, Drone immobilier, Wedding Planner, Sorties & Billetterie (*Lac D'AKAK*) | Date & heure, jauge places restantes, checklist prestations incluses, sélecteur de pass, e-billet QR WhatsApp, paiement Orange Money / MTN MoMo |
| **TRAVEL AGENCY** | `#0284C7` (Bleu Ciel) | **Études** (admissions & bourses), **Travail** (mobilité internationale), **Formations** certifiantes & **Voyages** (billets NSI, visas, séjours Kribi, navettes) | Pays cible, type de programme (*Études / Travail / Formation / Voyage*), niveau/prérequis, checklist des pièces de dossier, paiement échelonné, suivi dossier & accueil aéroport 24/7 |
| **P.S. (DYNZ Services)** | `#15803D` (Vert) | Prestations professionnelles adaptées aux besoins : Formalisation d'entreprise (forfait `175 000 FCFA`), Design/Branding, Artisans & services B2B/B2C | Livrables inclus (RCCM, Statuts timbrés, NIU DGI, ACF), **options complémentaires cochables** avec calcul de devis instantané, garanties & facturation |

### 2.2 Complémentarité fonctionnelle Mobile vs Web

| Dimension | Application Mobile / PWA (`V01`–`V24`) | Portail Web Public (`W01`–`W04`) | Console Back-Office Web (`W05`–`W08`) |
| :--- | :--- | :--- | :--- |
| **Public cible** | Acheteurs mobiles Cameroun, courtiers en déplacement | Investisseurs Diaspora, cadres au bureau, trafic Google SEO | Direction Super-Admin, Admins courtiers, Partenaires certifiés |
| **Usages clés** | Consultation rapide depuis lien WhatsApp, import IA nomade, bascule *Vendu* terrain, alertes push | Recherche multi-filtres persistants, galerie HD `1+4`, comparateur **3 biens + export PDF**, billetterie & devis B2B | Dashboard KPIs réseau, Studio Import IA **split-screen** + import lot, comparateur **anti-doublon côte-à-côte**, CRM **Kanban** + exports CSV/PDF |
| **Point d'entrée** | Icône écran d'accueil (PWA / Store) ou lien `nzountou.cm/r/...` | `https://nzountou.cm` (pages indexées par ville/quartier/pôle) | `https://admin.nzountou.cm` (accès sécurisé par rôle RBAC) |

### 2.3 Écosystème Social Officiel & Identité des Branches
Chaque pôle dispose de son **sous-logo propre** (gravitation autour du médaillon central `NG` : monogrammes `NA`, `NI`, `NE`, icône `P.S. / DYNZ Services` et globe/avion `Travel Agency`) ainsi que d'une **page Facebook officielle dédiée**, relayée sur **Instagram, YouTube et TikTok** :

| Pôle / Branche | Sous-identité & Accroche officielle | Page Facebook dédiée |
| :--- | :--- | :--- |
| **AUTO** | Achat • Vente • Location de véhicules | `https://www.facebook.com/profile.php?id=61589412002165` |
| **IMMO** | Achat • Vente • Immatriculation & Lotissement de terrains et maisons | `https://www.facebook.com/profile.php?id=61589439660857` |
| **EVENTS** | Photo • Vidéo • Drone • Wedding planner | `https://www.facebook.com/profile.php?id=61592167100571` |
| **P.S. (DYNZ Services)** | Des prestations professionnelles adaptées à vos besoins | `https://www.facebook.com/profile.php?id=100063670972834` |
| **TRAVEL AGENCY** | Études • Travail • Formations • Voyages | *Lien Facebook dédié à renseigner via la configuration applicative (config JSON / Back-Office)* |

*Note d'architecture : les URLs des pages Facebook, Instagram, YouTube et TikTok (globales et par pôle) sont administrables dynamiquement depuis la configuration applicative (config JSON / Back-Office) afin de mettre à jour les liens sans redéploiement.*

---

## 3. Acteurs, Rôles & Matrice des Permissions (RBAC Multi-Support)

### 3.1 Profils utilisateurs
1. **Visiteur (Anonyme)** : consultation libre sur Mobile et Portail Web Public, recherche avancée, fiches détails, simulateurs et contact WhatsApp (zéro friction à l'entrée pour maximiser la conversion depuis WhatsApp et Google).
2. **Acheteur / Investisseur (Inscrit OTP `+237`)** : favoris synchronisés entre Mobile et Web, comparateur côte-à-côte (2 biens Mobile / 3 biens Web + export PDF), alertes Push & WhatsApp sur critères, réservation de pass et suivi de devis.
3. **Apporteur d'Affaires / Partenaire Certifié** *(ex. PEINTA AUTO, Innov Industry Consulting, Dylane EPSC)* : soumission d'annonces via Mobile ou Studio Web Split-Screen, gestion de ses propres annonces, partage lien propre avec *commission masquée*, suivi de ses deals. *Publication soumise à validation Super-Admin.*
4. **Admin / Courtier NZOUNTOU GLOBAL** : publication directe sans attente (Mobile & Back-Office Web), bascule 1-clic *Disponible / Réservé / Vendu*, suivi des clics WhatsApp et gestion de son pipeline CRM.
5. **Super-Admin (Direction NZOUNTOU GLOBAL)** : accès complet à la console `admin.nzountou.cm`, modération de la file d'attente, arbitrage des alertes **anti-doublon**, certification des partenaires, pilotage global des commissions et exports financiers.

### 3.2 Matrice des permissions par rôle et surface

| Fonctionnalité | Surfaces | Visiteur | Acheteur OTP | Apporteur / Pro | Admin | Super-Admin |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Consulter catalogues, recherche avancée & fiches | Mobile • Web | ✅ | ✅ | ✅ | ✅ | ✅ |
| Contacter via WhatsApp pré-rempli / Téléphone | Mobile • Web | ✅ | ✅ | ✅ | ✅ | ✅ |
| Favoris synchronisés, Comparateur (2–3 biens) & Alertes | Mobile • Web | — | ✅ | ✅ | ✅ | ✅ |
| Réserver un pass Event / Configurer un devis B2B | Mobile • Web | ✅* | ✅ | ✅ | ✅ | ✅ |
| Soumettre une annonce (Import IA / Studio Web / Wizard) | Mobile • Back-Office | — | — | ✅ *(modérée)* | ✅ *(directe)* | ✅ *(directe)* |
| Partager lien court OpenGraph (*Masquer commission*) | Mobile • Web • Back-Office | ✅ *(public)* | ✅ *(public)* | ✅ | ✅ | ✅ |
| Basculer statut (*Disponible / Réservé / Vendu*) | Mobile • Back-Office | — | — | Ses biens | Ses biens | Tous les biens |
| Modération file d'attente & Comparateur Anti-doublon | Mobile • Back-Office | — | — | — | — | ✅ |
| Dashboard KPIs, CRM Kanban Deals & Exports CSV/PDF | Back-Office Web | — | — | Ses deals | Ses deals | Global réseau |

*\*Avec saisie téléphone `+237` rapide pour envoi du e-billet QR ou récapitulatif de devis sur WhatsApp.*

---

## 4. Spécifications Fonctionnelles Détaillées (`M1` à `M12`)

### 4.1 Socle Transversal & Parcours Acheteur Multi-Support (`M1` à `M7`)

#### Module M1 — Onboarding & Authentification WhatsApp (`V01`, `V02`, `V18` + Connexion Web)
- **Splash Screen Prestige Mobile (`V01`)** : médaillon *Variante 2A* sur fond Bleu Nuit & Or (durée max 3 s, bouton *Passer* immédiat).
- **Authentification unifiée Mobile & Web (`V02`, `V18`)** : saisie pré-formatée Cameroun `+237 6XX XX XX XX` (ou indicatif international pour la Diaspora sur Web), mot de passe/PIN masquable, et **Connexion Rapide par OTP WhatsApp** (code 6 chiffres via WhatsApp Business Cloud API, validité 5 min, renvoi plafonné).
- **Session synchronisée** : un compte vérifié sur Mobile retrouve instantanément ses favoris, comparatifs et alertes sur le Portail Web Desktop (et inversement).

#### Module M2 — Accueil, Hub Écosystème & 5 Catalogues (`V03`, `V06`, `V09`, `V11`, `V13`, `V15`, `V17` + `W01`, `W02`)
- **Accueil multi-pôles** : sélecteur de ville (*Yaoundé* par défaut, extension *Douala*, *Kribi*, *Bafoussam*), barre de recherche rapide, vitrine des **5 pôles officiels** avec compteurs temps réel et mise en avant d'offres vedettes investisseur et promotionnelles (*Formalisation 175 000 FCFA*).
- **Catalogues sectoriels dédiés** : sous-onglets métier par pôle (**IMMO** : *Immeubles / Villas / Terrains / Immatriculation & Lotissement / Liquidations* ; **AUTO** : *Achat / Vente / Location / Spécial Yango / 4x4* ; **EVENTS** : *Photo & Vidéo / Drone / Wedding Planner / Billetterie* ; **TRAVEL AGENCY** : *Études / Travail / Formations / Voyages* ; **P.S. — DYNZ Services** : *Entreprises / Design & Branding / Artisans / Sur mesure*).
- **Accès aux pages sociales par pôle** : chaque en-tête de catalogue et le Hub Écosystème (`V06`, `W01`) affichent le sous-logo de la branche et un bouton discret *« Suivre sur Facebook »* + liens communautaires (*Instagram, YouTube, TikTok*).

#### Module M3 — Moteur de Recherche & Filtres Camerounais (`V05` Mobile + `W02` Web)
- Recherche plein texte tolérante aux fautes et abréviations terrain (`2ch`, `2dch`, `TF`, `r-d-c`, `chaud`, `Yango`, `LHD`).
- **Expérience Desktop dédiée (`W02`)** : panneau latéral de filtres persistants sans rechargement de page, URL filtrables et partageables (`nzountou.cm/catalogue/immo?ville=yaounde&quartier=odza&tf=1`), tri multi-critères (*Plus récents*, *Prix croissant/décroissant*, *Meilleur rendement*, *Liquidations urgentes*) et raccourci direct *« Enregistrer cette alerte WhatsApp »*.

#### Module M4 — Fiches Détails Adaptatives & Simulateurs (`V04`, `V10`, `V12`, `V14`, `V16` + `W03`)
- **Immeuble de rapport (`V04`, `W03`)** : bloc prestige Bleu Nuit & Or *Revenu Locatif Actuel* vs *Potentiel mensuel/annuel*, calcul automatique du **rendement brut annuel** (`13,8 %`) et de la durée d'amortissement estimée, garanties notaire, et sur Desktop **galerie mosaïque HD `1+4` + panneau d'action WhatsApp collant**.
- **Terrain / Liquidation / Immatriculation & Lotissement (`V10`)** : simulateur interactif de surface morcelable (`300 m²`, `500 m²`, `1 000 m²` ou saisie libre × prix/m²), checklist foncière transparente (*Immatriculation directe, Bornage, Lotissement approuvé, Notaire*), bouton *Demander point GPS & plan de masse*.
- **Véhicule (`V12`)** : bandeau **Transparence Commission** (montant exact FCFA ou inclus), grille mécanique (`CV`, boîte, année, volant LHD/converti), badges de contrôle qualité (*Moteur non ouvert*, *Jamais fait le taxi*).
- **Événements & Forfait B2B DYNZ Services (`V14`, `V16`, `W04`)** : compteur temps réel de places restantes, sélecteur de pass, configurateur d'options B2B recalculant le total FCFA en direct.
- **Dossier Travel Agency — Études / Travail / Formations / Voyages (`V17`)** : fiche dédiée précisant le pays de destination, le type de programme (*Admission universitaire, Contrat/Permis de travail, Formation certifiante, Billet/Visa/Séjour*), le niveau requis, la checklist des pièces à fournir, l'échéancier de règlement et le CTA WhatsApp conseiller pré-rempli.
- **Conversion WhatsApp pré-remplie** : chaque fiche déclenche un message contenant automatiquement la référence unique (`[NG-IMMO-042]`) et l'URL courte du bien, avec option **Visite vidéo WhatsApp** pour la diaspora.

#### Module M5 — Galerie HD & Partage Intelligent WhatsApp / OpenGraph (`V20` + `W03`, `W06`)
- Visionneuse HD zoomable gérant les albums volumineux (`+29 photos`) avec filigrane discret *NZOUNTOU GLOBAL*.
- **Générateur de lien court (`https://nzountou.cm/r/NG-IMMO-042`)** : remplace l'envoi de 29 photos en vrac par 1 résumé structuré + 1 carte enrichie OpenGraph (vignette HD + titre + prix FCFA).
- **Interrupteur courtier « Masquer ma commission (partage client) »** : génère un lien/texte propre destiné au client final sans exposer la marge d'intermédiation.
- **Générateur de relais Réseaux Sociaux (Facebook / Instagram / TikTok)** : en 1 clic depuis `V20` ou `W06`, copie une publication formatée aux codes de la branche (accroche, points clés, lien court `nzountou.cm/r/...`, lien d'abonnement de la page Facebook du pôle) prête à être publiée ou partagée.

#### Module M6 — Favoris Synchronisés, Comparateur & Alertes (`V21`, `V22` + `W04`)
- **Favoris intelligents** : synchronisation temps réel Mobile ↔ Web des badges (`Disponible`, `Baisse de prix -3M`, `Vendu • Archivé` avec recommandation de 3 biens similaires).
- **Comparateur côte-à-côte** : 2 biens sur Mobile (`V21`), **jusqu'à 3 biens simultanément sur Web Desktop (`W04`)** avec mise en vert automatique des critères gagnants (prix, surface, prix/m², revenu locatif, TF) et bouton **Exporter comparatif PDF** (partageable en famille ou avec un notaire/banque).
- **Alertes personnalisées** : alertes Push + WhatsApp sur critères sauvegardés (*« Odza Titré < 40M »*, *« Voiture Yango < 2,5M »*).

#### Module M7 — Billetterie Événementielle, Devis B2B & Paiements Locaux (`V14`, `V16` + `W04`)
- Intégration d'un agrégateur Cameroun (**Campay**, **NotchPay** ou **CinetPay**) pour accepter **Orange Money** et **MTN Mobile Money (MoMo)** en FCFA, aussi bien sur Mobile que sur Web Desktop (saisie numéro + validation USSD push sur le téléphone du client).
- Génération automatique d'un **e-billet PDF/image avec QR Code unique** livré sur WhatsApp (et téléchargeable sur Web) + vérification par scan côté admin du pôle **EVENTS**.

---

### 4.2 Portail Web Public : Vitrine SEO, Diaspora & Acquisition (`M8`)

#### Module M8 — Portail Web Public, SEO Local & Expérience Diaspora (`W01` à `W04`)
- **Vitrine institutionnelle & SEO Google Cameroun** : pages dédiées et indexables par pôle, ville et quartier (ex. `/immo/yaounde/odza`, `/auto/yaounde/yango`, `/services/formalisation-entreprise-cameroun`) avec rendu côté serveur (**SSR**), métadonnées dynamiques (`<title>`, `meta description`, balises canoniques), `sitemap.xml` automatisé et données structurées Schema.org (`RealEstateListing`, `Vehicle`, `Event`, `Service`).
- **Cartes sociales OpenGraph & Annuaire Communautaire** : génération serveur des balises `og:title`, `og:description`, `og:image` (WebP/JPEG optimisé `1200×630`) pour WhatsApp, Facebook, Instagram et LinkedIn ; intégration sur l'accueil (`W01`) et le pied de page Web d'un **bloc « Suivez nos pages officielles »** reliant les pages Facebook dédiées par pôle ainsi que les comptes **Instagram, YouTube et TikTok** de NZOUNTOU GLOBAL.
- **Parcours dédié Diaspora** : consultation confortable sur grand écran, conversion indicative optionnelle FCFA ↔ EUR / USD à titre informatif (le prix contractuel restant en FCFA), export PDF de fiches et comparatifs, et prise de rendez-vous pour **visite vidéo WhatsApp en direct**.
- **Installation PWA transparente** : bannière discrète permettant d'installer l'application NZOUNTOU GLOBAL sur l'écran d'accueil smartphone ou ordinateur sans téléchargement de 80 Mo sur les stores.

---

### 4.3 Outils Courtiers, Publication IA & Console Back-Office Web (`M9` à `M12`)

#### Module M9 — Studio Import Magique WhatsApp (IA) & Wizard Guidé (`V07`, `V19` + `W06`)
- **Mobile (`V07`, `V19`)** : collage express + aperçu éditable ou Wizard guidé 4 étapes avec sauvegarde brouillon hors-ligne.
- **Studio Web Split-Screen (`W06` — productivité bureau)** :
  - **Volet gauche** : collage direct (`Ctrl+V`) du texte WhatsApp brut + zone **glisser-déposer jusqu'à 30 photos/vidéos** avec compression WebP automatique, réorganisation par glisser-déposer, choix de la photo de couverture, filigrane optionnel et calcul immédiat du hash anti-doublon.
  - **Volet droit** : fiche structurée extraite par LLM (**Gemini Flash**) en `< 5 secondes` avec jauge de complétude, génération du slug SEO & URL courte, **aperçu temps réel de la carte OpenGraph WhatsApp** (avec toggle *Masquer ma commission*), bouton **« Copier post Facebook du pôle »** et historique des imports récents.
  - **Import en lot (Admin)** : possibilité d'importer plusieurs offres partenaires (CSV ou multi-messages WhatsApp) en file de brouillons.

#### Module M10 — Console Direction, KPIs & Gestion Catalogue (`V08` + `W05`)
- **Dashboard Super-Admin (`W05`, `admin.nzountou.cm`)** :
  - Indicateurs consolidés Mobile + Web en temps réel : annonces actives par pôle, taux de fraîcheur, clics WhatsApp (répartition Mobile vs Web Desktop), commissions encaissées vs en cours, doublons interceptés, temps moyen d'import IA.
  - Graphique des conversions WhatsApp par pôle d'activité et panneau *Actions Prioritaires* (doublons en attente, soumissions partenaires, rappels automatiques de fraîcheur à **J+15**).
  - **Tableau de gestion catalogue avec bascule 1-clic** (*Disponible / Réservé / Vendu*), recherche instantanée par référence (`NG-IMMO-042`) et copie rapide du lien de partage WhatsApp.

#### Module M11 — Console Modération & Comparateur Anti-Doublon (`V23` + `W07`)
- **Moteur Anti-Doublon automatique** : calcul d'un score de similarité à chaque soumission sur `(pôle, quartier, superficie ±10 %, prix ±15 %, hash perceptuel des photos > 85 %)`.
- **Console Web d'Inspection Côte-à-Côte (`W07`)** :
  - File de validation filtrable (*Tous*, *Alerte Doublon*, *Partenaires certifiés*).
  - **Comparaison visuelle côte-à-côte** entre l'annonce officielle active (ex. `NG-IMMO-042` à `65M FCFA`) et la soumission suspecte (ex. `68M FCFA`, écart `+3M`), avec décomposition des 4 sous-scores (`Quartier`, `Superficie`, `Hash Photo`, `Écart Prix`).
  - Actions dédiées avec **notification WhatsApp motivée automatique** vers l'apporteur : *Bloquer doublon*, *Lier en co-courtage sur l'annonce officielle*, *Demander justificatif / correction*, ou *Approuver & Publier*.

#### Module M12 — CRM Web Kanban : Deals, Apporteurs & Commissions (`V24` + `W08`)
- **Pipeline Kanban Web 4 colonnes (`W08`)** : `1. Prospect WhatsApp` → `2. Visite Programmée` → `3. Chez le Notaire` → `4. Clôturé / Payé` (déplacement par glisser-déposer ou changement d'étape rapide).
- **Pilotage financier FCFA** : suivi en direct des commissions *Encaissées* vs *En cours*, volume d'affaires actif, taux de clôture et calcul automatique des quotes-parts maison / apporteur.
- **Gestion partenaires & exports** : classement mensuel des meilleurs apporteurs (*Dylan Nzountou*, *Dylane EPSC*, *PEINTA AUTO*), certification des comptes partenaires et **export CSV / PDF** des états de reversements pour la comptabilité.

---

## 5. Modèle de Données Conceptuel & Relationnel (Schéma Minimaliste — 6 Tables)

Le modèle de données cible adopte une approche **Lean PostgreSQL 16** strictement factorisée à **6 tables et 51 colonnes vitales**, optimisée pour le démarrage rapide sans redondance SQL tout en couvrant l'ensemble des **5 pôles** (`IMMO`, `AUTO`, `EVENTS`, `TRAVEL`, `PS / DYNZ Services`) et des **32 écrans Mobile & Web**. Le script exécutable prêt à l'emploi est fourni dans [`schema.sql`](./schema.sql) à la racine du projet.

![Modèle de Données Minimaliste — 6 Tables](./modele_donnees_NZOUNTOU_GLOBAL_HD.png)

### 5.1 Dictionnaire des 6 Tables & Attributs Vitaux

| Table | Attributs vitaux (51 colonnes au total) | Relations & Contraintes |
| :--- | :--- | :--- |
| **`users`** *(8 cols)* | `id` *(PK UUID)*, `phone_e164` *(UQ `+237...`)*, `full_name`, `org_name` *(NULL si particulier ; ex. PEINTA AUTO)*, `role` *(`BUYER`, `PARTNER`, `ADMIN`, `SUPER_ADMIN`)*, `city`, `is_verified` *(OTP / certifié)*, `created_at` | 1—N `listings` *(owner)*, `favorites`, `alerts`, `transactions` *(buyer / broker)* |
| **`listings`** *(15 cols)* | `id` *(PK UUID)*, `ref_code` *(UQ `NG-IMMO-042`)*, `owner_id` *(FK)*, `pillar` *(`IMMO`, `AUTO`, `EVENTS`, `TRAVEL`, `PS`)*, `subtype`, `title` *(IDX `pg_trgm`)*, `description`, `price_fcfa` *(NULL = sur demande)*, `commission_fcfa`, `city` *(IDX)*, `neighborhood` *(IDX)*, `status` *(`PENDING`, `ACTIVE`, `RESERVED`, `SOLD`, `REJECTED`)*, `attributes_json` *(JSONB GIN : TF, m², loyer, LHD, études/travail, SEO/slug, post FB…)*, `wa_clicks`, `created_at` | N—1 `users`, 1—N `media`, 1—N `favorites`, 1—N `transactions` |
| **`media`** *(7 cols)* | `id` *(PK UUID)*, `listing_id` *(FK `ON DELETE CASCADE`)*, `url_webp` *(HD `< 180 Ko`)*, `url_thumb` *(vignette `< 40 Ko`)*, `is_cover` *(1 max par annonce)*, `sort_order`, `perceptual_hash` *(IDX `CHAR(64)` anti-doublon `> 85 %`)* | N—1 `listings` |
| **`favorites`** *(3 cols)* | `user_id` *(PK, FK `CASCADE`)*, `listing_id` *(PK, FK `CASCADE`)*, `saved_price_fcfa` *(détection automatique baisse de prix)* | N—1 `users`, N—1 `listings` |
| **`alerts`** *(6 cols)* | `id` *(PK UUID)*, `user_id` *(FK `CASCADE`)*, `pillar`, `criteria_json` *(JSONB : quartiers, budget max, TF, LHD…)*, `channel` *(`PUSH`, `WHATSAPP`, `BOTH`)*, `is_active` | N—1 `users` |
| **`transactions`** *(12 cols)* | `id` *(PK UUID)*, `listing_id` *(FK `RESTRICT`)*, `buyer_id` *(FK `SET NULL`, acheteur connecté)*, `broker_id` *(FK `SET NULL`, courtier assigné)*, `kind` *(`BOOKING`, `DEAL`)*, `customer_phone`, `stage_status` *(`PROSPECT`, `VISIT`, `NOTARY`, `PAID`, `CLOSED`, `CANCELLED`)*, `amount_fcfa`, `commission_fcfa`, `payment_method` *(`OM`, `MOMO`, `WA`)*, `meta_json` *(JSONB : quantité, options B2B, `qr_token`, nom prospect, statut reversement…)*, `updated_at` | N—1 `listings`, N—0..1 `users` *(`buyer_id`)*, N—0..1 `users` *(`broker_id`)* |

### 5.2 Arbitrages de Factorisation Lean (`11 → 6 tables`)
- **Partenaires certifiés (`users.org_name`)** : la table `partner_orgs` est fusionnée dans `users.org_name`, évitant une jointure supplémentaire à chaque lecture du catalogue tout en conservant le nom de l'enseigne (*PEINTA AUTO*, *Innov Industry Consulting*…).
- **Référentiel des 5 pôles (config applicative)** : les codes pôles (`ENUM pillar_code`), couleurs, sous-logos et URLs sociales (Facebook, Instagram, YouTube, TikTok) sont portés par la configuration JSON / enum applicative plutôt que par une table SQL dédiée.
- **Unification Billetterie & CRM (`transactions`)** : les réservations événementielles / devis B2B (`BOOKING`) et le pipeline Kanban des affaires (`DEAL`) partagent une table transactionnelle unique typée par `kind`, avec deux clés étrangères explicites `buyer_id` *(acheteur connecté, optionnel)* et `broker_id` *(courtier assigné, gérant aussi le co-courtage lorsque `broker_id ≠ listings.owner_id`)* afin de lever toute ambiguïté sur les rôles `users`.
- **Codes OTP WhatsApp (Redis TTL 5 min)** : stockés en cache mémoire éphémère à expiration automatique pour ne pas polluer PostgreSQL.
- **Traçabilité & événements asynchrones (Logs structurés)** : assurés par la journalisation applicative structurée au démarrage (extensibles en tables `audit_logs` et `outbox_events` en Phase 2 selon la montée en charge).

---

## 6. Exigences Non-Fonctionnelles : Mobile Terrain & Web Desktop

### 6.1 Performance Bas Débit (3G/4G Cameroun) & Core Web Vitals
- Compression automatique serveur de toute photo en **WebP** (vignette `< 40 Ko`, HD `< 180 Ko`) + variante `og:image` `1200×630` pour WhatsApp.
- Chargement progressif (*lazy loading*), pagination fluide et mise en cache locale PWA des dernières annonces consultées.
- Objectifs Web & Mobile : **`LCP < 2,5 s`** en 4G standard, **`CLS < 0,1`**, **`INP < 200 ms`**, poids initial JS optimisé (code-splitting strict entre le Portail Public et le Back-Office Web).

### 6.2 Responsive Design & Compatibilité Navigateurs
- **Breakpoints harmonisés** : Mobile (`360–767 px`, parcours `V01–V24`), Tablette (`768–1023 px`, grilles 2 colonnes adaptatives), Desktop (`1024–1440 px+`, parcours `W01–W08` avec conteneur `max-width: 1320 px` sur le portail public et pleine largeur fluide sur le Back-Office).
- Compatibilité assurée sur les 2 dernières versions majeures de Chrome (Android/Desktop), Safari (iOS/macOS), Firefox et Edge.

### 6.3 SEO Technique & Viralité OpenGraph
- Rendu serveur (**SSR**) pour toutes les pages publiques (Accueil, Catalogues par pôle/ville/quartier, Fiches détails) garantissant une indexation immédiate par Google.
- URL courtes canoniques (`nzountou.cm/r/NG-IMMO-042`) redirigeant proprement vers l'URL SEO complète tout en servant les métadonnées OpenGraph enrichies aux bots WhatsApp, Facebook et Telegram.

### 6.4 Sécurité, RBAC & Traçabilité Back-Office
- HTTPS/TLS obligatoire, authentification JWT + Refresh Token (stockés en cookies `HttpOnly; Secure; SameSite=Lax` sur Web avec protection CSRF), limitation anti-bruteforce sur l'envoi et la vérification des OTP WhatsApp.
- **Cloisonnement Back-Office** : sous-domaine dédié `admin.nzountou.cm` avec vérification stricte des rôles (`PARTNER`, `ADMIN`, `SUPER_ADMIN`) côté API sur chaque endpoint (aucune règle de sécurité reposant uniquement sur le front-end).
- Protection anti-scraping des téléphones via redirection tracée (`/go/wa/{ref_code}`) incrémentant `wa_clicks` et distinguant la source (`mobile` vs `web`) dans la télémétrie applicative.
- **Journalisation applicative structurée** enregistrant toute modération, blocage de doublon, modification de prix, bascule de statut et export de commissions (extensible en table `audit_logs` dédiée en Phase 2).

### 6.5 Accessibilité & Ergonomie Productivité
- Contraste minimal WCAG AA/AAA (`#0A1D56` sur `#FFFFFF`), zone tactile minimale `44×44 px` sur Mobile, lisibilité systématique des montants FCFA avec séparateurs de milliers (`65 000 000 FCFA`).
- Raccourcis clavier productivité dans le Back-Office Web (ex. `Ctrl+V` direct dans le Studio Import IA, navigation rapide dans la file de modération).

---

## 7. Architecture Technique Unifiée (Mobile + Portail Web + Back-Office)

| Couche | Option Recommandée (Agilité, SEO & Coût maîtrisé) | Justification |
| :--- | :--- | :--- |
| **Portail Web Public & PWA (`nzountou.cm`)** | **Nuxt 3 (Vue 3 / TypeScript)** ou **Next.js (React / TypeScript)** en mode **SSR + PWA** | Offre à la fois un **SEO Google optimal** (Cameroun + Diaspora), des cartes OpenGraph instantanées pour WhatsApp et une **expérience Mobile PWA** installable sans téléchargement de 80 Mo. |
| **Console Back-Office Web (`admin.nzountou.cm`)** | **Vue 3 / TypeScript** (ou même monorepo Next.js/Nuxt avec route/sous-domaine isolé) | Composants riches Desktop (tableaux filtrables, split-screen Import IA, Kanban CRM, graphiques, exports CSV/PDF) partageant les mêmes types TypeScript que le portail public. |
| **Application Mobile Native (Phase 3)** | **Flutter** (iOS & Android) consommant la même API REST | Déploiement sur Google Play & App Store avec notifications push natives une fois le marché validé par la PWA et le Portail Web. |
| **API Backend Unique** | **Spring Boot (Java)** ou **NestJS (TypeScript)** — architecture modulaire + **Outbox Pattern** | Une seule API sécurisée (OpenAPI/Swagger) sert le Portail Web, le Back-Office Web et l'application Mobile ; l'Outbox garantit la fiabilité des alertes WhatsApp et des webhooks de paiement. |
| **Base de Données & Recherche** | **PostgreSQL** (`JSONB` pour les attributs des 5 pôles + `pg_trgm` / index GIN pour recherche floue) | Combine intégrité transactionnelle (utilisateurs, réservations, deals, audit logs) et souplesse métier multi-pôles. |
| **Stockage Médias & CDN** | **Cloudflare R2** (ou AWS S3 + CloudFront) + worker de redimensionnement WebP & filigrane | Coût de bande passante sortante nul (R2) malgré les grands albums immobiliers (`+29 photos`) et la génération des cartes OpenGraph. |
| **Service Import IA & Anti-Doublon** | **Gemini Flash** (*Structured Outputs JSON*) + calcul de hash perceptuel (`pHash`) côté serveur | Extraction fiable du français camerounais et des abréviations WhatsApp à coût marginal (~0,001 USD / annonce) + détection robuste des photos recadrées/republiées. |
| **Messagerie & Paiements** | **WhatsApp Business Cloud API** (OTP, alertes, motifs de modération) + **Campay / NotchPay / CinetPay** (OM & MTN MoMo) | Intégrations natives au marché camerounais avec webhooks idempotents. |

---

## 8. Roadmap de Réalisation & KPIs Omnicanaux

### 8.1 Découpage en 3 phases progressives
- **Phase 1 — MVP Terrain Omnicanal : Portail Web + PWA + Studio Import IA (5 à 6 semaines)** :
  - Identité *Variante 2A*, **Portail Web Public SSR (`W01–W03`)** + **PWA Mobile (`V01–V06`, `V09–V13`, `V15–V17`, `V20`)** sur un socle unifié.
  - 5 Catalogues (**IMMO** incl. *Immatriculation & Lotissement*, **AUTO**, **EVENTS**, **TRAVEL AGENCY** *Études/Travail/Formations/Voyages*, **P.S. — DYNZ Services**), Recherche & Filtres quartiers/budget/TF, Fiches détails adaptatives + simulateurs, Partage lien court OpenGraph (*Masquer commission* + relais Facebook/réseaux) et annuaire des pages sociales officielles.
  - **Publication Double Mode (`V07`, `V19`, `W06`)** : Import Magique WhatsApp IA (mobile + Studio Web Split-Screen) et Wizard guidé 4 étapes, plus **Espace Admin rapide (`V08`, base `W05`)** pour basculer *Disponible / Réservé / Vendu* en 1 clic.
- **Phase 2 — Confiance, Rétention & Console Super-Admin Web (+4 semaines)** :
  - Inscription & **OTP WhatsApp (`V18`)** synchronisée Mobile ↔ Web.
  - **Favoris intelligents, Comparateur côte-à-côte (`V21` 2 biens / `W04` 3 biens + export PDF)** & **Alertes Push/WhatsApp (`V22`)**.
  - **Console Back-Office Web complète (`W05`, `W07`)** + modération mobile (`V23`) : Dashboard KPIs réseau, validation partenaires et **Comparateur Anti-Doublon côte-à-côte**.
- **Phase 3 — Monétisation, CRM Direction & Stores Natifs (+4 semaines)** :
  - **Billetterie Event QR + Paiement Orange Money / MTN MoMo (`V14`, module paiement `W04`)** et configurateur devis B2B complet.
  - **CRM Kanban Web (`W08`)** + suivi commissions mobile (`V24`), gestion partenaires & exports comptables CSV/PDF.
  - Extension multi-villes (*Douala*, *Kribi*, *Bafoussam*) et publication des applications natives Android / iOS.

### 8.2 Indicateurs clés de performance (KPIs Mobile & Web)
- **Productivité publication admin** : `< 30 secondes` sur Mobile et `< 20 secondes` via le Studio Web Split-Screen (contre 5+ min manuellement).
- **Taux de transformation WhatsApp** : nombre de leads qualifiés (`wa_clicks` + ventilation source Mobile vs Web Desktop via `/go/wa/{ref_code}`) par annonce et par semaine, avec suivi de la part **Diaspora / Web Desktop**.
- **Acquisition organique SEO & Réseaux Sociaux** : trafic mensuel issu de Google (*« immeuble titré Odza Yaoundé »*, *« voiture Yango Yaoundé »*, *« études étranger Yaoundé »*, *« formalisation entreprise Cameroun »*) et trafic généré par les **pages Facebook dédiées par pôle** (suivi UTM / liens courts `/r/...`), Instagram, YouTube et TikTok.
- **Fraîcheur du catalogue** : `> 95 %` des annonces actives réellement disponibles (bascule 1-clic + rappel automatique J+15).
- **Qualité & Fiabilité réseau** : `> 90 %` des doublons apporteurs interceptés avant publication grâce au moteur anti-doublon.

---
*Cahier des Charges v1.3 (Mobile, Portail Web Public, Back-Office Web, Écosystème Social & BDD 6 Tables) établi pour le projet NZOUNTOU GLOBAL — Décembre 2026.*
