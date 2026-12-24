# Signing

Every Murmur APK is signed with one **release key**. Android only installs an update if it is signed with
the same key as the installed version, so this key *is* Murmur's identity.

> **If you lose it, nobody can update: every user has to uninstall and reinstall.** There is no store
> that can reset it for you. Keep two backups (a password manager and an encrypted drive).
>
> The old Shell keystore was committed to git together with its password. It is burned. Never reuse it.

## 1. Create the key (once, on your machine, outside the repo)

```bash
keytool -genkeypair -v \
  -keystore ~/murmur-release.jks \
  -alias release \
  -keyalg RSA -keysize 4096 -validity 10000
```

Use any alias you like; the `MURMUR_KEY_ALIAS` secret just has to match it. A key made earlier
under the name "upload" works the same way, there is nothing to redo.

With the default PKCS12 format the key password equals the keystore password.

## 2. CI secrets

Repository → Settings → Secrets and variables → Actions:

| Secret | Value |
|---|---|
| `MURMUR_KEYSTORE_B64` | `base64 -w0 ~/murmur-release.jks` (macOS: `base64 -i file`) |
| `MURMUR_KEYSTORE_PASSWORD` | keystore password |
| `MURMUR_KEY_ALIAS` | the alias from step 1 |
| `MURMUR_KEY_PASSWORD` | key password (same as the keystore password) |

With the `gh` CLI, `base64 -w0 file | gh secret set MURMUR_KEYSTORE_B64 --repo OWNER/murmur` and
`gh secret set NAME --repo OWNER/murmur` (prompts, hidden) keep values out of your shell history.

Forks and pull requests don't receive these secrets. They still run lint and tests; they just don't build
a signed APK.

## 3. Local release builds (optional)

Create `keystore.properties` in the repo root (gitignored):

```properties
storeFile=/home/you/murmur-release.jks
storePassword=...
keyAlias=release
keyPassword=...
```

Then `./gradlew assembleRelease`. If signing isn't configured, release tasks **fail on purpose** rather
than produce an unsigned or debug-signed APK.

On NixOS the Android Gradle plugin's downloaded `aapt2` usually doesn't run. Let CI build releases.

## 4. Check the fingerprint

CI prints the signing certificate on every release build (the "Verify signature" step). After the first
release, write down the `SHA-256 digest`. It must be identical in every later build. If it ever differs, the
wrong key is in the secrets and updates will not install.
