# Plan Détaillé du Rapport de Projet SubWatch

> **Note** : Ce document fournit l'ossature, les données factuelles, les références Git et les points techniques clés pour la rédaction du rapport de projet final. Conformément aux consignes de l'étape 9, il ne constitue pas le texte rédigé du rapport mais sa structure exhaustive et organisée.

---

## I. Introduction et Contexte du Projet

- **1.1 Problématique métier**
  - Prolifération des abonnements numériques (SaaS, streaming vidéo/audio, stockage cloud, abonnements presse, gaming).
  - Difficulté pour les particuliers de suivre les dates d'échéance réelles, les coûts mensuels cumulés et les augmentations de tarif.
  - Piège des périodes d'essai gratuit qui basculent silencieusement en prélèvements automatiques.
- **1.2 Proposition de valeur de SubWatch**
  - Gestionnaire local, 100 % hors-ligne, garantissant la souveraineté totale des données financières.
  - Respect scrupuleux de la confidentialité : aucune permission réseau (`INTERNET`), sauvegarde automatique Android désactivée (`allowBackup="false"`), absence intégrale de logs sensibles.
  - Fiabilité mathématique absolue : zéro approximation à virgule flottante, arithmétique exacte en unités mineures (centimes).
- **1.3 Objectifs pédagogiques et contraintes techniques**
  - Application stricte des standards Android modernes (SDK 26 à 36, Architecture Components, Material Design 3).
  - Développement 100 % Java 17 sans Kotlin ni Compose (XML + ViewBinding).
  - Approche TDD (Test-Driven Development) pour le domaine métier.
  - Workflow de développement structuré par pull requests atomiques validées pas à pas.

---

## II. Architecture Globale et Choix Technologiques

- **2.1 Schéma architectural (MVVM + Repository)**
  - *Vues (UI)* : `Single Activity` (`MainActivity`), Jetpack Navigation (`nav_graph.xml`), Fragments d'écrans (`Dashboard`, `Subscriptions`, `Stats`, `Formulaire`, `Fiche`, `Settings`).
  - *Liaison de vues* : Android ViewBinding (typage fort, suppression de `findViewById`).
  - *Gestion d'état* : `ViewModel` et `LiveData` observant les flux de la base de données Room.
  - *Couche Données* : `SubscriptionRepository` centralisant les accès Room et garantissant l'exécution asynchrone hors du thread principal via un `SingleThreadExecutor`.
- **2.2 Intégration du Design System et Material 3**
  - Source de vérité unique : Maquette Figma officielle (`3AGWKq5YJaOWEkUHlsqJN9`).
  - Typographie : Intégration de la police avec empattement *Gelasio Bold* pour les en-têtes et le branding.
  - Palette DayNight dynamique : Tokens Material 3 (clair : fond crème `#F4F1EA`, vert sapin `#285444` ; sombre : fond foncé `#1F2823`, vert sauge `#A5C8AE`).
  - Composant graphique sur-mesure : `PieChartView` (graphique en anneau / donut Canvas) développé en Java pur sans bibliothèque tierce (décision D1).
- **2.3 Indépendance et intégrité de la couche Domaine**
  - Isolation du package `domain/` de toute dépendance au framework Android (`android.*`).
  - Exécutabilité et testabilité immédiates sous JUnit 4 standard sans émulateur.

---

## III. Conception Métier et Ingénierie Financière

- **3.1 Modélisation temporelle et calcul des échéances (RG1, RG2, RG6, RG11)**
  - Utilisation exclusive de l'API moderne `java.time` (`LocalDate`, `Clock`).
  - Règle de non-chaînage (RG1) : Échéance $n = \text{date d'ancrage} + n \times \text{cycles}$. Aucune dérive cumulative de date.
  - Préservation du jour d'ancrage en fin de mois (RG2) : Gestion exacte des mois de 28, 29, 30 et 31 jours (un abonnement au 31 janvier est dû le 28 février puis le 31 mars).
  - Cycle de vie des essais gratuits (RG6, RG10, D5) : Date de fin strictement postérieure au début ; bascule automatique en facturation récurrente dès expiration.
  - Réactivation sans trou (RG11) : Reprise du cycle d'échéances depuis l'ancrage initial.
- **3.2 Arithmétique financière et précision monétaire (RG3, RG8, D4)**
  - Bannissement absolu des types `float` et `double` pour éliminer les erreurs d'arrondi binaire.
  - Stockage en entiers (`long`/`int`) dans la plus petite unité de la devise (centimes, selon `Currency.getDefaultFractionDigits()`).
  - Règle de conversion en coût mensuel équivalent (D4) :
    - Hebdomadaire : $\text{montant} \times 52 \div 12$
    - Mensuel : $\text{montant}$
    - Trimestriel : $\text{montant} \div 3$
    - Annuel : $\text{montant} \div 12$
  - Les totaux sont sommés sur les valeurs annuelles avant arrondi `HALF_UP` uniquement au moment de l'affichage UI.
- **3.3 Gestion multi-devises sans taux de change (RG4, RG9, D2)**
  - Choix délibéré d'exclure les conversions de devises en version 1 (absence de réseau).
  - Ségrégation stricte des totaux par code ISO 4217 sur le tableau de bord.
  - Statistiques consolidées et graphique en anneau calculés uniquement dans la devise par défaut de l'utilisateur (D2), avec affichage d'un encart d'avertissement listant explicitement les abonnements exclus.

---

## IV. Persistance des Données et Sécurité Locale

- **4.1 Schéma relationnel Room (SQLite)**
  - Entités `Subscription` et `Category` (Section 8.3 du cahier).
  - Contraintes d'intégrité référentielle : clé étrangère `@ForeignKey` avec clause `ON DELETE SET NULL` (RG12).
  - Indexation stratégique : index sur `next_due_date` pour les requêtes de tri et index sur `category_id`.
  - TypeConverters : sérialisation transparente de `LocalDate`, `Instant`, `BillingCycle` et `SubscriptionStatus`.
  - Pré-remplissage des 7 catégories de référence à la création (`AppDatabase`).
- **4.2 Modèle de concurrence et exclusion du thread principal**
  - Utilisation d'un exécuteur mono-thread dédié pour toutes les opérations d'écriture/suppression afin de prévenir tout blocage de l'interface utilisateur.
  - Exposition des lectures sous forme de `LiveData` réactifs pour une mise à jour instantanée des vues.
- **4.3 Sauvegarde et export CSV (F20, D7)**
  - Format RFC 4180 avec gestion des guillemets et échappements des virgules et sauts de ligne.
  - Écriture dans le répertoire de cache interne privé (`getCacheDir()`).
  - Partage sécurisé vers d'autres applications via `androidx.core.content.FileProvider` avec URI temporaire en lecture seule, sans nécessiter de permissions `READ`/`WRITE_EXTERNAL_STORAGE`.

---

## V. Tâches en Arrière-Plan et Système de Rappels

- **5.1 Justification du choix de WorkManager vs AlarmManager (D3, Section 8.4)**
  - Analyse comparative menée lors du spike technique (Étape 4) :
    - Inconvénients d'`AlarmManager` : permission intrusive `SCHEDULE_EXACT_ALARM` révoquée par défaut sur Android 14+, perte des alarmes au redémarrage sans récepteur `BOOT_COMPLETED`.
    - Avantages de `WorkManager` : persistance native des tâches après redémarrage, respect des politiques d'économie d'énergie (Doze Mode), précision suffisante pour des rappels de facturation quotidiens.
- **5.2 Conception de l'ordonnancement**
  - Tâche quotidienne auto-reprogrammée (`OneTimeWorkRequest` avec nom unique `REPLACE`).
  - Reprogrammation immédiate lors de tout changement de paramètre d'heure ou de délai (RG13).
- **5.3 Moteur de sélection des rappels (`ReminderSelector`)**
  - Algorithme pur Java testé unitairement avec injection de temps (`Clock`).
  - Fenêtre glissante $[ \text{today}, \text{today} + N ]$.
  - Prévention rigoureuse des doublons de notification (RG7 via la colonne `last_notified_due`).
  - Personnalisation du message selon le statut (rappel d'échéance classique vs alerte de fin d'essai gratuit F11).

---

## VI. Chronologie du Développement et Historique Git

| Étape | Intitulé & Périmètre | Commit Clé | Date | Éléments Livrés & Décisions |
|:---:|---|:---:|:---:|---|
| **1** | Thème et squelette de navigation | `43f529d` | 01/11/2026 | MainActivity, 3 onglets de navigation, tokens DayNight, typographie Gelasio. |
| **2** | Logique métier de facturation (TDD) | `38208a4` | 01/11/2026 | `BillingCalculator`, `CostCalculator`, suites de tests JUnit (D01-D25, C01-C11). |
| **3** | Couche de données Room | `b6b6b54` | 01/11/2026 | Schéma Room, DAOs, Entités, `AppDatabase` (7 catégories), `SubscriptionRepository`. |
| **4** | Spike notifications (WorkManager) | `570cbce` | 01/11/2026 | Validation du canal, permissions Android 13+, test de rémanence au redémarrage. |
| **5** | Formulaire, Liste et Fiche | `f33e5f4` | 24/11/2026 | Formulaire de saisie/édition, MaterialDatePicker, liste triable, fiche avec dialogue de suppression. |
| **6** | Tableau de bord et rappels | `4e8c6c8` | 28/11/2026 | Cartes de coûts par devise, 5 prochaines échéances, `ReminderWorker`, bandeau d'alerte permission. |
| **7** | Fonctionnalités P2 (Stats, Filtres, CSV) | `2fcfdb7` | 28/11/2026 | Donut chart Canvas, filtres par statut/catégorie, recherche textuelle, export CSV, sélecteur de thème. |
| **8** | Qualité et préparation release | `3d374ca` | 28/11/2026 | Audit exhaustif (`AUDIT.md`), générateur 200 abonnements debug, minification R8 release (`app-release-unsigned.apk`). |
| **9** | Support du rapport | *(en cours)* | 28/11/2026 | Synthèse d'ingénierie et plan détaillé du rapport de projet. |

---

## VII. Assurance Qualité, Tests et Performances

- **7.1 Métriques de tests automatisés**
  - **101 tests unitaires** exécutés via `./gradlew testDebugUnitTest` avec **100 % de réussite** (0 échec).
  - Couverture exhaustive des cas limites du cahier des charges (`docs/billing-cases.md`).
- **7.2 Validation des performances (Cahier §6)**
  - Intégration d'un outil de débogage sous condition `BuildConfig.DEBUG` permettant de générer instantanément 200 abonnements diversifiés.
  - Défilement fluide à 60/120 fps sur `RecyclerView` sans allocation mémoire dans `onBindViewHolder`.
  - Temps de démarrage à froid mesuré sous le seuil des 2 secondes.
- **7.3 Minification et optimisation R8**
  - Configuration de `proguard-rules.pro` préservant les classes Room, WorkManager et Navigation instanciées par réflexion.
  - Activation de `isMinifyEnabled` et `isShrinkResources` en release.
  - Réduction de la taille de l'APK final à **2,82 Mo** (obfusqué et nettoyé des symboles inutiles).

---

## VIII. Bilan, Décisions Critiques et Perspectives

- **8.1 Bilan des décisions d'arbitrage (D1 à D8)**
  - Alignement continu sur les maquettes Figma interactives plutôt que sur des captures statiques.
  - Choix d'un composant Canvas maison plutôt que de lourdes bibliothèques externes pour le graphique circulaire.
  - Décision d'ignorer les alarmes exactes au profit d'un worker quotidien pérenne.
- **8.2 Difficultés rencontrées et solutions apportées**
  - *Gestion du 29 février et des mois courts* : Résolu par des algorithmes d'ancrage fixes avec recalcul dynamique.
  - *Désynchronisation potentielle des devises en stats* : Résolu par l'encart d'alerte pédagogique pour l'utilisateur.
  - *Désactivation R8 des fragments de navigation* : Résolu par l'ajout des règles `-keep` ciblées dans `proguard-rules.pro`.
- **8.3 Perspectives d'évolution (Version 2 et ultérieures)**
  - Catégories personnalisées avec sélection d'icônes et de couleurs (F18).
  - Affichage des échéances dans une vue calendrier mensuelle interactive (F19).
  - Importation et restauration de sauvegarde depuis un fichier CSV (complément de F20).
  - Widget d'écran d'accueil Android (App Widget) résumant les échéances imminentes.
  - Internationalisation multilingue (prise en charge de l'anglais et de l'arabe avec support RTL complet).

---

## IX. Annexes Utiles pour le Rapport

- Référence du dépôt Git : [SubWatch GitHub Repository](https://github.com/rami151/SubWatch)
- Document d'audit détaillé : `docs/AUDIT.md`
- Spécifications et cas de facturation : `docs/billing-cases.md`
- Historique d'avancement : `docs/PROGRESS.md`
- Maquette Figma : [SubWatch Design System](https://www.figma.com/design/3AGWKq5YJaOWEkUHlsqJN9/SubWatch)
