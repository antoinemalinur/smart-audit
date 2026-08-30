# Feature Specification: Version 2.0.0 compatible Spring Boot 4

**Feature Branch**: `main`

**Created**: 2026-08-30

**Status**: Draft

**Input**: User description: "Créer une version 2.0.0 pour Spring Boot 4 et auditer ses dépendances afin d'éviter qu'elle soit signalée comme vulnérable chez les clients."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Utiliser smart-audit avec Spring Boot 4 (Priority: P1)

En tant que développeur d'une application Spring Boot 4, je peux ajouter smart-audit 2.0.0 et conserver les fonctions d'audit existantes sans conflit de versions ni configuration supplémentaire.

**Why this priority**: La compatibilité Spring Boot 4 est la raison d'être de cette version majeure.

**Independent Test**: Une application cliente minimale peut démarrer, intercepter une méthode annotée, publier les deux événements attendus et restituer les exceptions métier inchangées.

**Acceptance Scenarios**:

1. **Given** une application cliente Spring Boot 4 sans Spring Security, **When** elle ajoute smart-audit 2.0.0 et appelle une méthode annotée, **Then** elle démarre sans conflit de dépendances et produit l'événement d'audit attendu avec un acteur absent.
2. **Given** une application cliente Spring Boot 4 avec Spring Security, **When** une méthode annotée est appelée avec une authentification utilisateur ou cliente, **Then** l'acteur est résolu selon les règles publiques existantes.
3. **Given** une méthode auditée qui lève une exception, **When** elle est appelée depuis une application Spring Boot 4, **Then** l'échec est audité et l'exception originale est relancée inchangée.

---

### User Story 2 - Consommer une dépendance sans alerte connue critique (Priority: P2)

En tant qu'équipe sécurité cliente, je peux analyser la dépendance publiée et constater qu'elle n'introduit aucune vulnérabilité connue de sévérité haute ou critique au moment de sa publication.

**Why this priority**: Une version techniquement compatible reste inutilisable si les politiques de sécurité des clients la bloquent.

**Independent Test**: Le graphe de dépendances livré et optionnel est analysé avec des données de vulnérabilités à jour ; aucune alerte haute ou critique non justifiée ne subsiste et l'outil de contrôle n'apparaît pas dans le graphe client.

**Acceptance Scenarios**:

1. **Given** le candidat de release 2.0.0, **When** le contrôle de vulnérabilités analyse ses dépendances, **Then** la release échoue si une vulnérabilité connue haute ou critique est détectée.
2. **Given** une alerte identifiée comme faux positif ou non exploitable, **When** elle est exceptionnellement supprimée, **Then** la suppression nomme l'avis concerné, expose une justification vérifiable et possède une date d'expiration.
3. **Given** le descripteur publié de smart-audit 2.0.0, **When** un client inspecte son graphe de dépendances, **Then** les outils de build et d'audit de sécurité ne sont pas présents comme dépendances runtime.

---

### User Story 3 - Vérifier la release de façon reproductible (Priority: P3)

En tant que mainteneur, je peux relancer les contrôles de compatibilité et de sécurité avant chaque publication et conserver un rapport exploitable en cas d'alerte client.

**Why this priority**: La preuve de contrôle doit rester reproductible après la migration initiale.

**Independent Test**: Une commande documentée exécute les tests de compatibilité et l'analyse de sécurité, produit un résultat lisible et empêche la publication en cas d'échec bloquant.

**Acceptance Scenarios**:

1. **Given** un environnement de release correctement configuré, **When** le mainteneur lance la validation documentée, **Then** les tests fonctionnels et le contrôle de vulnérabilités sont exécutés avant toute publication.
2. **Given** un contrôle réussi, **When** le mainteneur inspecte les résultats, **Then** il peut identifier les versions réellement analysées et la date des données de vulnérabilités.

### Edge Cases

- Un client impose ses propres versions de la ligne Spring Boot 4 : smart-audit ne doit pas forcer une ancienne ligne Spring dans son application.
- Spring Security est absent, partiellement présent ou présent dans une version gérée par le client : l'auto-configuration doit rester sûre et l'intégration optionnelle ne doit pas imposer Spring Security.
- La base d'avis de sécurité est indisponible ou trop ancienne : la validation de release doit échouer explicitement plutôt que déclarer un succès incomplet.
- Un scanner remonte une vulnérabilité sur une dépendance qui n'est pas livrée au runtime : le graphe publié et le rapport doivent permettre d'établir rapidement la portée réelle.
- Une vulnérabilité est publiée après la release : elle est traitée par une nouvelle analyse et, si nécessaire, par une version corrective ; la 2.0.0 ne peut garantir l'absence de découvertes futures.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: La bibliothèque MUST être publiée sous la version `2.0.0` et déclarer Spring Boot 4 comme ligne de compatibilité.
- **FR-002**: La bibliothèque MUST préserver le comportement public existant de l'annotation, de la publication d'événements, de la résolution d'acteur et de la propagation des exceptions.
- **FR-003**: La bibliothèque MUST fonctionner dans une application Spring Boot 4 avec et sans Spring Security.
- **FR-004**: Le descripteur publié MUST permettre au mécanisme de gestion de dépendances du client Spring Boot 4 de contrôler les versions Spring effectivement utilisées.
- **FR-005**: Les dépendances optionnelles MUST rester optionnelles et ne pas être ajoutées au runtime d'un client qui ne les utilise pas.
- **FR-006**: Une analyse automatisée MUST couvrir toutes les dépendances de compilation, runtime et optionnelles du candidat de release.
- **FR-007**: La validation de release MUST échouer pour toute vulnérabilité connue de sévérité haute ou critique qui n'est pas explicitement traitée.
- **FR-008**: Toute suppression d'alerte MUST identifier précisément l'avis, documenter sa justification et expirer au plus tard 90 jours après sa création.
- **FR-009**: Le contrôle de sécurité et ses propres composants MUST rester des outils de build et ne pas apparaître dans le graphe runtime publié aux clients.
- **FR-010**: Le rapport d'analyse MUST permettre d'identifier les composants et versions analysés ainsi que les alertes détectées ou supprimées.
- **FR-011**: La procédure de validation et de release MUST documenter les commandes, les prérequis, les critères bloquants et la réponse à une alerte.
- **FR-012**: Les métadonnées et la documentation du projet MUST présenter sans ambiguïté la compatibilité 2.x avec Spring Boot 4 et la compatibilité 1.x avec Spring Boot 3.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 % des scénarios d'audit existants passent dans une application cliente utilisant la ligne Spring Boot 4 ciblée.
- **SC-002**: Le candidat 2.0.0 contient zéro vulnérabilité connue haute ou critique non traitée dans son graphe livré ou optionnel à la date de validation.
- **SC-003**: Zéro outil de contrôle de sécurité est exposé comme dépendance runtime aux clients.
- **SC-004**: Une seule procédure documentée permet à un mainteneur de reproduire les contrôles fonctionnels et de sécurité avant publication.
- **SC-005**: Toute alerte de sécurité bloquante fait échouer la validation et empêche la publication dans 100 % des essais de contrôle.
- **SC-006**: Une équipe cliente peut déterminer en moins de 10 minutes si une alerte concerne réellement le graphe runtime publié grâce au rapport et à la documentation.

## Assumptions

- La version 2.0.0 conserve l'API publique et le comportement fonctionnel de la ligne 1.x ; le changement majeur exprime principalement le changement de ligne Spring Boot.
- La compatibilité vise les versions Spring Boot 4 encore supportées au moment de la release, sur Java 17 ou plus récent.
- Le seuil bloquant par défaut est une sévérité CVSS de 7,0 ou plus, correspondant aux niveaux haute et critique.
- L'absence d'alerte est garantie uniquement selon les avis connus et les données disponibles au moment du contrôle ; les faux positifs de scanners tiers et les vulnérabilités futures restent possibles.
- Une publication Maven Central et un déploiement éventuel seront réalisés séparément, après revue humaine des changements et des rapports.
