# Njawani rewrite plan

Plan for rewriting the Njawani Android app from scratch in `mobile/`. Written so an agent starting a fresh session can pick up the work without the original conversation. Read this whole file before changing code.

Last updated: 2026-12-19. Status: **Phases 0–3 done, Phases 4 and 5 implemented but not yet verified on a device. All owner questions answered (§7).**

---

## 1. Context

### What the app is
Njawani teaches **aksara Jawa** (Javanese script). The user points the camera at everyday objects, an on-device object detector recognizes the object, and the app shows the object's Javanese name **written in aksara Jawa**. The model detects ordinary objects (90 COCO-style classes); it does **not** read Javanese characters.

The original app (`mobile.old/`) was the owner's undergraduate thesis (paper: https://repository.um.ac.id/272999/). The rewrite exists for maintainability and to fix the old app's bugs. It is not published on the Play Store.

### Hard constraints (do not change without asking the owner)
1. **Inference stays on LiteRT (formerly TensorFlow Lite) with the SSD MobileNet v2 model** (specifically the *SSD MobileNet V2 FPNLite* variant, see §3). The thesis is a study of TFLite and SSD MobileNet v2. Do not swap in MediaPipe Tasks, ML Kit, YOLO, EfficientDet or any other model or framework, even where it would be simpler. Retraining, re-exporting or quantizing the **same** SSD MobileNet v2 architecture is allowed (see Phase 7).
2. **Use the LiteRT `Interpreter` API**, the classic TFLite API the thesis is about. The newer `CompiledModel` API is out of scope unless the owner asks.
3. **Android Studio Otter 2 Feature Drop (2025.2.2)** is the owner's IDE and can't be upgraded (another project depends on it). That caps the build at **AGP 8.13.x and compileSdk 36**. Many late-2026 AndroidX releases need AGP 9.1 and compileSdk 37 and **will not build**. See §4 for how to check a version before bumping it.
4. **Never modify `mobile.old/`.** It is the graduation code and stays in the repo as-is, read-only. It no longer builds (its `:sdk` module was deleted, and it uses the shut-down `jcenter()`), and that's fine. Copy assets out of it; never edit it.
5. **Never commit secrets.** The old keystore passwords were leaked publicly and scrubbed from git history on 2026-12-19. Signing config must come from `mobile/key.properties` (git-ignored), never from tracked files. Do not reuse the old keystore (`njawani_key.jks`).

### Repository layout
```
njawani/
├── README.md            # still describes the old app; update in Phase 6
├── .gitignore           # ignores .idea/ everywhere
├── docs/plan/rewrite-plan.md # this file; feature plans also in docs/plan/, experiment reports in docs/experiment-report/
├── landing-page/        # placeholder (.gitkeep) for a future website; out of scope here
├── training/            # copy of the owner's Google Colab notebook that exported the model (see §3)
├── mobile/              # NEW app (Kotlin + Compose); all rewrite work happens here
└── mobile.old/          # OLD thesis app (Java + XML + OpenCV); read-only reference
```

### Environment
- OS: Fedora Linux. Android Studio's bundled JDK: `/home/alphaleonis/Dev/SDK/android-studio/jbr`.
- Building from a shell: `export JAVA_HOME=/home/alphaleonis/Dev/SDK/android-studio/jbr` (an older, broken `JAVA_HOME` may still be set in some shells).
- Build and test: `cd mobile && ./gradlew assembleDebug testDebugUnitTest`
- Instrumented tests need a connected device or emulator: `./gradlew connectedDebugAndroidTest`
- Remote: `git@github.com:anjarhariadi/njawani.git` (public), branch `main`. Ask the owner before pushing.

### Current state of `mobile/` (end of Phase 0)
- Android Studio "Empty Compose Activity" template: one `MainActivity.kt` and the default `ui/theme/`.
- Package / applicationId: **`com.algieba.njawani`** (deliberately changed from the old `com.anjarmath.njawani`).
- minSdk 24, targetSdk/compileSdk 36, Java/JVM target 11.
- Kotlin DSL and version catalog (`mobile/gradle/libs.versions.toml`). Gradle wrapper 8.14.9.
- Builds and passes unit tests as of commit `d1bef8f`.

---

## 2. The old app (feature spec)

Source: `mobile.old/app/src/main/java/com/anjarmath/njawani/`. The UI language is **Indonesian** (some Javanese). Keep it that way.

| Old screen | Does | Strings |
|---|---|---|
| `SplashScreen` | Logo, then goes to home | — |
| `MainActivity` (home) | Greeting, short description, the 3 newest saved photos in a horizontal list (tap to open), "Selengkapnya" opens the gallery, "Mulai Kamera" opens the camera, "Keluar" quits the app | "Sugeng Rawuh!", "Belajar Aksara Jawa Menyenangkan !", "Ketahui Aksara Jawa dari benda di sekitarmu hanya dengan memakai kamera ponsel", "Belum ada gambar", "Selengkapnya", "Mulai Kamera", "Keluar", "Oleh: Anjar Dwi Hariadi" |
| `CameraActivity` | Live camera with a detection box drawn on the frame and the aksara name of the detected object below; a shutter button captures the frame | "Arahkan Kamera ke\n Objek di Sekitarmu", "Tidak ada objek" |
| `PreviewCamera` | Shows the captured photo with the aksara label. "Simpan" saves a screenshot of photo + label to `Pictures/Njawani/`, then opens the gallery. "Hapus" discards it. | "Pratinjau Gambar", "Simpan", "Hapus", "Tersimpan di …", "Gambar tidak tersimpan!" |
| `Galeri` | Grid of every saved image in `Pictures/Njawani/`; tap to open | "Galeri", "Gambar" |
| `PreviewGaleri` | Full-screen view of one saved image | — |

Brand colors (from `mobile.old/app/src/main/res/values/colors.xml`): orange `#FBA260`, dark `#1C1D31`, background `#F8F8F8`, semi-dark `#646464`, red `#EE6C74`.
Fonts: `res/font/nykngayogyan.ttf` (renders aksara Jawa; required), `res/font/outfit.ttf` and `outfit_bold.ttf` (UI font).

### What not to carry over from the old app
These are old bugs or patterns. The rewrite must not reproduce them:
- **Wrong input normalization.** The old app fed pixels in `[0, 1]`, but the model's metadata says mean = std = 127.5, so the model expects **`[-1, 1]`**. This lowered accuracy.
- **Stale label.** When nothing scored above the threshold, the previous label stayed on screen.
- **Label box placement.** It was centred at `right/2` instead of `(left+right)/2`.
- Allocating a new ~1.7 MB input buffer and new bitmaps on every frame, and rotating the frame twice per frame.
- Running inference on the camera callback thread, blocking the preview.
- `android:hardwareAccelerated="false"`, `largeHeap`, `System.exit()` on an exit button, `onRestart(){ finish(); startActivity(getIntent()) }`, every activity `exported="true"`.
- `WRITE_EXTERNAL_STORAGE` and direct `File` paths into `Pictures/` (broken on Android 10+). Use MediaStore.
- Saving a low-resolution preview frame with the box burned in. Use a full-resolution capture.
- Two parallel label files matched by line number.
- OpenCV. It isn't needed at all in the rewrite.

---

## 3. Model facts (verified 2026-12-19 by parsing the .tflite file)

File: `mobile.old/app/src/main/assets/ssd_mobilenet_v2_640.tflite`, 6.0 MB, sha256 `4ab3f5321478cf9292e0516c721b2438b1beaa3cee530ae34def1a6f176a5144`.

**Where it came from:** `training/Convert_TF_Object_Detection_API_model_to_TFLite_640.ipynb`, a copy of the owner's Google Colab notebook. It runs in Colab against the owner's Google Drive folder `MyDrive/Tensorflow API/`. **The checkpoint and `pipeline.config` live only in that Drive folder, not in this repo.**
- Model: **`ssd_mobilenet_v2_fpnlite_640x640_coco17_tpu-8`** from the TF2 Object Detection Model Zoo, **COCO-pretrained and not fine-tuned**. The notebook has no training step; it only evaluates and exports.
- Export: `export_tflite_graph_tf2.py --max_detections=1`, then `TFLiteConverter.from_saved_model` with `Optimize.DEFAULT` and `supported_types=[tf.float16]`, so **weights are float16-quantized** while input and output stay float32. Then the `tflite_support` metadata writer (mean/std 127.5, label file built from `mscoco_label_map.pbtxt`, ids 1–90, `???` for gaps).
- Eval in the notebook (`model_main_tf2.py` on the TF checkpoint, **not** on the .tflite; COCO val2017 sampled 1-in-50, about 100 images): **mAP@[.5:.95] = 0.282, AP50 = 0.416**, AP small/medium/large = 0.002/0.136/0.282.
- The notebook says 640 everywhere, but the exported file's input is 384. The owner remembers changing it in `pipeline.config`, and **that edited config is lost**. It can be rebuilt exactly: the model has **18,414 anchors**, which is the stock FPNLite anchor setup (levels 3–7, 6 anchors per location: (48²+24²+12²+6²+3²)×6) at 384×384, plus 91 score classes (90 + background). So the lost config = the Zoo's stock `pipeline.config` with `image_resizer.fixed_shape_resizer` set to `height: 384, width: 384`. Because the model was never fine-tuned, the Zoo checkpoint is the same weights.

- **The `_640` in the filename is misleading: the real input is `[1, 384, 384, 3]` float32.** In the rewrite, copy it as `ssd_mobilenet_v2_384.tflite` (same bytes), and read the size from `interpreter.getInputTensor(0).shape()` instead of hard-coding it.
- Exported with TF 2.9.1; minimum runtime 1.15.0. It contains `TFLITE_METADATA` (type `ObjectDetector`) and packs an English label file `tflite_label_map.txt` (90 lines) inside the model, since a .tflite with metadata is also a zip.
- **Normalization (from the metadata):** mean 127.5, std 127.5, so input = `(pixel - 127.5) / 127.5`, in RGB order.
- Post-processing is built into the model (`TFLite_Detection_PostProcess`, fast NMS, IoU 0.6, score threshold 0.0, 90 classes).
- **`max_detections = 1` is built in.** The model returns **at most one object per frame**. Showing several objects needs a re-export (Phase 7). Until then, the app shows one detection.
- **Output tensor order (model output index → meaning):**

  | Index | Content | Shape after `allocateTensors` |
  |---|---|---|
  | 0 | scores | `[1, 1]` |
  | 1 | boxes `[ymin, xmin, ymax, xmax]`, normalized 0–1 | `[1, 1, 4]` |
  | 2 | number of detections | `[1]` |
  | 3 | class ids (float, 0-based) | `[1, 1]` |

  The output shapes are dynamic in the file. Read them from `getOutputTensor(i).shape()` after `allocateTensors()`, and size buffers from that rather than from constants.
- Class id `n` → line `n` (0-based) of the label list. The 90 entries include 10 `???` placeholders (unused COCO ids). Class 0 = person ("manungsa", ꦩꦤꦸꦁꦱ).
- The old detection score threshold was **0.38**. Keep it as a named constant.
- Boxes are relative to the model input, which is the whole frame stretched to 384×384. Map back to the frame by normalized coordinates, then to the on-screen preview, accounting for rotation and the preview's crop (see Phase 3).

---

## 4. Target stack

Every version below was checked on 2026-12-19 to need **AGP ≤ 8.13 and compileSdk ≤ 36**.

| Purpose | Library | Version | Notes |
|---|---|---|---|
| Language | Kotlin | 2.5.0 | already set |
| UI | Compose BOM | 2026.06.01 (Compose 1.11.4) | already set; BOM 2026.08.00+ needs AGP 9.1 |
| Core | core-ktx | 1.18.0 | already set; 1.19+ needs AGP 9.1 |
| Lifecycle / ViewModel | lifecycle-runtime-ktx, lifecycle-viewmodel-compose | 2.10.0 | already set (runtime); 2.11+ needs AGP 9.1 |
| Activity | activity-compose | 1.13.1 | already set |
| Navigation | navigation-compose | **2.9.8** | 2.10+ needs AGP 9.1. Use type-safe routes (`@Serializable` objects). |
| Route serialization | kotlinx-serialization-json + plugin `org.jetbrains.kotlin.plugin.serialization` | 1.13.0 / Kotlin version | only needed for type-safe routes |
| Camera | camera-core, camera-camera2, camera-lifecycle, camera-compose | 1.7.0 | `CameraXViewfinder` from camera-compose for the preview |
| Inference | `com.google.ai.edge.litert:litert` | 2.5.0 | Google Maven. Contains `org.tensorflow.lite.Interpreter`. |
| Preprocessing | `com.google.ai.edge.litert:litert-support` | 2.5.0 | `ImageProcessor`, `TensorImage`, `ResizeOp`, `Rot90Op`, `NormalizeOp`, in package **`com.google.ai.edge.litert.support.*`** (the old `org.tensorflow.lite.support.*` package moved) |
| GPU (not used) | `litert-gpu` 2.5.0, `litert-gpu-api` 1.4.2 | | Checked in Phase 2: no `GpuDelegate`/`CompatibilityList` class in 2.5.0. CPU (XNNPACK) only. |
| Images in gallery | `io.coil-kt.coil3:coil-compose` | 3.7.0 | AGP/compileSdk limits not checked yet; check before adding |

**Not used:** OpenCV, MediaPipe, ML Kit, Play Services TFLite, Hilt or any DI, Room, multi-module setup.

**Checking whether a library version works with AGP 8.13** (do this before every version bump): download the AAR from `https://dl.google.com/android/maven2/<group path>/<artifact>/<ver>/<artifact>-<ver>.aar`, then read `META-INF/com/android/build/gradle/aar-metadata.properties`. `minAndroidGradlePluginVersion` must be ≤ 8.13 and `minCompileSdk` ≤ 36. For Kotlin Multiplatform AndroidX artifacts, check the `-android` artifact (for example `navigation-compose-android`). Transitive dependencies matter: lifecycle 2.11 failed only because it pulled in `lifecycle-runtime-compose` 2.11. In the end, `./gradlew assembleDebug` (its `checkDebugAarMetadata` task) is the authority.

---

## 5. Architecture

Single `:app` module, single Activity, Compose navigation, MVVM. Folders are split by role; screens are grouped by feature inside `ui/`. (Layout changed 2026-12-21 at the owner's request; the notes in §6 use the older paths, such as `camera/` and `detection/`.)

```
com.algieba.njawani/
├── MainActivity.kt
├── ui/
│   ├── NjawaniNavHost.kt   # routes and bottom bar
│   ├── theme/              # colors (§2), brand gradient, Outfit typography, aksara FontFamily
│   ├── components/         # shared by several screens: PageHeader, PhotoCard, EmptyImages, StatusBarIcons
│   ├── home/  profile/     # HomeScreen, ProfileScreen
│   ├── camera/             # CameraScreen, CameraViewModel, DetectionOverlay
│   ├── capture/            # CapturePreviewScreen, CaptureRenderer (draws box + label on the photo)
│   ├── gallery/            # GalleryScreen, PhotoScreen, GalleryImages (loads the photos)
│   └── write/              # WriteScreen, WritingCanvas, Pen, WriteViewModel
├── model/                  # plain data: Label, Detection, Box, GalleryImage, Rating, WriteResult
├── data/                   # GalleryRepository (MediaStore load, save, delete), LabelStore, Labels (labels.csv)
├── ml/                     # LiteRT: SsdDetector, ParseDetections, LetterRecognizer
└── scoring/                # writing score: Similarity, Suku, Baselines, Letters, Lines, Rasterizer
```

Rules:
- Screens draw, ViewModels hold state and actions, and `data`, `ml` and `scoring` do the work.
- `model`, `data`, `ml` and `scoring` never import from `ui`. `scoring` may use `ml`, not the other way round.
- A composable used by one feature stays in that feature's folder; `ui/components/` is for shared ones.
- No `utils` folder, DI framework, use-case classes, repository interfaces or extra modules.

**Not done yet:** loading, saving and deleting photos still happen in composables (`GalleryImages`, `CapturePreviewScreen`, `PhotoScreen`), and `WriteViewModel` writes the debug recordings itself. Moving photo work into ViewModels is the next step.

Assets (`mobile/app/src/main/assets/`):
- `ssd_mobilenet_v2_384.tflite`, the old model copied unchanged (§3).
- `labels.csv` with header `id,latin,aksara` and 90 rows, generated from `mobile.old/.../assets/labelmap.txt` + `labelaksara.txt` (row `n` of each file → `id = n`). Keep the `???` rows so ids stay aligned. Watch for commas inside names: quote the field or use a tab separator (`labels.tsv`).

---

## 6. Phases

Each phase ends with a build plus the tests named in it, and one commit (or a few small ones). Commit messages follow the existing style: `chore: …`, `build(mobile): …`, `feat(mobile): …`, `fix(mobile): …`.

### Phase 0: Repository reset ✅ (done 2026-12-19)
- Old app moved to `mobile.old/`, vendored OpenCV `sdk/` deleted, new template in `mobile/`.
- History rewritten: `sdk/` removed from every commit, keystore passwords replaced with `System.getenv(...)` in every commit, force-pushed. Repo shrank from 295 MB to 54 MB.
- Dependencies bumped to the newest versions that work with AGP 8.13. `.idea/` is ignored.

### Phase 1: Assets, labels, theme ✅ (done 2026-12-19; aksara rendering confirmed on device in Phase 3)
- [x] Copy the model as `ssd_mobilenet_v2_384.tflite`. Add `androidResources { noCompress += "tflite" }` so the model can be memory-mapped.
- [x] Generate `labels.csv`/`.tsv` (§5) with a one-off script. Don't commit the script unless it's reusable.
- [x] `Labels.kt` loader, plus a **unit test**: 90 rows, ids 0..89 in order, row 0 = `manungsa`/`ꦩꦤꦸꦁꦱ`, `???` rows present.
- [x] Copy the fonts (`nykngayogyan.ttf`, `outfit.ttf`, `outfit_bold.ttf`) to `res/font/`. Set up `NjawaniTheme` with the brand colors and Outfit; expose `AksaraFontFamily`.
- [x] App name "Njawani". Copy the old launcher icon (`mobile.old/.../res/mipmap-*`, `drawable/ic_launcher_foreground.xml`, `drawable-v24/ic_launcher_background.xml`).
- **Done when:** the app builds and shows a themed placeholder screen with some aksara text rendered correctly.
- Notes: `labels.csv` is plain CSV (no field contains a comma). The theme is light-only with dynamic color off (the old app had no dark design). The old `mipmap-*/ic_launcher_foreground.png` files were not copied: nothing references them.

### Phase 2: Detector core (thesis-critical) ✅ (done 2026-12-19)
- [x] `SsdDetector(context, modelAsset = "ssd_mobilenet_v2_384.tflite", labels)`:
  - Load with `FileUtil.loadMappedFile` and create `Interpreter(model, Interpreter.Options().setNumThreads(4))`. (Changed to 2 threads in Phase 3; see the benchmark there.)
  - Read the input size from `getInputTensor(0).shape()[1]`.
  - `ImageProcessor`: `Rot90Op(-rotationDegrees / 90)` → `ResizeOp(size, size, BILINEAR)` → `NormalizeOp(127.5f, 127.5f)`. Note: ResizeOp stretches without cropping, matching the training/export and the old app.
  - After `allocateTensors()`, size output buffers from `getOutputTensor(i).shape()` **once**, and reuse them every frame.
  - `runForMultipleInputsOutputs(arrayOf(input.buffer), mapOf(0 to scores, 1 to boxes, 2 to count, 3 to classes))`.
  - Return `Detection?` (or a list, so a re-exported model with `max_detections > 1` works without code changes). Drop results below `SCORE_THRESHOLD = 0.38f` and `???` labels.
  - Measure the time of each `run` and expose it (log it, and optionally show it in debug builds). The thesis can use these numbers.
  - `close()` releases the interpreter. The ViewModel calls it in `onCleared()`.
- [x] ~~Optional GPU~~ skipped: `litert-gpu` 2.5.0 contains no `GpuDelegate` or `CompatibilityList` class (only `litert-gpu-api` 1.4.2's `GpuDelegateFactory` interface), so there is no simple delegate to add. CPU/XNNPACK only. Original item: check whether a GPU delegate is available in LiteRT 2.5.0 (`CompatibilityList().isDelegateSupportedOnThisDevice`); if so, add a delegate with CPU fallback. If it isn't simple, skip it and note why in this file.
- [x] Keep output parsing (thresholding, label lookup, mapping a normalized box to view coordinates) in plain functions with **no Android dependencies**, and **unit-test** them.
- [x] **Instrumented test** on a device: run the detector on a bundled test photo containing a person (put it in `androidTest/assets/`; use an image you have rights to) and assert top label `manungsa` with score > 0.38.
- **Done when:** both tests pass. It also confirms the normalization fix works on real data.
- Notes (2026-12-19):
  - Code: `detection/Detection.kt` (`Box`, `Detection`, `SCORE_THRESHOLD`, `parseDetections`, `Box.toView` for FILL_CENTER), `detection/SsdDetector.kt`. Unit tests: `DetectionTest`. Instrumented: `androidTest/.../SsdDetectorTest` (top label, box against the host reference, and a 90° sensor-rotation case).
  - `Box` is a plain data class instead of `RectF`, so parsing and mapping stay testable without Android.
  - The processor resizes before `Rot90Op` (the output is square, so the result is the same and it is cheaper).
  - LiteRT 2.5.0 AARs (`litert`, `litert-support`, `litert-support-api`, `litert-gpu`) have no `aar-metadata.properties`, so no AGP/compileSdk limit. Native libs ship for arm64-v8a, armeabi-v7a and x86_64 only (no 32-bit x86 emulators).
  - Test photo `androidTest/assets/person.jpg`: "Man walking down Rue Coquerez, Lille, 2026" by DimiTalen, CC0, Wikimedia Commons, scaled to 480x720.
  - **Host check** with Python `ai-edge-litert` (Python 3.12 venv, PIL bilinear resize): output order confirmed (0 scores, 1 boxes, 2 count, 3 classes). On the test photo, [-1, 1] input gives class 0, score 0.727, box l .385 t .610 r .476 b .802; the old [0, 1] input gives 0.705 with almost the same box, so this photo shows the normalization fix only slightly.
  - `connectedDebugAndroidTest` passed on a Samsung SM-A566B (Android 17), including the rotation case. Logged inference there: 110.6 ms and 99.9 ms (two cold single runs, 4 CPU threads; not a benchmark). Expect roughly 10 detections/s in Phase 3, so analysis must stay off the preview path.
  - No emulator system image is installed on the dev machine; instrumented tests run on the phone.


### Phase 3: Camera screen ✅ (done 2026-12-19)
- [x] Camera permission through `rememberLauncherForActivityResult(RequestPermission())`. Show an explanation with a retry when it's denied. Don't block `onCreate`.
- [x] CameraX use cases bound to the lifecycle: `Preview` (shown with `CameraXViewfinder`), `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`, `OUTPUT_IMAGE_FORMAT_RGBA_8888`), and `ImageCapture`. Use the **same aspect ratio (4:3)** for all three through `ResolutionSelector`, so analysis coordinates line up with the preview.
- [x] The analyzer runs on a single background executor: `imageProxy.toBitmap()` → detector (with `imageProxy.imageInfo.rotationDegrees`) → `StateFlow<Detection?>`. Always `imageProxy.close()`. **Emit `null` when nothing passes the threshold** (fixes the stale-label bug).
- [x] `DetectionOverlay`: a Canvas over the viewfinder. Map the normalized box through the viewfinder's scale/crop transform. Draw the box, and draw the aksara label centred at `(left+right)/2` above the box with the aksara font.
- [x] Bottom bar: the aksara name (and the Latin name smaller), or "Tidak ada objek"; plus the hint "Arahkan Kamera ke Objek di Sekitarmu" and the shutter button.
- **Done when:** on a real device the preview stays smooth while detection updates. The box sits on the object in portrait and in landscape. The label clears when the object leaves the frame.
- Notes (2026-12-19):
  - Code: `camera/CameraViewModel.kt` (use cases, analyzer, `StateFlow<FrameResult?>` = detection + upright frame size, `bindToCamera` suspends until cancelled), `camera/CameraScreen.kt` (permission flow, layout), `camera/DetectionOverlay.kt`. `MainActivity` shows `CameraScreen` directly; navigation and home come in Phase 5.
  - Added `camera-camera2`/`camera-lifecycle`/`camera-compose` 1.7.0 (min AGP 8.9.1, compileSdk 36; transitive `viewfinder-compose` 1.7.0 min AGP 8.1.1) and `lifecycle-runtime-compose`/`lifecycle-viewmodel-compose` 2.10.0 (min AGP 8.6.0, compileSdk 35).
  - `CameraXViewfinder` defaults to `ContentScale.Crop` + `Alignment.Center` = FILL_CENTER, which is what `Box.toView` maps to.
  - Analysis uses a 640×480 target (`ResolutionStrategy`); preview and capture only fix 4:3. Use-case `targetRotation` is set from the display rotation on every bind, since the ViewModel outlives rotation.
  - The detector is created lazily on the analysis thread and closed there in `onCleared()`, after any in-flight frame.
  - Permission: denied → rationale + "Izinkan Kamera"; if the system won't ask again, the button opens app settings; the grant is re-checked on resume.
  - Layout follows the old `activity_camera.xml` (title on top, camera, name at the bottom, shutter at the end) using the default M3 `Scaffold` layout: `CenterAlignedTopAppBar` in primary orange with "Arahkan Kamera" in aksara Jawa (`camera_hint_aksara`, written by the owner; auto-sized up to 24 sp, one line) and its Latin text as a subtitle (M3 1.4.0's subtitle top bar is `internal`, so it's a two-`Text` title), a `BottomAppBar` (fixed 80 dp, `surfaceContainer`) with the aksara (26 sp) + Latin name, and a default `FloatingActionButton` (primaryContainer) at `FabPosition.End`, just above the bar. Icon: Material `photo_camera` vector copied from the old app (`res/drawable/ic_camera.xml`); `material-icons-core` has no camera icon and `material-icons-extended` is frozen and huge. The theme gained `primaryContainer`/`onPrimaryContainer` and the `surfaceContainer*` roles (warm neutrals) so default M3 parts stay on-brand instead of falling back to baseline purple. Box and label tag use the old red (`Red`, #EE6C74). Landscape has too little height for two bars: title, name and FAB go in a 280 dp `surfaceContainer` side panel, with dark status-bar icons. The viewfinder is clipped so boxes don't draw over the bars.
  - The shutter is shown but disabled until Phase 4. `ImageCapture` is already bound.
  - Checked on the SM-A566B: boxes line up in portrait, landscape 90° and 270°; steady-state inference 90–110 ms (≈9 detections/s). One of three landscape switches showed a black preview for a few seconds in a screenshot, then recovered; not reproduced since.
  - **Benchmark (2026-12-19, SM-A566B, USB-charging, phone still on the desk aimed at one object, 10 s warm-up, 3 min cool-down between runs):**

    | Run | Inference median | Detections/s | Battery temp |
    |---|---|---|---|
    | 2 threads, 1 min | 105.8 ms | 8.4 | 35.9 → 36.0 °C |
    | 4 threads, 1 min | 111.1 ms | 8.1 | 35.2 → 35.4 °C |
    | 6 threads, 1 min | 105.8 ms | 8.4 | 35.9 → 36.0 °C |
    | 4 threads, 5 min | 114.7 ms | 7.9 | 35.9 → 36.3 °C |

    - Thread count makes no difference, so `SsdDetector` now uses **2 threads** (same speed, less CPU). The cost is mostly single-threaded; likely the `TFLite_Detection_PostProcess` op (18,414 anchors × 91 classes) or ops not running on XNNPACK. Not confirmed: profile per op with `benchmark_model --enable_op_profiling` (Phase 7) before choosing an optimization. If post-processing dominates, int8 will help less than expected.
    - Sustained: inference levels off after ~2 min at ~9 % slower (106 → 115 ms) and stays flat; thermal status reached 1 (light). No analysis throttling needed.
    - Per frame, only ~12–14 ms is outside inference (toBitmap, preprocessing, parsing), so reusing the bitmap is not worth it.
    - UI: Compose redraws only on detection updates (~8/s); 90th-percentile frame time 16–22 ms. The preview is a separate surface and unaffected.

### Phase 4: Capture and save (code done 2026-12-19; device check pending)
- Notes: `camera/CameraViewModel.capture()` takes the photo (callback off the main thread), rotates it upright and draws box + label with `capture/CaptureRenderer.kt` (android `Canvas`, `nykngayogyan` typeface; normalized box maps straight onto the photo). The result is held in `captured` (survives rotation). `capture/CapturePreviewScreen.kt` shows it (Simpan / Hapus / back = Hapus); `capture/GallerySaver.kt` writes to `Pictures/Njawani` (RELATIVE_PATH on 29+, `DATA` path on 24–28). `WRITE_EXTERNAL_STORAGE` is declared with `maxSdkVersion=28` and requested at runtime on those versions. `MainActivity` swaps camera/preview on `captured` (no nav yet).
- **Deviations:** capture is capped at ~5 MP (2560×1920) rather than the sensor maximum, because a 50 MP Bitmap is ~200 MB. After Simpan the app returns to the camera (with the toast), since the gallery arrives in Phase 5. No unit test: the new code is all Android drawing/MediaStore. Verify by hand.
- Still to check: saved image appears in Photos/Files under Njawani on API 29+ and on a ≤28 emulator; box lines up on the photo in portrait and landscape.
- [ ] Shutter: `ImageCapture.takePicture` to an in-memory or cache file at full resolution, recording the current `Detection` (label) with it.
- [ ] `CapturePreviewScreen`: the photo with the detection **box drawn on it** and the aksara label (owner's decision, §7). "Simpan" draws photo + box + label into one bitmap (Android `Canvas` with the aksara `Typeface`; map the normalized box onto the full-resolution photo, not the preview) and inserts it through **MediaStore** into `Pictures/Njawani` (`RELATIVE_PATH` on API 29+). Then show "Tersimpan di Galeri" and go to the gallery. "Hapus" deletes the temp file and goes back.
- [ ] API 24–28: MediaStore insert into `Pictures` needs `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"`. Declare it only up to 28.
- **Done when:** the saved image appears in the system Photos/Files app under Njawani, on API 29+ and on a ≤28 emulator.

### Phase 5: Home and gallery (code done 2026-12-19; device check pending)
- Notes: `NjawaniNavHost.kt` (type-safe routes Home, Camera, Gallery, Photo(uri)); `CameraViewModel` is now scoped to the Camera destination and the capture preview is shown inside it. After Simpan the app goes to the gallery with Home underneath. `gallery/GalleryRepository.kt` (MediaStore query by `RELATIVE_PATH`, `deleteImage` with the API 29/30+ confirmation paths), `rememberGalleryImages()` reloads on every resume, `GalleryScreen`, `PhotoScreen` (confirmed delete), `home/HomeScreen`.
- **Coil is 3.5.0, not 3.7.0**: 3.6.x and 3.7.0 need compileSdk 37 (checked from the AARs); 3.5.0 needs 36. Added navigation-compose 2.9.8 (min AGP 8.6.0, compileSdk 35), kotlinx-serialization-json 1.13.0 and the serialization plugin.
- `READ_MEDIA_IMAGES` is not requested: the app only reads its own images. `READ_EXTERNAL_STORAGE` is declared up to API 28 only. Consequence to check on a device: after a reinstall on API 29–32 the old images won't show in the gallery.
- Splash: nothing added. Android 12+ shows the launcher icon by default; Android 11 and older show the plain themed window (no `core-splashscreen`).
- UI redesign (2026-12-19): orange→red `BrandGradient`, wave `WaveHeader` with a faint hanacaraka watermark (`ui/Components.kt`), overlapping white card + `GradientButton` on Home, rounded shadowed tiles in Gallery, dark (`Dark`) Photo and capture-preview screens with white status-bar icons. Needs `material-icons-core` (explicit dependency; not transitive any more). Checked by screenshot on the SM-A566B: home, gallery, photo, capture preview; capture → preview works.
- Home redesign (2026-12-19, from `perbaikan_ui_home.jpeg`; built, not checked on a device): hero card, photo cards with name/aksara/transliteration, M3 `NavigationBar` (Home, Galeri, Profil) in `NjawaniNavHost`, minimal `ProfileScreen` (about + credit). The detected label (`latin|aksara`, `formatDescription`/`parseDescription` in `gallery/GalleryImage.kt`, unit-tested) is kept in app SharedPreferences keyed by the MediaStore id (`gallery/LabelStore.kt`), because MediaStore drops custom metadata on recent Android: `DESCRIPTION`, `TITLE`, `AUTHOR`, `COMPOSER` were all ignored on the SM-A566B (Android 17), checked with an instrumented probe. `loadGalleryImages` returns `GalleryImage(uri, latin, aksara)`; cards show aksara + Latin. Known limits: labels are lost if app data is cleared or the app is reinstalled, images saved earlier show no text, and entries of images deleted through the system confirmation (API 29+ reinstall case) stay as stale ids. EXIF in the JPEG would fix the first limit. The greeting is a sticky top bar (shadow once scrolled) with a hand-drawn mega mendung vector (`res/drawable/ic_mega_mendung.xml`), not the mockup artwork.
- Not yet verified: save → gallery on API ≤ 28, and the delete confirmation paths (reinstall case).
- [ ] `GalleryRepository`: query MediaStore for images in `Pictures/Njawani`, newest first. On API 33+ the app sees its own inserted images without `READ_MEDIA_IMAGES`; check this on a device, and request `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` (maxSdk 32) only if needed.
- [ ] `HomeScreen`: greeting texts (§2), the 3 newest images in a `LazyRow` (with the "Belum ada gambar" empty state), "Selengkapnya" → gallery, "Mulai Kamera" → camera. **No exit button**: back closes the app.
- [ ] `GalleryScreen`: `LazyVerticalGrid` with Coil thumbnails. Tap → `PhotoScreen` (full-screen view). The list refreshes on return because it reads from MediaStore, not by restarting activities.
- [ ] **Delete** (owner's decision, §7): a "Hapus" action on `PhotoScreen` with a confirmation dialog. `contentResolver.delete` works for images the app inserted. After a reinstall the app no longer owns them: on API 30+ use `MediaStore.createDeleteRequest` (system confirmation), and on API 29 catch `RecoverableSecurityException` and launch its intent.
- [ ] Splash: use the Android 12+ system splash with the app icon. No dedicated splash screen or timer.
- **Done when:** the full flow works: home → camera → capture → save → gallery → photo → back to home showing the new image.

### Phase 6: Release readiness (code done 2026-12-19; signed build not tried on a device)
- Notes: signing reads `storeFile`, `storePassword`, `keyAlias` and `keyPassword` from `mobile/key.properties`; without it, `assembleRelease` fails at `packageRelease` (missing `storeFile`, checked 2026-12-21) and debug is unaffected. `.gitignore` now ignores `*.jks`/`*.keystore`. Release has `isMinifyEnabled` + `isShrinkResources`; LiteRT itself ships consumer rules. **R8 breaks litert-support's `ColorSpaceType` enum** (`RGB.getNormalizedShape()` throws `UnsupportedOperationException`), so the first minified build showed no detections; `proguard-rules.pro` now keeps `...support.image.ColorSpaceType**` (keeping all of `litert.support.**` fails R8 on missing GPU classes). Checked on the SM-A566B with a throwaway-signed copy: inference runs at ~110 ms. R8 also prints a "kotlin metadata" warning (Kotlin 2.5 newer than R8 in AGP 8.13); the build still succeeds. The manifest already had only the launcher activity exported and no `hardwareAccelerated`/`largeHeap`. **Not done:** a real keystore (owner must generate one), and the owner's real signed APK was not retested after the fix.
- [ ] Release signing: read the keystore path and passwords from `mobile/key.properties` (git-ignored). Generate a **new** keystore, never the old one. A missing config must not break debug builds.
- [ ] `isMinifyEnabled = true` for release. Add keep rules if LiteRT needs them (check that the release build still detects).
- [ ] Only the launcher activity is `exported`. No `hardwareAccelerated="false"`, no `largeHeap`.
- [ ] Update the root `README.md`: new stack, repo layout (`mobile/`, `mobile.old/`, `landing-page/`), build instructions. Keep the paper link and the thesis credit.
- **Done when:** `./gradlew assembleRelease` produces a signed, minified APK that works on a device.

### Phase 7: Thesis extras (optional; ask the owner first)
These keep SSD MobileNet V2 FPNLite and are allowed under constraint 1. The pipeline is `training/Convert_TF_Object_Detection_API_model_to_TFLite_640.ipynb`, run in **Google Colab** by the owner (it needs their Drive folder, §3). An agent can edit the notebook in the repo; the owner runs it and drops the new `.tflite` into `mobile/app/src/main/assets/`.
- **Step 0: rebuild the lost config and reproduce the current model.**
  1. Download `http://download.tensorflow.org/models/object_detection/tf2/20200711/ssd_mobilenet_v2_fpnlite_640x640_coco17_tpu-8.tar.gz` (the 320 download is commented out in cell 16; the 640 one is the right one).
  2. In its `pipeline.config`, set `model.ssd.image_resizer.fixed_shape_resizer { height: 384 width: 384 }`. Change nothing else. Commit the edited config to `training/` this time, so it can't be lost again.
  3. Re-run the export exactly as before (`--max_detections=1`, float16 weights, same metadata) and check it against the current file: input `[1,384,384,3]`, postprocess input `[1,18414,4]`, same custom options (`h_scale 5, w_scale 5, x_scale 10, y_scale 10, nms_iou 0.6, num_classes 90`), and near-identical scores/boxes on a few test images. The sha256 will differ (different converter version); that's expected.
  4. Only after this matches, make the Phase 7 changes below, one variable at a time, so every thesis comparison is against a reproduced baseline.
- **Expect environment breakage first.** The notebook pins `protobuf==3.19` and the deprecated `tflite_support`, and was run on TF 2.9.1. Current Colab images likely ship a TF version the Object Detection API no longer installs cleanly against. Pin an older TF in the notebook, or install the metadata writer from its LiteRT successor, and record what worked here.
- Re-export with `--max_detections=10` (cell 25) to show several objects. The app's list-based detector handles it without code changes.
- Full-integer **int8** post-training quantization (`representative_dataset` from COCO val images, `inference_input_type=tf.uint8` or float). Compare against the current **float16-weight** model on size, latency and mAP. Remember that int8 input changes `NormalizeOp` and quantization parameters in the app.
- Evaluate the **.tflite** itself on COCO, not only the TF checkpoint. The notebook's 0.282 mAP is for the checkpoint, on about 100 images.
- Compare input sizes, 320 vs 384, for speed against accuracy.
- **Indonesian classes (started 2026-12-20, owner's request).** Fine-tune on COCO + Roboflow "Indonesia-Grocery" v1 (CC BY 4.0, 25 packaged-product classes; datasets in `training/additional_dataset/`, git-ignored). `training/merge_datasets.py` maps them through `training/new_classes.csv` (owner-checked Javanese names + aksara) to app ids 90–114 (label map 91–115), so `labels.csv` only gains rows. `training/pseudo_label.py` adds COCO boxes (EfficientDet D2 from the Zoo, local CPU, ~4.5 s/image) where they don't overlap a grocery box; only person is kept (163 boxes), because on these product photos the other classes were mostly wrong at any score (cans as bottle, whole shelves as refrigerator). The grocery dataset also leaves many products unlabelled (e.g. only some cans of a stack), which teaches the model to miss them; relabelling would fix it. `training/Train_SSD_MobileNet_V2_FPNLite_384_Grocery.ipynb` runs step 0, training, evaluation and export in Colab; it uses its own Python 3.11 venv with TF 2.15.1 / tf-models-official 2.15.0 / protobuf 3.20.3, because Colab's Python 3.12 + Keras 3 can't run the Object Detection API. Two fixes needed with TF 2.15 (found in the first Colab run, 2026-12-20): tf-slim 1.1.0's `tfexample_decoder.py` calls the removed `control_flow_ops.case`, so the notebook patches it to `tf.case`/`tf.cond`; and `import tflite_support` loads the Task Library, which clashes with TF ("cannot initialize type StatusCode"), so the metadata writer is imported from `tensorflow_lite_support.metadata.python.metadata_writers`. `fine_tune_checkpoint_type: detection` restores backbone + FPN only, so COCO classes are relearned from a 6,000-image COCO sample: expect lower COCO mAP than the baseline (measured in the notebook). Not run yet.
- Benchmark with LiteRT's `benchmark_model` tool on the device (CPU and XNNPACK threads, GPU) alongside the in-app latency numbers from Phase 2. Use `--enable_op_profiling=true` to see how much time the post-processing op takes (Phase 3 found thread count has no effect).

---

## 7. Owner decisions (answered 2026-12-19)
1. Saved image: **draw the detection box on the photo**, plus the aksara label (Phase 4).
2. Gallery: **users can delete saved images** (Phase 5).
3. Home screen credit **stays** "Oleh: Anjar Dwi Hariadi".
4. Training/export pipeline: **available** as `training/Convert_TF_Object_Detection_API_model_to_TFLite_640.ipynb`, a Colab notebook backed by the owner's Google Drive (§3, Phase 7). The 384 input size was set in `pipeline.config`, which is lost; how to rebuild it is in §3 and Phase 7 step 0.

## 8. Rules for agents working on this
- Read §1 constraints first. When a constraint blocks a simpler path, ask; don't work around it.
- Check every new library version against §4 before adding it.
- Keep it small: no DI framework, no layers beyond §5, no extra modules, no "for later" abstractions.
- Unit-test the pure logic (labels, output parsing, coordinate mapping). Use one instrumented test for the real model.
- Update this file when a phase finishes (tick its boxes, update "Status" at the top) and when you learn a fact that corrects it.
- Don't push, force-push or rewrite history without the owner's explicit OK.
