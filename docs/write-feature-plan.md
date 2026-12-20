# Rencana fitur: Belajar Menulis Aksara

Rencana fitur baru di `mobile/`, terpisah dari `docs/rewrite-plan.md` (rewrite sudah selesai; ini pengembangan lanjutan). Ditulis agar agen di sesi baru bisa melanjutkan tanpa percakapan asli. Baca `rewrite-plan.md` §1 (batasan) dan §8 (aturan agen) lebih dulu; semuanya tetap berlaku.

Status: **langkah 1–4 selesai, langkah 5 (penyetelan) baru dikerjakan dengan data simulasi; belum diuji dengan tulisan tangan sungguhan (2026-12-21).**

---

## 1. Tujuan dan alur

Pengguna belajar menulis (menggambar bentuk) aksara Jawa dari nama benda yang terdeteksi.

1. Tombol **"Belajar Menulis"** ada di dua layar preview: `CapturePreviewScreen` (setelah potret) dan `PhotoScreen` (dari galeri). Keduanya membuka rute baru `Write(latin, aksara)`.
2. **`WriteScreen`** punya dua bagian:
   - **Atas:** aksara benda itu, dirender dengan font `nykngayogyan`; nama Latin kecil di bawahnya.
   - **Bawah:** kanvas coret-coret; goresan disimpan sebagai daftar `Path`.
   - **Bottom bar:** Hapus, Urungkan, **Nilai**.
3. **Dialog hasil:** Mirip / Lumayan / Kurang, dengan tombol "Coba lagi" dan "Selesai".

Label untuk tombol:
- `CapturePreviewScreen`: dari deteksi yang baru dipotret, selalu ada.
- `PhotoScreen`: dari `LabelStore`. Foto lama tanpa label tidak punya aksara, jadi tombolnya disembunyikan (batasan yang sudah tercatat di rewrite-plan Phase 5).

## 2. Keputusan pemilik (2026-12-20)

1. **Penilaian geometris, tanpa CNN** untuk versi pertama. Alasan: tidak ada data latih tulisan tangan aksara; embedding pretrained (dilatih pada foto) tidak stabil untuk goresan tipis; referensi bisa dirender persis dari font; model baru berarti jalur preprocessing dan pengujian baru. CNN similarity tetap mungkin sebagai tambahan skripsi (rewrite-plan Phase 7) bila kelak ada dataset, tetapi **harus minta izin pemilik dulu** (batasan §1.1).
2. **Nilai kata utuh**, bukan per aksara. Nama benda sering terdiri dari beberapa aksara (sandhangan, pasangan), tetapi versi pertama menilai seluruh kata sekaligus.
3. Pemilik menerima bahwa **ketebalan goresan dan jari-jari dilate perlu disetel** (lihat §6).

## 3. Algoritma penilaian

Semua perbandingan memakai bitmap yang dirender dari data, **bukan tangkapan layar**, sehingga hasilnya tidak bergantung ukuran layar.

1. **Rasterisasi.** Referensi digambar dari font (`Paint` + `Typeface`, seperti `capture/CaptureRenderer.kt`). Goresan user digambar dari `Path`. Keduanya jadi bitmap hitam-putih.
2. **Normalisasi.** Potong ke bounding box ink, lalu skala ke grid tetap (mulai dari 64×64). Posisi dan ukuran tulisan jadi tidak berpengaruh. **Rasio lebar-tinggi dijaga** (skala seragam, ditempatkan di tengah grid), supaya tulisan yang terlalu gepeng tetap dihukum.
3. **Perbandingan toleran.** Dilate kedua grid beberapa piksel, lalu hitung:
   - **recall:** persen ink referensi yang tertutup ink user;
   - **precision:** persen ink user yang jatuh dekat referensi.
   Skor = F-score keduanya.
4. **Kategori.** Awal: Mirip ≥ 0,70; Lumayan ≥ 0,45; di bawahnya Kurang. Semua angka (ambang, ukuran grid, dilate, ketebalan) adalah **konstanta bernama** dan hanya tebakan awal.
5. **Kanvas kosong** langsung Kurang (tanpa menghitung).
6. Urutan dan arah goresan diabaikan; hanya bentuk akhir yang dinilai.

## 4. Struktur kode

Paket baru `com.algieba.njawani.write/`:

| File | Isi |
|---|---|
| `Similarity.kt` | Fungsi murni di atas grid `BooleanArray`: normalisasi, dilate, F-score, kategori. **Tanpa dependensi Android**, agar bisa diuji unit. |
| `Rasterizer.kt` | Android: gambar font dan `Path` ke bitmap, lalu ke grid. |
| `WriteViewModel.kt` | Daftar goresan, urungkan, hapus, hasil nilai. |
| `WriteScreen.kt` | Layar dua bagian, kanvas, bottom bar, dialog. |

Perubahan lain:
- `NjawaniNavHost.kt`: rute `@Serializable data class Write(val latin: String, val aksara: String)`; tombol baru di dua layar preview.
- `strings.xml`: teks baru dalam bahasa Indonesia ("Belajar Menulis", "Nilai", "Mirip", "Lumayan", "Kurang", "Coba lagi", "Selesai", "Hapus", "Urungkan").
- Dependensi baru: **tidak ada**.

## 5. Pengujian

- **Unit test `Similarity`:**
  - grid identik → Mirip;
  - gambar sama, digeser atau diskalakan → Mirip;
  - grid kosong → Kurang;
  - coretan acak → Kurang;
  - aksara lain → Kurang.
- **Uji di perangkat (manual):** penyetelan ambang, kenyamanan menggambar dengan jari, perilaku saat layar diputar (goresan harus bertahan, simpan di ViewModel).
- Tidak ada instrumented test baru kecuali diminta; rasterisasi dan UI diperiksa dengan tangan, seperti Phase 4.

## 6. Risiko dan hal yang harus disetel

- **Glyph tebal vs goresan tipis.** Setel ketebalan goresan user dan jari-jari dilate bersama-sama, di perangkat, dengan beberapa kata nyata. Bila tidak memuaskan, ubah referensi jadi kerangka (skeleton) sebelum dibandingkan.
- **Kata panjang** (banyak aksara, sandhangan, pasangan) sulit ditulis utuh oleh pemula dan mungkin hampir selalu "Kurang". Bila terjadi, pertimbangkan penilaian per aksara (di luar lingkup versi pertama).
- **Ambang adalah tebakan.** Jangan dianggap benar sebelum diuji pada tulisan tangan sungguhan.
- **Putar layar:** kanvas harus menyimpan goresan dalam koordinat ternormalisasi atau ukuran kanvas yang tetap, supaya tidak rusak saat ukuran berubah.

## 7. Langkah kerja

- [x] 1. `Similarity.kt` + unit test.
- [x] 2. `Rasterizer.kt`.
- [x] 3. `WriteViewModel.kt` dan `WriteScreen.kt` (kanvas, bottom bar, dialog).
- [x] 4. Rute `Write` dan dua tombol di layar preview (sembunyikan untuk foto tanpa label).
- [~] 5. Uji di perangkat dan setel konstanta (§6). Catat nilai akhir dan alasannya di file ini. **Setengah selesai:** lihat §8.
- **Selesai bila:** dari preview (potret maupun galeri) pengguna bisa menulis, menekan Nilai, dan melihat Mirip/Lumayan/Kurang yang masuk akal untuk beberapa kata uji.

Commit mengikuti gaya yang ada: `feat(mobile): …`. Jangan push tanpa izin pemilik. Perbarui file ini setiap langkah selesai.

## 8. Hasil penyetelan (2026-12-21, SM-A566B)

Alur diperiksa di perangkat: Galeri → foto berlabel → "Belajar Menulis" → menulis → Nilai. Aksara lewat argumen rute tampil utuh; goresan dan titik tunggal tergambar. Satu kali tiga goresan adb pertama tidak tergambar (hanya titik di akhir), dan tidak terulang pada percobaan berikutnya; penyebabnya belum diketahui.

**Tidak ada tulisan tangan manusia dalam data ini.** Penyetelan memakai `androidTest/.../write/SimilarityTuningTest` (log tag `Tuning`): 40 kata dari `labels.csv`, dirender dengan font asli. "Penulis baik" = kata yang sama dibelokkan oleh warp acak halus (amplitudo 2,5 / 4 / 6 % dari ukuran kata) dan ditebalkan 1 px. "Kata salah" = pasangan kata berbeda (7 per kata). Jalankan dengan `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.algieba.njawani.write.SimilarityTuningTest`. **Peringatan:** menjalankannya menghapus aplikasi dari ponsel, jadi label foto di `LabelStore` ikut hilang.

Temuan:
- **Versi awal (F-score toleran) tidak cukup membedakan.** Pada kata nyata, p10 penulis baik (amp 2,5 %) hanya 0,02–0,09 di atas p90–p99 kata salah, di semua kombinasi grid 64/128/192 dan toleransi 1–3. Kata-kata aksara itu padat, jadi tumpang tindih kebetulan tinggi.
- **Koreksi peluang** (recall dan precision dikurangi tingkat tumpang tindih acak di dalam kotak yang direntang kedua gambar) menaikkan jarak itu menjadi ±0,2 dan membuat kanvas penuh bernilai 0. Ini yang dipakai sekarang.
- **Konstanta akhir:** grid 64, `TOLERANCE = 2`, Mirip ≥ 0,80, Lumayan ≥ 0,62. Pada simulasi: penulis amp 2,5 % p10 = 0,82; amp 4 % p10 = 0,61; amp 6 % p10 = 0,40; kata salah p90 = 0,63, p99 = 0,79.
- Pena: lebar penuh 6 dp (diturunkan dari 8 dp setelah dicoba di layar), ujung meruncing ke 20 % (`write/Pen.kt`, dipakai kanvas dan penilaian). Penyetelan di atas dilakukan sebelum pena meruncing dan tidak diulang. Setelah dinormalisasi ke grid 64, goresan pena dan glyph kira-kira sama tebal, jadi skeleton belum diperlukan.

**Belum selesai / risiko:**
- Ambang hanyalah tebakan dari simulasi. Tulisan tangan jari sungguhan kemungkinan lebih jauh dari glyph daripada warp halus (amp 4–6 % sudah memberi Lumayan atau Kurang), jadi **uji dengan beberapa orang dan geser ambang dari log `WriteViewModel: score …`**.
- Sekitar 10 % pasangan kata berbeda masih mendapat Lumayan, dan ±1 % mendapat Mirip (umumnya kata yang memang mirip bentuknya). Itu batas metode ini pada kata utuh.
- Kata baru dari 25 kelas grosir belum ikut disimulasikan (belum ada di `labels.csv`).
