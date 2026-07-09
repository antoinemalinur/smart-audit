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

## 1. Pre-flight

```bash
# Make sure the working tree is clean and on main
git status
git checkout main
git pull --ff-only

# Everything builds, tests pass, jar/sources/javadoc produced
mvn clean verify
```

Expected: `BUILD SUCCESS` with 25+ tests passing and these artifacts in
`target/`:

- `smart-audit-<version>.jar`
- `smart-audit-<version>-sources.jar`
- `smart-audit-<version>-javadoc.jar`

## 2. Set the release version

1. Decide the version (semver). First public release: `1.0.0`.
2. Set it in `pom.xml`:
   ```bash
   mvn versions:set -DnewVersion=1.0.0 -DgenerateBackupPoms=false
   ```
3. Commit:
   ```bash
   git add pom.xml
   git commit -m "release: 1.0.0"
   ```

## 3. Sign and publish

```bash
export CENTRAL_USERNAME="<token-username>"
export CENTRAL_PASSWORD="<token-password>"
export MAVEN_GPG_PASSPHRASE="<gpg-passphrase>"

mvn -Prelease clean deploy
```

What this does (because of the `release` profile in `pom.xml`):

1. `maven-source-plugin` attaches the sources jar.
2. `maven-javadoc-plugin` attaches the javadoc jar.
3. `maven-gpg-plugin` signs every artifact (`*.asc`).
4. `central-publishing-maven-plugin` uploads the deployment bundle to
   Central and — because `autoPublish=true` + `waitUntil=published` —
   blocks until Sonatype confirms the release is live on
   <https://repo1.maven.org/maven2/io/github/antoinemalinur/smart-audit/>.

Progress is visible at <https://central.sonatype.com/publishing/deployments>.

## 4. Tag and push

```bash
git tag -a v1.0.0 -m "smart-audit 1.0.0"
git push origin main --tags
```

## 5. Bump to the next SNAPSHOT

```bash
mvn versions:set -DnewVersion=1.1.0-SNAPSHOT -DgenerateBackupPoms=false
git add pom.xml
git commit -m "chore: open 1.1.0-SNAPSHOT"
git push
```

## 6. Verify in a downstream project

```xml
<dependency>
    <groupId>io.github.antoinemalinur</groupId>
    <artifactId>smart-audit</artifactId>
    <version>1.0.0</version>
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
| `MAVEN_GPG_PASSPHRASE`  | The passphrase you set on your GPG key    | `maven-gpg-plugin`                       |
| GPG private key         | `gpg --export-secret-keys <KEY_ID>`       | `maven-gpg-plugin` (must be in keyring)  |

For CI-based releases, add all four of these as encrypted repository
secrets and expose them as environment variables in the release workflow.

## Troubleshooting

- **`401 Unauthorized` from Sonatype**: `CENTRAL_USERNAME` / `CENTRAL_PASSWORD`
  are user-token values generated in the Central UI, not your login.
- **`gpg: signing failed: Inappropriate ioctl for device`**: ensure
  `GPG_TTY=$(tty)` is exported, or run `gpg --list-keys` once to bootstrap
  the agent.
- **Artifact stays in "VALIDATED" state forever on Central**: re-check that
  the POM exposes `name`, `description`, `url`, `licenses`, `developers`,
  `scm` — Central validation rejects bundles missing any of these.
