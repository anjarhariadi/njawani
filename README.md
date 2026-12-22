# Njawani - Android Object Detection App

[![N|Solid](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)]() [![Build Status](https://travis-ci.org/joemccann/dillinger.svg?branch=master)](https://travis-ci.org/joemccann/dillinger)

_Njawani is an object detection app for learning aksara Jawa, one of traditional script in Indonesia._

### Why build this app?
Javanese script is a traditional script in Indonesia that is used to write on various subjects such as books or notes. Unfortunately, the writing of Javanese script has been increasingly abandoned, one of which is due to modernization. Therefore, learning Javanese script must also follow technological developments. The purpose of this study is to build  Njawani application that aims to introduce Javanese script using the real time object detection feature. 

### Paper
[Repositori Universitas Negeri Malang](https://repository.um.ac.id/272999/)

### Repository layout
| Folder | Content |
| ------ | ------ |
| `mobile/` | The app: Kotlin, Jetpack Compose, CameraX, LiteRT (SSD MobileNet V2 FPNLite) |
| `mobile.old/` | The original thesis app (Java, XML, OpenCV). Read-only reference; it no longer builds |
| `training/` | Colab notebook that exported the model |
| `landing-page/` | Placeholder for a future website |
| `docs/` | Plans (`plan/`) and experiment reports (`experiment-report/`) |

### Development Tools
| Purpose | tool(s) |
| ------ | ------ |
|Train deep learning model|![](https://img.shields.io/badge/TensorFlow-FF6F00?style=for-the-badge&logo=tensorflow&logoColor=white)![](https://img.shields.io/badge/Python-14354C?style=for-the-badge&logo=python&logoColor=white)|
|Design app|![](https://img.shields.io/badge/Figma-F24E1E?style=for-the-badge&logo=figma&logoColor=white)|
|Build app|![](https://img.shields.io/badge/Android_Studio-3DDC84?style=for-the-badge&logo=android-studio&logoColor=white)![](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)|
|Integrate model|LiteRT (TensorFlow Lite) `Interpreter`|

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
It checks that the tag matches `versionName`, the tree is clean and `HEAD` is on `origin/main`, runs the unit tests, builds the signed APK, asks for confirmation, then pushes the tag and publishes `njawani-v2.1.1.apk` to GitHub Releases. Needs the [GitHub CLI](https://cli.github.com/) (`gh auth login`).

### Download App
[👉Get this App from here👈](https://anjarmath.github.io/njawani-app/)

> Wong jawa ojo nganti ilang jawane
