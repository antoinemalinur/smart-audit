# Release checklist

End-to-end instructions to cut a release and publish `smart-audit` to
[Maven Central](https://central.sonatype.com) via the `central-publishing-maven-plugin`.

## 0. One-time setup

Do these once per machine; none of them is in git.

### 0.1 Register a namespace on Sonatype Central

1. Sign in at <https://central.sonatype.com/> with a GitHub account that
   owns (or has access to) the repository referenced by the `groupId`.
2. Verify the `io.github.antoinemalinur` namespace — Sonatype will send a
   one-time code to paste in a public GitHub repository named exactly the
   verification code.
3. In your Central account → **Generate User Token**. Copy the
   `username` and `password` values — they are what Maven will send.

### 0.2 Configure `~/.m2/settings.xml`

Add a `<server>` block referencing the id `central`:

```xml
<settings>
  <servers>
    <server>
      <id>central</id>
      <username>${env.CENTRAL_USERNAME}</username>
      <password>${env.CENTRAL_PASSWORD}</password>
    </server>
  </servers>
</settings>
```

Then export the values when you release:

```bash
export CENTRAL_USERNAME="<token-username-from-sonatype>"
export CENTRAL_PASSWORD="<token-password-from-sonatype>"
```

### 0.3 Create and publish a GPG key

Maven Central requires signed artifacts.

```bash
# 1. Generate a 4096-bit RSA key bound to your published email
gpg --batch --generate-key <<EOF
%no-protection
Key-Type: RSA
Key-Length: 4096
Subkey-Type: RSA
Subkey-Length: 4096
Name-Real: Antoine Malinur
Name-Email: antoine.malinur@gmail.com
Expire-Date: 2y
%commit
EOF

# 2. Publish the public key to the keyservers Sonatype validates against
gpg --keyserver keys.openpgp.org       --send-keys <KEY_ID>
gpg --keyserver keyserver.ubuntu.com   --send-keys <KEY_ID>

# 3. Export passphrase for the release profile
export GPG_TTY=$(tty)
export MAVEN_GPG_PASSPHRASE="<your gpg passphrase, or empty string if you used %no-protection>"
```

The `pom.xml` release profile calls gpg with `--pinentry-mode loopback`,
which picks up `MAVEN_GPG_PASSPHRASE` from the environment.

### 0.4 NVD data source for the security gate

The release profile runs OWASP Dependency-Check before signing or publishing.
It uses Dependency-Check's daily NVD 2.0 data-feed mirror, so no NVD API key is
required and CI is not exposed to the public API rate limit.

## 1. Pre-flight

```bash
# Make sure the working tree is clean and on main
git status
git checkout main
git pull --ff-only

# Everything builds, tests pass, jar/sources/javadoc produced
mvn clean verify

# CVE database is current and no CVSS >= 7.0 finding remains
mvn -Psecurity-audit clean verify
```

Expected: `BUILD SUCCESS` with 47+ tests passing and these artifacts in
`target/`:

- `smart-audit-<version>.jar`
- `smart-audit-<version>-sources.jar`
- `smart-audit-<version>-javadoc.jar`

## 2. Set the release version

1. Decide the version (semver). Spring Boot 4 release: `2.0.0`.
2. Set it in `pom.xml`:
   ```bash
   mvn versions:set -DnewVersion=2.0.0 -DgenerateBackupPoms=false
   ```
3. Commit:
   ```bash
   git add pom.xml
   git commit -m "release: 2.0.0"
   ```

## 3. Push and validate main

```bash
git push origin main
```

Wait for the `CI` matrix and `Security audit` workflows to succeed. Do not
create the release tag while either workflow is red.

## 4. Tag to sign and publish

```bash
git tag -a v2.0.0 -m "smart-audit 2.0.0"
git push origin v2.0.0
```

The tag is the only release trigger. The GitHub Actions workflow:

1. verifies that `v2.0.0` matches the Maven project version;
2. reruns the tests with Spring Boot 4.1.1;
3. attaches the sources and Javadoc JARs;
4. `dependency-check-maven` refreshes advisory data, writes HTML/JSON/SARIF
   reports and stops the build for CVSS >= 7.0 or an analysis error.
5. `maven-gpg-plugin` signs every artifact (`*.asc`);
6. `central-publishing-maven-plugin` uploads the deployment bundle to
   Central and — because `autoPublish=true` + `waitUntil=published` —
   blocks until Sonatype confirms the release is live on
   <https://repo1.maven.org/maven2/io/github/antoinemalinur/smart-audit/>.

Progress is visible at <https://central.sonatype.com/publishing/deployments>.

## 5. Bump to the next SNAPSHOT

```bash
mvn versions:set -DnewVersion=2.1.0-SNAPSHOT -DgenerateBackupPoms=false
git add pom.xml
git commit -m "chore: ouverture de 2.1.0-SNAPSHOT"
git push
```

## 6. Verify in a downstream project

```xml
<dependency>
    <groupId>io.github.antoinemalinur</groupId>
    <artifactId>smart-audit</artifactId>
    <version>2.0.0</version>
</dependency>
```

First `mvn dependency:resolve` after publication should succeed without a
`-SNAPSHOT` repository.

---

## Required secrets (summary)

| Secret                  | Where it comes from                       | Used by                                  |
|-------------------------|-------------------------------------------|------------------------------------------|
| `CENTRAL_USERNAME`      | Sonatype Central → User Token             | `central-publishing-maven-plugin`        |
| `CENTRAL_PASSWORD`      | Sonatype Central → User Token             | `central-publishing-maven-plugin`        |
| `MAVEN_GPG_PRIVATE_KEY` | `gpg --armor --export-secret-keys <KEY_ID>` | `actions/setup-java`                    |
| `MAVEN_GPG_PASSPHRASE`  | The passphrase you set on your GPG key    | `maven-gpg-plugin`                       |

Add these four values as encrypted repository secrets. Dependency-Check does
not require an additional secret because it uses the configured NVD mirror.

## Troubleshooting

- **`401 Unauthorized` from Sonatype**: `CENTRAL_USERNAME` / `CENTRAL_PASSWORD`
  are user-token values generated in the Central UI, not your login.
- **`gpg: signing failed: Inappropriate ioctl for device`**: ensure
  `GPG_TTY=$(tty)` is exported, or run `gpg --list-keys` once to bootstrap
  the agent.
- **NVD mirror update fails**: retry after checking the
  `DependencyCheck_Builder` mirror status; never disable `failOnError` for a
  release. The first database import can take several minutes.
- **A CVSS >= 7.0 finding blocks the release**: upgrade or remove the affected
  dependency. Suppress only a demonstrated false positive in
  `dependency-check-suppressions.xml`, with a component selector, advisory id,
  justification, and an expiry within 90 days.
- **Artifact stays in "VALIDATED" state forever on Central**: re-check that
  the POM exposes `name`, `description`, `url`, `licenses`, `developers`,
  `scm` — Central validation rejects bundles missing any of these.
