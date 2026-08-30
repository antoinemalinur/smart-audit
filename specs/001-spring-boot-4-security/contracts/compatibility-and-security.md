# Contrat de compatibilité et de sécurité — smart-audit 2.0.0

## Coordonnée publiée

```text
io.github.antoinemalinur:smart-audit:2.0.0
```

## Compatibilité

- Java 17 ou supérieur.
- Spring Boot 4.0.8 et 4.1.1 validés au moment de la release.
- Les versions Spring sont pilotées par le BOM de l'application cliente lorsqu'elle en utilise un.
- Spring Security reste optionnel ; son absence produit un acteur nul sans empêcher le démarrage.
- L'API publique, les deux canaux de publication, la propagation des exceptions et les limites de journalisation sont inchangés par rapport à la ligne 1.x.

## Graphe client

- `spring-boot-autoconfigure`, Spring AOP, AspectJ et SLF4J sont les seules familles runtime requises.
- Les composants Spring Security nécessaires à la résolution d'acteur sont déclarés optionnels.
- Le processeur de métadonnées reste `provided` et optionnel.
- OWASP Dependency-Check et ses dépendances sont des plugins de build et ne doivent jamais apparaître dans la section `dependencies` du POM aplati.

## Gate de sécurité

- Portée : dépendances de compilation/runtime et dépendances optionnelles directes.
- Hors portée client : dépendances de test, dépendances `provided` et plugins Maven.
- Seuil bloquant : CVSS >= 7,0.
- Une erreur de mise à jour ou d'analyse est bloquante.
- Chaque suppression éventuelle doit identifier l'avis, justifier la non-exploitabilité et expirer au plus tard dans 90 jours.
- Les rapports HTML, JSON et SARIF sont produits sous `target/` et ne sont pas inclus dans les artefacts publiés.

## Limite de garantie

Ce contrat atteste le résultat obtenu avec les données d'avis disponibles au moment du contrôle. Il ne garantit ni l'absence de vulnérabilités découvertes ultérieurement ni l'absence de faux positifs dans un scanner tiers configuré différemment.
