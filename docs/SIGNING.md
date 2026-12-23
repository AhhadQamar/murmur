# Signing

**The old Shell keystore is burned.** Its password was in the repo. Never reuse it.

Murmur uses **Play App Signing**: Google holds the real app-signing key, you keep an
_upload key_. If the upload key is lost or leaked, Google can reset it. Still guard it.

## 1. Create the upload key (once, on your machine, outside the repo)

```bash
keytool -genkeypair -v \
  -keystore ~/murmur-upload.jks \
  -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Back it up (password manager or encrypted drive). Do not put it in the repo or in chat.

## 2. Local release builds

Create `keystore.properties` in the repo root (it is gitignored):

```properties
storeFile=/home/you/murmur-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Then `./gradlew bundleRelease`. If signing is not configured, release tasks **fail on purpose**.

## 3. CI releases

Add four repository secrets (Settings → Secrets and variables → Actions):

| Secret                     | Value                                                      |
| -------------------------- | ---------------------------------------------------------- |
| `MURMUR_KEYSTORE_B64`      | `base64 -w0 ~/murmur-upload.jks` (macOS: `base64 -i file`) |
| `MURMUR_KEYSTORE_PASSWORD` | keystore password                                          |
| `MURMUR_KEY_ALIAS`         | `upload`                                                   |
| `MURMUR_KEY_PASSWORD`      | key password                                               |

Push a tag (`git tag v0.1.0 && git push --tags`) to run `.github/workflows/release.yml`.

## Notes

- APKs signed with the upload key will not update over a Play-installed copy (Play re-signs with
  its own key). Decide how direct/GitHub builds are distributed before shipping both.
- `versionCode` comes from `MURMUR_VERSION_CODE` (CI run number); local builds use 1.
