# Quickstart de validation

## Prérequis

- JDK 21 pour reproduire la CI, avec bytecode produit pour Java 17.
- Maven 3.8.1 ou supérieur.
- Accès à Maven Central et aux sources d'avis NVD.
- Accès au miroir NVD 2.0 de Dependency-Check.

## 1. Tests et artefacts avec la base Spring Boot 4

```bash
mvn clean verify
```

Résultat attendu : tous les tests passent et les JAR principal, sources et Javadoc sont présents dans `target/`.

## 2. Compatibilité avec la ligne Spring Boot 4.1

```bash
mvn -Dspring-boot.version=4.1.1 clean verify
```

Résultat attendu : les mêmes scénarios fonctionnels passent sans modification du code.

## 3. Audit de sécurité sans publication

```bash
mvn -Psecurity-audit clean verify
```

Résultat attendu : le build échoue pour tout finding CVSS >= 7,0 ou si l'analyse ne peut pas être menée. En cas de succès, les rapports `dependency-check-report.html`, `dependency-check-report.json` et `dependency-check-report.sarif` sont disponibles dans `target/`.

## 4. Contrôle du POM client

```bash
mvn process-resources
mvn dependency:tree
```

Inspecter `.flattened-pom.xml` et confirmer les règles du [contrat](contracts/compatibility-and-security.md) : dépendances Spring Boot 4, Spring Security optionnel, processeur de configuration `provided`, aucun composant OWASP dans les dépendances publiées.

## 5. Release

```bash
mvn -Prelease clean deploy
```

Le profil `release` doit exécuter le même gate de sécurité avant la signature et le déploiement. Ce guide ne demande pas d'exécuter réellement la publication pendant le développement.
