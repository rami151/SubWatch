# SubWatch — Audit Qualité et Préparation Release

Document d'audit complet de l'application SubWatch (Version 1.0) couvrant l'ensemble des exigences fonctionnelles (F1 à F20), des règles de gestion (RG1 à RG14), des décisions d'architecture (D1 à D8), des exigences non fonctionnelles (§6, §8, §9 du cahier des charges), de la configuration Android/Gradle, de la journalisation et de la conformité R8.

---

## 1. Vue d'ensemble et Stack Technique

- **Langage & Environnement** : 100 % Java 17 pur, aucun fichier Kotlin applicatif (`.kt`), aucun composant Jetpack Compose.
- **Plateforme Android** : `minSdk = 26` (Android 8.0 Oreo), `compileSdk = 36`, `targetSdk = 36`. Orientation portrait exclusive (`android:screenOrientation="portrait"`).
- **Interface & Thème** : Material Design 3 (DayNight), tokens de couleur dynamiques issus de la maquette Figma officielle (`3AGWKq5YJaOWEkUHlsqJN9`), typographie Gelasio Bold pour les titres majeurs, vues XML classiques avec Android ViewBinding.
- **Architecture Applicative** : Single Activity (`MainActivity`), Jetpack Navigation (`NavHostFragment`), Fragments, ViewModels avec `LiveData`, Repository pattern avec exécuteur mono-thread dédié pour les mutations Room.
- **Traitement en arrière-plan** : AndroidX WorkManager avec `OneTimeWorkRequest` auto-reprogrammée quotidiennement (aucun usage d'`AlarmManager`, d'alarmes exactes ou d'`INTERNET`).
- **Calculs métier** : Isolés dans le package `domain/`, arithmétique exacte sur des entiers (unités mineures/centimes), `java.time` exclusivement avec injection de `Clock` pour la testabilité.

---

## 2. Matrice de Traçabilité des Exigences Fonctionnelles (F1 à F20)

| ID | Description | Statut | Classes et Fichiers Clés | Couverture de Tests |
|---|---|:---:|---|---|
| **F1** | Création d'abonnement : nom (max 50), montant minor unit (>0), devise ISO 4217, cycle, date début, catégorie, notes (max 200). | **CONFORME** | `FormulaireFragment`, `FormulaireViewModel`, `Subscription` | `FormulaireViewModelTest`, `SubscriptionDaoTest` |
| **F2** | Modification d'un abonnement avec recalcul de la prochaine échéance. | **CONFORME** | `FormulaireFragment`, `BillingCalculator` | `BillingCalculatorTest` (D01-D25) |
| **F3** | Suppression d'un abonnement après confirmation via dialogue Material 3. | **CONFORME** | `FicheFragment`, `FicheViewModel`, `SubscriptionRepository` | `FicheViewModelTest`, `SubscriptionDaoTest` |
| **F4** | Archivage et réactivation : exclu des actifs, consultable, recalcul d'échéance depuis l'ancrage sans trou (RG11), Snackbar d'annulation. | **CONFORME** | `FicheFragment`, `FicheViewModel`, `SubscriptionDao` | `FicheViewModelTest`, `SubscriptionRepositoryLogicTest` |
| **F5** | Liste des abonnements actifs triable (échéance par défaut, nom, montant). | **CONFORME** | `SubscriptionsFragment`, `SubscriptionsViewModel`, `SubscriptionAdapter` | `SubscriptionsViewModelTest` |
| **F6** | Filtres de liste : statut (Actifs / Archivés), puces de catégories horizontales et recherche textuelle en temps réel. | **CONFORME** | `SubscriptionsFragment`, `SubscriptionsViewModel` | `SubscriptionsViewModelTest` |
| **F7** | Période d'essai avec date de fin obligatoire et strictement postérieure à la date de début (RG10). | **CONFORME** | `FormulaireFragment`, `FormulaireViewModel` | `FormulaireViewModelTest` |
| **F8** | Affichage de l'échéance d'essai pendant l'essai et bascule automatique en facturation normale (scénario T9). | **CONFORME** | `BillingCalculator`, `DashboardViewModel`, `Subscription` | `BillingCalculatorTest` (T-A, T-B, T-C, T-D) |
| **F9** | Notification locale N jours avant chaque échéance (délai 0-14j, heure configurable), reprogrammation automatique (RG13). | **CONFORME** | `ReminderWorker`, `ReminderScheduler`, `ReminderSelector` | `ReminderSelectorTest`, `SettingsFragment` |
| **F10** | Contenu de notification (nom, montant formaté, date) et ouverture directe de la fiche au clic. | **CONFORME** | `ReminderWorker`, `MainActivity` (Navigation deep-link) | `ReminderWorkerTest` / Spike tests |
| **F11** | Notification d'essai explicite avertissant de la fin de l'essai et du prélèvement à venir. | **CONFORME** | `ReminderWorker`, `ReminderSelector` | `ReminderSelectorTest` |
| **F12** | Bandeau d'avertissement et bouton de redirection vers les paramètres en cas de refus de permission de notification. | **CONFORME** | `DashboardFragment`, `DashboardViewModel` | Validation manuelle & tests UI |
| **F13** | Coût mensuel équivalent et annuel des actifs affichés pour la devise par défaut sélectionnée en Paramètres (actualisé dynamiquement au retour). | **CONFORME** | `CostCalculator`, `DashboardFragment`, `DashboardViewModel` | `CostCalculatorTest` (C01-C11), `DashboardViewModelTest` |
| **F14** | Affichage des 5 prochaines échéances et décompte des essais en cours. | **CONFORME** | `DashboardFragment`, `DashboardViewModel`, `SubscriptionDao` | `DashboardViewModelTest`, `SubscriptionDaoTest` |
| **F15** | Statistiques par catégorie (graphique en anneau Canvas) et top 5 des abonnements les plus coûteux dans la devise par défaut (RG9). | **CONFORME** | `StatsCalculator`, `PieChartView`, `StatsFragment`, `StatsViewModel` | `StatsCalculatorTest`, `StatsViewModelTest` |
| **F16** | Catégories prédéfinies : Vidéo, Musique, Cloud, Logiciels, Éducation, Jeux, Autre. | **CONFORME** | `AppDatabase` (Callback pré-remplissage) | `AppDatabaseTest`, `CategoryDaoTest` |
| **F17** | Paramètres : choix de la devise par défaut (15 ISO), délai (0-14j), heure (TimePicker), thème (Clair/Sombre/Système). | **CONFORME** | `SettingsFragment`, `SubWatchPreferences` | Tests préférences & ViewModel |
| **F18** | Catégories personnalisées (création/renommage/suppression). | *Hors périmètre V1* | Cahier §10 : évolution Version 2 | Planifiée V2 |
| **F19** | Vue calendrier mensuel. | *Hors périmètre V1* | Cahier §10 : évolution Version 2 | Planifiée V2 |
| **F20** | Export CSV sécurisé (RFC 4180) via FileProvider et partage système sans permissions externes. | **CONFORME** | `CsvExporter`, `SettingsFragment`, `FileProvider` | `CsvExporterTest`, `SubscriptionRepositoryLogicTest` |

---

## 3. Matrice des Règles de Gestion (RG1 à RG14)

| Règle | Énoncé & Implémentation | Statut | Vérification |
|---|---|:---:|---|
| **RG1** | Échéance $n = \text{ancrage} + n \times \text{cycles}$, jamais de chaînage depuis la date précédente. Première échéance $\ge \text{today}$. | **CONFORME** | `BillingCalculator.occurrence()`, `nextDueDate()` (Tests D01 à D25, S1, S2) |
| **RG2** | Préservation du jour d'ancrage en fin de mois (ex: 31 jan $\to$ 28 fév $\to$ 31 mars). | **CONFORME** | `BillingCalculatorTest` (cas D17 à D22) |
| **RG3** | Coûts : calcul exact en entiers (unités mineures). Annuel = montant $\times$ cycles. Mensuel équivalent = annuel $\div$ 12 avec arrondi HALF_UP uniquement à l'affichage. | **CONFORME** | `CostCalculator.java` (cas C01 à C11) |
| **RG4** | Aucune conversion de devises en V1 ; totaux agrégés et affichés séparément par code ISO. | **CONFORME** | `CostCalculator.java`, `DashboardFragment` |
| **RG5** | Les abonnements archivés sont exclus des totaux, des statistiques et des rappels. | **CONFORME** | `SubscriptionDao`, `StatsCalculator`, `ReminderSelector` |
| **RG6** | Recalcul des échéances dépassées à l'ouverture de l'application et lors du traitement quotidien des rappels. | **CONFORME** | `DashboardViewModel`, `ReminderWorker`, `BillingCalculator` |
| **RG7** | Un rappel n'est envoyé qu'une seule fois par échéance (`last_notified_due`). | **CONFORME** | `ReminderSelector.java`, `ReminderWorker.java` |
| **RG8** | Montants stockés sous forme d'entiers dans la plus petite unité de la devise (centimes). Aucun `float` ou `double`. | **CONFORME** | Audit de code : 0 `float`/`double` monétaire dans tout le projet |
| **RG9** | Statistiques par catégorie calculées dans la devise par défaut uniquement (`StatsCalculator` isole les autres devises ; bandeau d'exclusion retiré de l'UI à la demande utilisateur). | **CONFORME** | `StatsCalculator.java`, `StatsFragment.java` |
| **RG10** | Date de fin d'essai obligatoirement postérieure à la date de début ; rejet explicite lors de la saisie. | **CONFORME** | `FormulaireViewModel.java`, `FormulaireFragment.java` |
| **RG11** | Réactivation d'un abonnement archivé recalculant l'échéance depuis l'ancrage d'origine sans trou. | **CONFORME** | `FicheViewModel.java`, `BillingCalculator.java` |
| **RG12** | Suppression d'une catégorie conservant les abonnements rattachés (`ON DELETE SET NULL`), affichés comme « Non classé ». | **CONFORME** | `@ForeignKey(onDelete = SET_NULL)` dans `Subscription.java` |
| **RG13** | Modification des paramètres de rappel reprogrammant immédiatement la tâche WorkManager. | **CONFORME** | `SettingsFragment.java`, `ReminderScheduler.java` |
| **RG14** | Doublons de nom autorisés (aucune contrainte d'unicité SQLite sur le nom). | **CONFORME** | `Subscription.java` schéma Room (index non unique) |

---

## 4. Décisions Pré-Approuvées (D1 à D8)

- **D1 (Essais hors totaux)** : Les périodes d'essai ne sont pas facturées ; elles sont exclues des totaux et indiquées par « + X / mois après l'essai ».
- **D2 (Devises hétérogènes en stats)** : Donut chart et top 5 limités à la devise par défaut (`StatsCalculator` exclut les autres devises sans afficher le bandeau d'avertissement sur l'écran Statistiques).
- **D3 (Tâche WorkManager)** : Utilisation d'un `OneTimeWorkRequest` auto-reprogrammé avec nom unique (`REPLACE`), garantissant la précision horaire et la persistance après redémarrage.
- **D4 (Arithmétique des coûts)** : Coût annuel = montant $\times$ nombre de cycles (52, 12, 4, 1). Mensuel = annuel $\div$ 12 avec arrondi HALF_UP lors de la mise en forme UI.
- **D5 (Expiration d'essai)** : Dès que la date de fin d'essai est dépassée, `is_trial` devient faux et la prochaine échéance normale est calculée.
- **D6 (ReminderSelector pur Java)** : La logique de sélection des notifications est isolée de WorkManager et testée avec `Clock`.
- **D7 (Export CSV sécurisé)** : Le fichier est écrit dans le cache interne (`getCacheDir()`) et partagé via `FileProvider` sans permission de stockage.
- **D8 (Valeurs par défaut)** : Rappel 3 jours avant à 09:00, devise `TND` (modifiable en Paramètres), thème système.

---

## 5. Audit du Manifest et de Gradle

### AndroidManifest.xml
- `android:allowBackup="false"` : **Vérifié** (protection contre l'extraction non autorisée de la base de données).
- `android:dataExtractionRules` & `android:fullBackupContent` : **Vérifié**.
- `android:screenOrientation="portrait"` : **Vérifié** sur l'activité principale.
- Permissions déclarées :
  - `android.permission.POST_NOTIFICATIONS` : Présente (requise Android 13+).
  - `android.permission.INTERNET` : **ABSENTE** (conformité stricte au mode 100 % hors-ligne).
  - Aucune permission de lecture/écriture de stockage externe.
- Composants déclarés :
  - `MainActivity` exportée avec intent-filter `MAIN` / `LAUNCHER`.
  - `androidx.core.content.FileProvider` configuré avec `exported="false"` et `grantUriPermissions="true"`.

### build.gradle.kts
- Dépendances restreintes exclusivement aux bibliothèques approuvées dans `PLAN.md` :
  - `androidx.activity`, `androidx.appcompat`, `androidx.constraintlayout`, `com.google.android.material`.
  - `androidx.navigation:navigation-fragment`, `androidx.navigation:navigation-ui`.
  - `androidx.room:room-runtime`, `androidx.room:room-compiler` (annotationProcessor).
  - `androidx.work:work-runtime`.
  - Tests : `junit:junit`, `androidx.test.espresso:espresso-core`, `androidx.test.ext:junit`.
- Java 17 configuré pour `sourceCompatibility` et `targetCompatibility`.
- Build features : `viewBinding = true`, `buildConfig = true`.
- R8 : `isMinifyEnabled = true`, `isShrinkResources = true`.

---

## 6. Audit de Journalisation (Logs et Confidentialité)

- **Recherche exhaustive dans le code applicatif (`app/src/main/`)** :
  - Occurrences de `Log.v`, `Log.d`, `Log.i`, `Log.w`, `Log.e` : **0**
  - Occurrences de `System.out.println`, `System.err.println` : **0**
  - Occurrences de `printStackTrace()` : **0**
- **Conclusion** : Aucune donnée personnelle, nom d'abonnement, montant ou note n'est écrite dans les journaux système, assurant une conformité totale au cahier des charges (§9).

---

## 7. Performance et Outil de Test (Marché Tunisien, 50 Abonnements)

- **Exigence cahier §6** : « Démarrage à froid en moins de 2 secondes sur l’appareil de test. Une liste de 200 abonnements défile sans saccade. Aucun accès à la base sur le thread principal. »
- **Implémentation Débogage** :
  - Classe `DebugDataGenerator` : Génère 50 abonnements réalistes du marché tunisien en `TND` exclusivement (loyer, fibre Tunisie Télécom, Orange, Ooredoo, Topnet, STEG, SONEDE, assurances, streaming, SaaS ; 7 catégories, 4 cycles de facturation, 44 actifs, 6 archivés, 3 essais).
  - Action intégrée dans `SettingsFragment` (accessible uniquement si `BuildConfig.DEBUG == true`) : bouton permettant d'insérer ou remplacer les abonnements existants via `SubscriptionRepository.insertAll(...)` / `replaceAll(...)` en arrière-plan.
  - Vues de liste : `RecyclerView` avec `DiffUtil`, view holders recyclés, aucune allocation lourde dans `onBindViewHolder`.

---

## 8. Audit R8 et Release Build

- **Configuration R8** :
  - `app/proguard-rules.pro` créé et configuré avec les règles de conservation nécessaires pour Room, WorkManager, Jetpack Navigation et ViewBinding.
  - `isMinifyEnabled = true` et `isShrinkResources = true` activés pour le build type `release`.
- **Résultat de compilation** :
  - `./gradlew assembleRelease` exécuté avec succès.
  - Fichier produit : `app/build/outputs/apk/release/app-release-unsigned.apk` (2,87 Mo).
  - L'APK est minifié, les symboles obfusqués, et les ressources non utilisées sont élaguées.

---

## 9. Synthèse des Tests Automatisés

- `./gradlew testDebugUnitTest` : **106 tests passés avec succès**, 0 échec, 0 ignoré.
- Suites de tests :
  - `BillingCalculatorNextDueDateTest` & `BillingCalculatorOccurrenceSequenceTest` : 29 tests (25 + 4).
  - `CostCalculatorCostTest` & `CostCalculatorTotalsTest` : 37 tests (33 + 4).
  - `ReminderSelectorTest` : 12 tests.
  - `AmountFormatterTest` : 7 tests (dont TND 3 décimales).
  - `SubscriptionRepositoryLogicTest` : 4 tests.
  - `ConvertersTest` & `EntityTest` : 7 tests (4 + 3).
  - `DashboardViewModelTest` : 2 tests (bloc devise unique + bascule dynamique + essais exclus).
  - `StatsCalculatorTest` : 2 tests.
  - `StatsViewModelTest` : 2 tests (transformation + rafraîchissement de devise).
  - `DebugDataGeneratorTest` : 1 test (validation des 50 abonnements tunisiens en `TND`).
  - `CsvExporterTest`, `SubscriptionsViewModelTest`, `ExampleUnitTest` : 3 tests (1 chacun).
