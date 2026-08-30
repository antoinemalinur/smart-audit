# Implementation Plan: Version 2.0.0 compatible Spring Boot 4

**Branch**: `main` | **Date**: 2026-08-30 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-spring-boot-4-security/spec.md`

## Summary

Publier la ligne 2.0.0 sur la base de Spring Boot 4.0.8, vérifier aussi la dernière ligne stable 4.1.1 en CI et préserver l'API publique existante. Ajouter OWASP Dependency-Check 12.2.2 comme outil de build isolé, avec blocage à CVSS 7,0, rapport multi-format, politique de suppression testée et exécution obligatoire dans le profil de release. Ajouter un contrôle planifié afin que les nouvelles vulnérabilités soient détectées après publication.

## Technical Context

**Language/Version**: Java 17 (`--release 17`), builds de validation sur JDK 21

**Primary Dependencies**: Spring Boot 4.0.8 BOM comme base minimale, Spring Framework 7, Spring AOP, AspectJ, SLF4J et Spring Security 7 optionnel ; Spring Boot 4.1.1 comme cible de compatibilité additionnelle

**Storage**: Aucun stockage applicatif ; base locale de vulnérabilités gérée par l'outil de build

**Testing**: JUnit 5, Spring Boot Test, `ApplicationContextRunner`, tests d'intégration Spring et validation du descripteur Maven aplati

**Target Platform**: Bibliothèque Maven Central pour applications Spring Boot 4 sur Java 17+

**Project Type**: Bibliothèque Java Maven monomodule

**Performance Goals**: Aucun changement de performance runtime ; le contrôle de sécurité reste hors du classpath client

**Constraints**: API publique inchangée, Spring Security facultatif, aucune dépendance d'audit publiée au runtime, release bloquée à CVSS >= 7,0 ou si les données de vulnérabilités ne peuvent pas être mises à jour

**Scale/Scope**: Un module, 13 types principaux, 46 tests existants et une matrice de deux lignes Spring Boot 4 stables

## Constitution Check

Le fichier de constitution généré est encore un modèle non ratifié et ne contient aucun principe exécutable. Les règles d'`AGENTS.md` servent donc de garde-fous : bibliothèque autonome, Java 17+, dépendances minimales, intégration Spring Security optionnelle, exceptions métier inchangées et tests de régression obligatoires. Le plan respecte ces contraintes avant et après conception.

## Project Structure

### Documentation (this feature)

```text
specs/001-spring-boot-4-security/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── compatibility-and-security.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
pom.xml
dependency-check-suppressions.xml
AGENTS.md
README.md
RELEASE.md
.github/workflows/
├── ci.yml
├── release.yml
└── security.yml
src/
├── main/
│   ├── java/com/smartaudit/
│   └── resources/META-INF/
└── test/
    └── java/com/smartaudit/
```

**Structure Decision**: Conserver le module Maven unique et l'API actuelle. La migration porte sur la gestion de dépendances, les gates de build, les tests de compatibilité et la documentation ; aucun nouveau module runtime n'est justifié.

## Design Decisions

1. La version par défaut du BOM est Spring Boot 4.0.8, dernière maintenance de la première ligne 4.x au moment du travail. La propriété reste surchargeable afin que la CI teste aussi 4.1.1.
2. OWASP Dependency-Check 12.2.2 est déclaré dans la gestion des plugins puis activé uniquement par les profils `security-audit` et `release`. Il ne peut donc pas apparaître dans le POM runtime du client.
3. Le scan ignore les dépendances de test et `provided`, mais couvre les dépendances directes de compilation/runtime, y compris les intégrations Spring Security optionnelles déclarées par le projet.
4. Le profil `release` exécute le scan avec `failOnError=true` et `failBuildOnCVSS=7.0` avant le déploiement. Le profil `security-audit` permet la même vérification sans signature ni publication.
5. Un fichier de suppressions vide est versionné. Un test impose pour chaque future suppression un identifiant, une justification, une échéance et une durée maximale de 90 jours.
6. Une CI hebdomadaire relance l'audit et conserve les rapports HTML, JSON et SARIF, afin de détecter les avis publiés après une release.

## Constitution Check — Post-design

La conception ne modifie aucun contrat métier et n'ajoute aucun composant au runtime client. Les dépendances restent pilotées par le BOM Spring Boot, Spring Security reste optionnel et les nouveaux contrôles sont limités au build. Aucun écart aux conventions du projet n'est introduit.
