# Research: Spring Boot 4 et contrôle de vulnérabilités

## Décision 1 — Base Spring Boot 4.0.8 et matrice 4.1.1

**Decision**: Compiler par défaut avec Spring Boot 4.0.8 et tester également avec Spring Boot 4.1.1.

**Rationale**: 4.0.8 est la dernière maintenance de la première ligne GA Spring Boot 4 et constitue la base la moins récente à supporter. 4.1.1 est la dernière version GA globale au 30 août 2026. Tester les deux bornes actives évite de confondre « compile avec Boot 4 » et « fonctionne sur les lignes Boot 4 supportées ». Spring Boot 4 requiert Java 17, identique au niveau de bytecode actuel du projet.

**Alternatives considered**:

- Compiler uniquement avec 4.1.1 : plus récent, mais ne prouve pas la compatibilité avec les clients encore sur 4.0.x.
- Compiler avec 4.0.0 : base inutilement ancienne qui réintroduit des correctifs manquants et augmente le risque d'alertes de sécurité.
- Utiliser une plage Maven `[4,5)` : résolution non reproductible et mauvaise interaction avec les BOM clients.

**Sources**: [releases Spring Boot](https://github.com/spring-projects/spring-boot/releases), [prérequis système](https://docs.spring.io/spring-boot/system-requirements.html), [guide de migration 4.0](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide).

## Décision 2 — Conserver Java 17 et les API publiques

**Decision**: Conserver `--release 17` et ne modifier aucun type public de smart-audit.

**Rationale**: Spring Boot 4 conserve Java 17 comme minimum. Les API Spring utilisées par l'auto-configuration, l'AOP et les événements sont présentes dans Spring Boot 4 / Spring Framework 7. Les types OAuth2 utilisés pour la résolution d'acteur restent présents dans Spring Security 7.

**Alternatives considered**:

- Passer le bytecode à Java 21 : exclurait inutilement les clients Boot 4 sur Java 17.
- Créer un artefact distinct : complexité sans différence fonctionnelle ni conflit de package démontré.

**Sources**: [API `AutoConfiguration` Boot 4](https://docs.spring.io/spring-boot/4.0/api/java/org/springframework/boot/autoconfigure/AutoConfiguration.html), [API `AopUtils` Framework 7](https://docs.spring.io/spring-framework/docs/7.0.x/javadoc-api/org/springframework/aop/support/AopUtils.html), [API `OAuth2AuthenticatedPrincipal` Security 7](https://docs.spring.io/spring-security/reference/7.0/api/java/org/springframework/security/oauth2/core/OAuth2AuthenticatedPrincipal.html).

## Décision 3 — OWASP Dependency-Check comme gate de release

**Decision**: Utiliser `org.owasp:dependency-check-maven:12.2.2` avec `failBuildOnCVSS=7.0`, `failOnError=true` et des rapports HTML, JSON et SARIF.

**Rationale**: L'outil analyse les dépendances Maven contre des avis publics, s'intègre à la phase `verify` et permet un seuil CVSS bloquant. La version 12.2.2 reste utilisée plutôt que 13.0.0, car cette dernière contient un bug confirmé qui transforme l'absence de clé NVD en clé vide invalide ([issue #8715](https://github.com/dependency-check/DependencyCheck/issues/8715)). Le mode profil évite tout coût réseau dans un build ordinaire tout en rendant le contrôle obligatoire lors d'une release.

L'enrichissement CISA Known Exploited Vulnerabilities est désactivé : son flux public peut refuser certains runners avec un HTTP 403 et ne constitue pas la source des CVE. L'analyse NVD et le seuil CVSS restent obligatoires. Pour éviter les erreurs 429 de l'API publique sans imposer de secret, le build utilise le miroir NVD 2.0 quotidien maintenu par Dependency-Check.

**Alternatives considered**:

- GitHub Dependency Review seul : utile sur les pull requests, mais limité aux diffs et insuffisant pour un contrôle Maven local/release reproductible.
- Un scanner installé globalement : non reproductible pour les mainteneurs et absent du cycle Maven de publication.
- Audit à chaque `mvn verify` : ralentissement important et fragilité liée au téléchargement initial de la NVD, annoncé à vingt minutes ou plus.

**Sources**: [OWASP Dependency-Check](https://github.com/dependency-check/DependencyCheck), [configuration Maven](https://jeremylong.github.io/DependencyCheck/dependency-check-maven/check-mojo.html), [usage et contraintes NVD](https://jeremylong.github.io/DependencyCheck/dependency-check-maven/index.html).

## Décision 4 — Politique de suppressions stricte

**Decision**: N'accepter une suppression que si elle cible un avis, contient une justification non vide et expire dans un délai maximal de 90 jours ; échouer aussi sur toute règle devenue inutilisée.

**Rationale**: Une suppression permanente transformerait le scan en faux sentiment de sécurité. Une échéance force la réévaluation après une mise à jour de dépendance ou de l'avis. Une règle inutilisée signale qu'un correctif est disponible ou que le ciblage n'est plus exact.

**Alternatives considered**:

- Interdire toute suppression : ne permet pas de traiter les faux positifs documentés.
- Autoriser des suppressions sans échéance : risque d'accumulation silencieuse et de masquage durable.

## Décision 5 — Portée de la garantie client

**Decision**: Garantir l'absence de vulnérabilité connue haute ou critique au moment du scan sur le graphe livré et optionnel, sans promettre l'absence de faux positif tiers ou de découverte future.

**Rationale**: Le POM aplati expose des versions exactes, mais le BOM d'une application cliente peut les remplacer. Les scanners n'utilisent pas tous les mêmes bases ni les mêmes règles de portée. Le rapport doit donc documenter les versions réellement analysées et permettre de distinguer dépendances runtime, optionnelles, de test et plugins de build.

**Alternatives considered**:

- Promettre « zéro alerte chez tous les clients » : invérifiable et impossible à maintenir face aux avis futurs.
- Scanner uniquement le JAR produit : manquerait les dépendances externes que Maven résout chez le client.
