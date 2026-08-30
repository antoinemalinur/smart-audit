# Tasks: Version 2.0.0 compatible Spring Boot 4

**Input**: Design documents from `/specs/001-spring-boot-4-security/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Les tests de compatibilité existants et un nouveau test de politique de suppression sont requis par la spécification.

**Organization**: Les tâches sont regroupées par user story afin de séparer compatibilité runtime, gate de sécurité et reproductibilité de release.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Préparer les versions et le contrat de build communs.

- [X] T001 Déclarer les propriétés de version Spring Boot 4.0.8 et OWASP Dependency-Check 12.2.2 dans `pom.xml`
- [X] T002 [P] Mettre à jour la ligne de stack Spring Boot 4 dans `AGENTS.md`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Établir le POM 2.0.0 et la configuration de plugin réutilisée par l'audit et la release.

- [X] T003 Passer la coordonnée du projet à 2.0.0 et centraliser la configuration OWASP dans `pom.xml`

**Checkpoint**: La base Spring Boot 4 et le plugin de sécurité sont configurables sans modifier le runtime.

---

## Phase 3: User Story 1 - Utiliser smart-audit avec Spring Boot 4 (Priority: P1) 🎯 MVP

**Goal**: Faire fonctionner l'API existante sous les lignes Spring Boot 4 supportées.

**Independent Test**: Les tests unitaires, d'auto-configuration et d'intégration existants passent avec Spring Boot 4.0.8 puis 4.1.1.

### Tests for User Story 1

- [X] T004 [US1] Exécuter les tests existants avec Spring Boot 4.0.8 via `pom.xml`
- [X] T005 [US1] Exécuter les tests existants avec surcharge Spring Boot 4.1.1 via `pom.xml`

### Implementation for User Story 1

- [X] T006 [US1] Adapter uniquement les usages Spring incompatibles révélés par les tests dans `src/main/java/com/smartaudit/` et leurs tests associés
- [X] T007 [US1] Ajouter la matrice Spring Boot 4.0.8/4.1.1 et des artefacts distincts dans `.github/workflows/ci.yml`

**Checkpoint**: La fonctionnalité d'audit existante est validée avec et sans Spring Security sur les deux lignes Boot 4.

---

## Phase 4: User Story 2 - Consommer une dépendance sans alerte connue critique (Priority: P2)

**Goal**: Bloquer la release sur toute vulnérabilité connue haute ou critique du graphe client.

**Independent Test**: Le profil de sécurité analyse les scopes clients, produit trois rapports et échoue à CVSS >= 7,0 ou sur erreur de données.

### Tests for User Story 2

- [X] T008 [US2] Écrire d'abord le test de règles de suppression dans `src/test/java/com/smartaudit/security/DependencyCheckSuppressionPolicyTest.java`

### Implementation for User Story 2

- [X] T009 [US2] Ajouter le registre de suppressions vide et documenté dans `dependency-check-suppressions.xml`
- [X] T010 [US2] Ajouter le profil `security-audit`, le seuil CVSS, les formats de rapport et les scopes analysés dans `pom.xml`
- [X] T011 [US2] Vérifier que le POM aplati garde Spring Security optionnel et n'expose aucun outil OWASP dans `.flattened-pom.xml`

**Checkpoint**: L'audit est reproductible sans ajouter de dépendance runtime au client.

---

## Phase 5: User Story 3 - Vérifier la release de façon reproductible (Priority: P3)

**Goal**: Automatiser l'audit périodique et rendre le gate obligatoire avant publication.

**Independent Test**: Les workflows et la procédure de release invoquent le gate, conservent les rapports même en échec et n'atteignent jamais le déploiement après une alerte bloquante.

### Implementation for User Story 3

- [X] T012 [P] [US3] Ajouter l'audit planifié et l'archivage des rapports dans `.github/workflows/security.yml`
- [X] T013 [US3] Activer le contrôle OWASP dans le profil `release` et utiliser le miroir NVD dans `.github/workflows/release.yml`
- [X] T014 [US3] Documenter prérequis, commandes, seuil, rapports et traitement des alertes dans `RELEASE.md`

**Checkpoint**: Une publication 2.0.0 ne peut pas contourner le gate Maven de sécurité.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Aligner la documentation client et valider l'ensemble.

- [X] T015 [P] Mettre à jour version d'installation, matrice 1.x/2.x et garantie de sécurité bornée dans `README.md`
- [X] T016 Exécuter tous les scénarios de `specs/001-spring-boot-4-security/quickstart.md` accessibles dans l'environnement — validés le 2026-08-30 sous JDK 21 : 47 tests verts avec Boot 4.0.8 puis 4.1.1, audit `security-audit` en succès (données NVD du 2026-08-30, 11 composants analysés, 0 finding), POM aplati conforme au contrat ; l'étape 5 (`deploy`) reste hors périmètre de développement
- [X] T017 Vérifier le diff final, le graphe de dépendances et l'absence de régression ou de fichier utilisateur écrasé dans le dépôt

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: aucune dépendance.
- **Foundational (Phase 2)**: dépend de T001 et bloque les profils Maven.
- **User Story 1 (Phase 3)**: dépend de T003.
- **User Story 2 (Phase 4)**: dépend de T003, mais pas de l'implémentation runtime de US1.
- **User Story 3 (Phase 5)**: dépend de T010 pour réutiliser le gate de sécurité.
- **Polish (Phase 6)**: dépend des trois user stories.

### User Story Dependencies

- **US1**: indépendante après le POM fondamental.
- **US2**: indépendante après le POM fondamental ; fournit le gate consommé par US3.
- **US3**: dépend du profil `security-audit` de US2.

### Parallel Opportunities

- T002 peut avancer indépendamment du POM.
- Après T003, la préparation CI de T007 et le test de politique T008 touchent des fichiers distincts.
- T012 peut être préparée en parallèle de la documentation T014 et T015 après définition du profil de sécurité.

## Parallel Example: User Story 1 and User Story 2

```text
Task: "Ajouter la matrice Spring Boot dans .github/workflows/ci.yml"
Task: "Écrire le test de règles de suppression dans src/test/java/com/smartaudit/security/DependencyCheckSuppressionPolicyTest.java"
```

## Implementation Strategy

### MVP First

1. Configurer la base 2.0.0 / Spring Boot 4.
2. Faire passer les tests existants avec 4.0.8 et 4.1.1.
3. Valider indépendamment la compatibilité fonctionnelle avant d'ajouter le gate de sécurité.

### Incremental Delivery

1. US1 établit la compatibilité client.
2. US2 ajoute le contrôle de vulnérabilités sans changer le runtime.
3. US3 branche ce contrôle sur les workflows de maintenance et de release.
4. La phase finale aligne la documentation et vérifie le POM réellement publié.

## Format Validation

Les 17 tâches utilisent toutes le format checkbox + identifiant, les tâches de user story portent leur label et chaque description nomme un chemin de fichier concret.
