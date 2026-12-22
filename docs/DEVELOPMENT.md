# Development

### Repository layout
| Folder | Content |
| ------ | ------ |
| `mobile/` | The app: Kotlin, Jetpack Compose, CameraX, LiteRT (SSD MobileNet V2 FPNLite) |
| `mobile.old/` | The original thesis app (Java, XML, OpenCV). Read-only reference; it no longer builds |
| `training/` | Notebooks and scripts that export and train the models |
| `landing-page/` | Placeholder for a future website |
| `docs/` | Plans (`plan/`) and experiment reports (`experiment-report/`) |

### Build
Needs Android Studio's JDK (AGP 8.13, compileSdk 36).
```sh
cd mobile
./gradlew assembleDebug testDebugUnitTest
./gradlew connectedDebugAndroidTest   # needs a device or emulator
```
Release builds are signed with the keystore named in `mobile/key.properties` (git-ignored). Without that file `assembleRelease` fails; debug builds are unaffected.
```properties
# a relative storeFile is resolved from mobile/app/
storeFile=/absolute/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```
Never commit the keystore or `key.properties`.
```sh
./gradlew assembleRelease
```

### Release
Bump `versionCode` and `versionName` in `mobile/app/build.gradle.kts`, commit, push `main`, then from the repo root:
```sh
./build-and-release v2.1.1
```
It checks that the tag matches `versionName`, the tree is clean and `HEAD` is on `origin/main`, runs the unit tests, builds the signed APK, asks for confirmation, then pushes the tag and publishes `njawani.apk` to GitHub Releases. The asset name stays the same across versions, so `releases/latest/download/njawani.apk` (the README's download button) always points at the newest APK. Needs the [GitHub CLI](https://cli.github.com/) (`gh auth login`).
