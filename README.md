# hub

Personal Android apps, built and signed by GitHub Actions, installed outside the Play Store.

## Layout

| Path | What |
|---|---|
| `build-logic/` | Gradle convention plugins shared by every module: `hub.android.application`, `hub.android.library` (SDK levels in `HubSdk.kt`) |
| `libs/notifications/` | Reads notifications of chosen apps (`FilteredNotificationListener`), stores them in SQLite (`NotificationStore`, with a «used» flag), keeps them for a chosen number of days (`NotificationRetention`), checks/requests access (`NotificationAccess`) |
| `libs/ui/` | Shared look: theme `Theme.Hub` (system light/dark, no framework action bar), title style `Hub.Title`, `SystemBars.padContent` for edge-to-edge (Android 15+), `ListSwipe` (horizontal swipe on ListView rows), `UndoBar` («… · Annulla» bar with delayed commit) |
| `libs/update/` | Self-update from the GitHub release: `UpdateButton.bind(activity, button, ReleaseSource(...))` compares the installed versionCode with the release's `build.json`, downloads the APK and opens the system installer (permission «install unknown apps» asked once) |
| `apps/notilog/` | **Notify Hub**: logs Revolut notifications; for a card payment (not the joint account) posts «Registra 14,21 € · Conad?», which opens Financial prefilled (`FinancialLink`); emoji → category associations, retention, export, delete with confirmation, «used» tick. Module and applicationId keep the old name so updates install in place |

No dependencies besides the Android Gradle Plugin and Kotlin: platform APIs only (no AndroidX).

`devtools/fakerevolut` is a local test tool (applicationId `com.revolut.revolut`) that posts notifications with real
Revolut texts, to try Notify Hub on an emulator. It is included only with `-Phub.devtools=true` and never built by CI.

## Add an app

1. Create `apps/<name>/build.gradle.kts` with `plugins { id("hub.android.application") }`, a `namespace` and an
   `applicationId` under `io.github.unusul.hub.<name>`, plus the `libs/` it uses (at least `libs:ui`: manifest
   theme `@style/Theme.Hub`, and `SystemBars.padContent(root)` in each activity).
2. Add `include(":apps:<name>")` to `settings.gradle.kts`.

A reusable piece goes in `libs/<name>/` with `plugins { id("hub.android.library") }`.

## Build

Every push to `master` builds all apps (`gradle assembleRelease`). The APKs are attached to the workflow run and,
when the signing key is configured, published in the pre-release **latest**:
https://github.com/unusul/hub/releases/tag/latest

`versionCode` is the workflow run number, so each build installs over the previous one. The release also carries
`build.json` (`{"build": <run number>}`), read by the apps' «Aggiorna app» button.

## Signing key (once)

All apps are signed with one key, kept by the owner and given to the workflow as repository secrets. Without it the
APKs get a throw-away key and every update requires uninstalling (the app's data is lost).

```powershell
keytool -genkeypair -v -keystore hub-release.jks -alias hub -keyalg RSA -keysize 4096 -validity 10000
```

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("hub-release.jks")) | gh secret set HUB_KEYSTORE_BASE64 -R unusul/hub
```

```powershell
gh secret set HUB_KEYSTORE_PASSWORD -R unusul/hub
```

```powershell
gh secret set HUB_KEY_ALIAS -R unusul/hub -b hub
```

```powershell
gh secret set HUB_KEY_PASSWORD -R unusul/hub
```

Keep `hub-release.jks` and its passwords somewhere safe and outside the repo: losing them means apps can no longer
be updated in place.

## Install on the phone

1. Open the **latest** release from the phone, download the APK, allow installs from the browser when asked.
2. «Registro notifiche» → **Attiva accesso**. On Android 13+ the switch may be greyed out («Impostazione con
   restrizioni»): **Info app** → menu ⋮ → «Consenti impostazioni con restrizioni», then turn the access on.
