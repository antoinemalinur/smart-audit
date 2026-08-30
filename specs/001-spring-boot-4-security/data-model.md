# Data model: contrôle des dépendances

La fonctionnalité ne crée aucune donnée runtime. Les entités ci-dessous décrivent uniquement les artefacts du processus de validation.

## Dependency Component

- `groupId`: groupe Maven du composant.
- `artifactId`: nom de l'artefact.
- `version`: version effectivement résolue pour la cible Spring Boot testée.
- `scope`: `compile`, `runtime`, `provided` ou `test`.
- `optional`: indique si le composant est proposé uniquement lorsqu'une intégration cliente est présente.
- `clientVisible`: indique si le composant apparaît dans le descripteur publié.

Un composant `test`, `provided` ou plugin de build ne doit pas être marqué `clientVisible` comme dépendance runtime.

## Vulnerability Finding

- `identifier`: CVE, GHSA ou identifiant équivalent.
- `component`: composant concerné.
- `severityScore`: score CVSS utilisé par le contrôle.
- `description`: résumé de l'avis.
- `state`: `OPEN`, `REMEDIATED` ou `SUPPRESSED`.
- `evidence`: lien vers l'avis et correspondance de version.

Tout finding `OPEN` avec `severityScore >= 7.0` bloque la release.

## Suppression

- `identifier`: avis ciblé explicitement.
- `justification`: raison vérifiable pour laquelle le finding n'affecte pas le projet.
- `createdAt`: date de création déduite de l'historique du dépôt.
- `expiresAt`: échéance obligatoire, au maximum 90 jours après création.

Une suppression expirée ou devenue inutilisée invalide la validation. Une suppression ne change jamais le composant ; elle change temporairement l'état du finding de `OPEN` à `SUPPRESSED`.

## Security Audit Report

- `generatedAt`: date du scan.
- `dependencySet`: ensemble des composants analysés.
- `findings`: alertes détectées et état final.
- `dataSourceStatus`: état de mise à jour des sources d'avis.
- `formats`: HTML pour lecture humaine, JSON pour traitement et SARIF pour intégration.

Le rapport n'est pas embarqué dans le JAR publié ; il est conservé comme artefact de CI/release.
