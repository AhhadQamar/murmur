# Releasing

One workflow, `.github/workflows/build.yml`. It lints and tests first, then builds a signed release APK.
Signing needs the secrets from [SIGNING.md](SIGNING.md).

## What each kind of push does

| You do | Version name | Result |
|---|---|---|
| Push to a feature branch | `dev-<sha>` | APK attached to the run (Actions → run → Artifacts) |
| Push / merge to `main` | `nightly-<sha>` | The rolling **nightly** pre-release is replaced with this build |
| Push a tag `vX.Y.Z` | `X.Y.Z` | A stable **release** with the APK and a `.sha256` checksum |
| Actions → Build → *Run workflow* → type a version | that version | Same stable release; the tag is created for you. Only works on `main` |
| Open a pull request | none | Lint, tests and a debug build only. No signing, no APK |

A version with a hyphen (`0.3.0-rc.1`) is published as a pre-release, so it never becomes "Latest".
Versions must look like `1.2.3` or `1.2.3-rc.1`; anything else is rejected before building.

## Making a stable release

Either run the workflow by hand and type the version, or:

```bash
git checkout main && git pull
git tag v0.2.0
git push origin v0.2.0
```

Release notes are generated from the merged commits.

> The `v0.1.0` tag was pushed under the old release workflow, which produced artifacts but no GitHub
> release, so it won't run again. Either release `0.1.1`, or delete and re-push the tag:
> `git push --delete origin v0.1.0 && git tag -d v0.1.0`, then tag again.

## Version numbers

- `versionName` comes from the table above (set through `MURMUR_VERSION_NAME`).
- `versionCode` is the number of commits in the history (`git rev-list --count HEAD`). Android refuses to
  install an update with a lower `versionCode`, so **never rewrite or force-push `main`**.
- Nightly and stable builds use the same signing key and an ever-increasing `versionCode`, so you can go
  from nightly to stable and back to the next nightly without uninstalling.

## Checking a download

```bash
sha256sum -c Murmur-v0.2.0.apk.sha256
```

## If a release job fails halfway

The nightly step deletes the old release before it creates the new one. If that run dies in between, there is
simply no nightly until the next push to `main`. Re-run the failed job to restore it.
