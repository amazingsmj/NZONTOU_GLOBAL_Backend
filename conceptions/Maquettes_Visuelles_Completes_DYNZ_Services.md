# Dossier de Maquettes Visuelles & Spécifications UI/UX
## Application DYNZ Services (Cameroun)

![Logo DYNZ Services](/home/prooftag-catis/.gemini/antigravity-ide/brain/91e011d9-c79f-4acb-abd8-54a5604bd6bd/dz_services_logo_1790766062826.png)

---

### 📋 Résumé Exécutif

**DYNZ Services** est une plateforme marketplace Web/Mobile moderne spécialement conçue pour formaliser et optimiser les échanges commerciaux des groupes WhatsApp au Cameroun. 

La plateforme s'articule autour de 4 grands univers d'activité :
1. **🚗 AUTOMOBILE :** Véhicules, camions, pièces détachées.
2. **🏠 IMMOBILIER :** Terrains titrés, villas, appartements, bails.
3. **🎉 ÉVÉNEMENTIELS :** Ateliers créatifs, soirées, billets, sorties.
4. **🛠️ PRESTATION DE SERVICE :** Artisans, freelances, compétences professionnelles.

---

## 📱 1. Splash Screen Cinématique & Authentification

![Maquette Splash Screen & Authentification](/home/prooftag-catis/.gemini/antigravity-ide/brain/91e011d9-c79f-4acb-abd8-54a5604bd6bd/mockup_splash_auth_1790766722025.png)

### 🔹 Écran de Chargement (Splash Screen - Mode Sombre)
- **Design :** Arrière-plan dégradé sombre High-Tech avec projecteur d'ambiance et effet d'onde de choc circulaire (*Boom Shockwave*).
- **Branding :** Grand monogramme **`DZ`** en gros plan avec lueur néon Cyan/Violet/Orange, sous-ligné par un trait lumineux spectral et la mention **DYNZ Services**.
- **Animation :** Ballet dynamique des lettres suivi de l'éveil progressif des 4 badges d'univers (🚗 Auto, 🏠 Immo, 🎉 Événements, 🛠️ Services).
- **Navigation :** Bouton discret *"Passer ➔"* et redirection automatique fluide (5,4s) vers la page d'authentification.

### 🔹 Page d'Authentification (Sign-in / Sign-up)
- **Onglets :** Connexion & Inscription dynamiques.
- **Identifiants :** Saisie du numéro WhatsApp/Téléphone pré-formaté pour le Cameroun (`+237 6...`).
- **Sécurité :** Champ mot de passe avec bouton d'œil d'affichage/masquage parfaitement centré verticalement.
- **Rôles :** Choix du profil utilisateur (*Acheteur* vs *Vendeur / Admin*).
- **Connexion Rapide :** Bouton vert **Connexion Rapide via WhatsApp** pour une authentification instantanée sans mot de passe.

---

## 🛍️ 2. Fil d'Annonces (Accueil) & Page de Détails

![Maquette Fil d'Annonces & Détails](/home/prooftag-catis/.gemini/antigravity-ide/brain/91e011d9-c79f-4acb-abd8-54a5604bd6bd/mockup_home_feed_1790766773015.png)

### 🔹 Fil d'Annonces (Page d'Accueil)
- **En-tête Glassmorphism :** Logo officiel DYNZ Services avec barre de filtres par catégories horizontales (*Tout*, *🚗 Auto*, *🏠 Immo*, *🎉 Événements*, *🛠️ Services*).
- **Cartes d'Annonces Riches :**
  - Image de couverture HD.
  - Badge de catégorie coloré.
  - Prix en vert très lisible (en FCFA).
  - Pills de caractéristiques clés (*Ex: Moteur parfait, Terrain plat 216m², Repas inclus*).
  - Bouton d'action directe : **Contacter le vendeur via WhatsApp**.

### 🔹 Page de Détails d'une Annonce
- **Couverture & Badges :** Image héro plein écran avec badge de catégorie.
- **Prix & Commission :** Affichage clair du prix global ou par m²/pers et mention de la commission d'intermédiaire (*Ex: Com. 100 000 FCFA*).
- **Caractéristiques Principales :** Grille de spécifications avec icônes explicatives.
- **Description Rédigée :** Texte détaillé mis en page (sauts de ligne, puces).
- **Fiche du Vendeur :** Profil du propriétaire/agent, localisation et bouton de réservation direct WhatsApp.

---

## 📝 3. Formulaire de Publication Multi-Étapes (Wizard)

![Maquette Formulaire Multi-Étapes](/home/prooftag-catis/.gemini/antigravity-ide/brain/91e011d9-c79f-4acb-abd8-54a5604bd6bd/mockup_add_wizard_1790766828100.png)

### 🔹 Étape 1 : Choix du Type de Bien
- Indicateur de progression à 4 étapes (*1. Catégorie*, *2. Médias*, *3. Général*, *4. Spécifique*).
- Cartes de sélection d'univers cliquables avec effet d'accentuation.

### 🔹 Étape 2 : Galerie Médias Multiple
- Dépôt de photos et vidéos multiples par glisser-déposer.
- Aperçu miniature en grille des visuels téléchargés.

### 🔹 Étape 3 : Caractéristiques Communes
- Titre, Prix, Unité de prix (Prix global, /m², /pers, /jour), Négociabilité, Commission et Numéro WhatsApp de contact.

### 🔹 Étape 4 : Formulaire Conditionnel Spécifique
- **Automobile :** Marque/Modèle, Année, Boîte de vitesse, Volant (*Direct LHD* vs *Converti*), Options (*Idéal Yango/VTC*, *Moteur d'origine*, *Jamais fait le taxi*, *Climatisation*).
- **Immobilier :** Superficie, Statut juridique (*Titré*, *Domaine national*), Accès (*Bord de goudron*), Détails (*Morcelable*, *Terrain plat*).
- **Événements :** Organisateur, Lieu, Date & Heure, Inclusions (*Repas*, *Transport A/R*).
- **Prestation de Service :** Domaine d'expertise, Zone d'intervention, Garanties (*Devis gratuit*, *24/7*).

---

### 🎨 Charte Graphique & Spécifications Techniques

| Élément | Spécification / Valeur |
| :--- | :--- |
| **Couleurs Principales** | Bleu Électrique (`#2563eb`), Violet (`#7c3aed`), Orange (`#ea580c`) |
| **Boutons WhatsApp** | Vert Émeraude (`#16a34a`) |
| **Typographie** | Outfit (Google Fonts) |
| **Architecture** | Single Page Application (SPA) HTML5 / CSS3 / Vanilla JS |
| **Compatibilité** | Mobile App Frame Container & Responsive Web |

---
*Dossier généré automatiquement pour le projet DYNZ Services - 2026.*
