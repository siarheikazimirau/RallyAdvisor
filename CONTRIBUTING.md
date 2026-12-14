# Contributing to RallyAdvisor

Thanks for your interest. Bug reports, fixes and small improvements are welcome. For a large change, open an issue first so we can agree on the direction before you spend time on it.

## Licence of contributions

RallyAdvisor is licensed under the [GNU Affero General Public License, version 3](LICENSE). By submitting a contribution (a pull request, a patch or code in an issue) you agree to the following. No signature is needed: submitting is the agreement.

1. **You have the right to submit it.** You wrote the contribution, or you have the right to submit it under these terms, and it does not include code from your employer or anyone else that you may not share.
2. **AGPL-3.0.** Your contribution is licensed to everyone under the same AGPL-3.0 terms as the rest of the project.
3. **Additional rights for the maintainer.** You also grant the maintainer of RallyAdvisor (Siarhei Kazimirau) a perpetual, worldwide, non-exclusive, royalty-free, irrevocable licence to use, copy, modify, sublicense and distribute your contribution as part of RallyAdvisor under other licence terms as well. This is needed so the maintainer can publish the app through app stores (such as Google Play and the Apple App Store), whose terms are not compatible with the AGPL for code the maintainer does not own, and on other distribution platforms.
4. **You keep your copyright.** You remain the owner of your contribution. You may use it in other projects under any terms you like.

## Build and test

Needs JDK 17 and the Android SDK (`sdk.dir` in `local.properties`, which is git-ignored). See the [README](README.md) for the full setup, including iOS.

```
./gradlew :shared:testDebugUnitTest      # run after any change in shared/
./gradlew :androidApp:assembleDebug      # debug APK
```

Run instrumented tests (`:androidApp:connectedDebugAndroidTest`) on an **emulator only**. They overwrite the app's saved settings, and installing over a phone you use can destroy its stored data.

## Rules for code changes

- **Branch.** Work on a branch named `feature/<short-name>` or `fix/<short-name>` and open the pull request against `main`. Do not push to `main` directly.
- **Tests first for logic.** Logic in `shared/` gets a unit test, written before the code. Keep the whole suite green.
- **Where code goes.** Platform-free logic and Compose UI belong in `shared/commonMain`. Android-only code (sensors, SharedPreferences, services) belongs in `androidApp`. iOS-only code belongs in `shared/iosMain` or `iosApp`.
- **Strings.** Every user-visible string goes in both the English and the Russian resources. The `StringsParity` test fails when they differ. If you do not speak Russian, say so in the pull request and the maintainer will help with the translation.
- **Versions.** Dependency versions are pinned in `gradle/libs.versions.toml`. Do not change the app version (`versionName` / `versionCode`) in a feature pull request.
- **Small, focused commits** with a clear message saying what changed and why. One topic per pull request.
- **No secrets.** Never commit keystores, passwords, `local.properties`, `local.xcconfig` or any signing material.

## Pull requests

Describe what the change does and why, and say how you tested it. Be exact about where: "unit tests pass" and "tried on an Android emulator" are different from "tried on a phone". Say which one you did. Add screenshots for a UI change, in both languages if text changed.

## Reporting a bug

Open an issue with the app version (Settings screen), your platform and OS version, the steps to reproduce, and what you expected. For Recce problems, mention how the phone was mounted. Do not post precise location traces or other personal data.

## Security issues

Do not open a public issue for a security problem. Contact the maintainer privately through GitHub instead.
