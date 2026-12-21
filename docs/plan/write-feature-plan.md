# Rencana fitur: Belajar Menulis Aksara

Rencana fitur baru di `mobile/`, terpisah dari `docs/plan/rewrite-plan.md` (rewrite sudah selesai; ini pengembangan lanjutan). Ditulis agar agen di sesi baru bisa melanjutkan tanpa percakapan asli. Baca `rewrite-plan.md` §1 (batasan) dan §8 (aturan agen) lebih dulu; semuanya tetap berlaku.

Status: **langkah 1–4 selesai. Skor diganti (v2, §8) dan disetel pada 70 tulisan jari asli dari dua penulis; belum diuji dengan coretan yang benar-benar sembarangan (2026-12-21).**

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
2. **Kerangka.** Keduanya ditipiskan menjadi garis 1 piksel (Zhang-Suen), sehingga tebal pena dan tebal glyph tidak berpengaruh.
3. **Penyelarasan.** Referensi dirender pada ukuran font tetap (`REFERENCE_EM` = 50 px). Titik kerangka tulisan pengguna digeser dan diskalakan seragam ke referensi lewat titik pusat dan jari-jari girasi (sebaran) tinta, bukan kotak tinta, jadi titik nyasar atau sandhangan yang lebih besar hanya sedikit berpengaruh.
4. **Jarak.** Rata-rata jarak dari tiap titik referensi ke titik tulisan terdekat (recall) dan sebaliknya (precision), masing-masing diubah menjadi `exp(-d / σ)` dengan `σ = SIGMA × em`. Skor = rata-rata harmonik keduanya. Karena toleransi diukur dalam em, toleransinya sama untuk setiap kata. Lalu dikurangi `PIECE_PENALTY` (0,02) untuk tiap bagian tinta terpisah yang lebih atau kurang dari referensi. Kategori: Mirip ≥ 0,40, Lumayan ≥ 0,30.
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

Alur diperiksa di perangkat: Galeri → foto berlabel → "Belajar Menulis" → menulis → Nilai. Aksara lewat argumen rute tampil utuh; goresan dan titik tunggal tergambar.

**Perekam goresan (build debug saja):** setiap kali "Nilai" ditekan, `WriteViewModel` menyimpan goresan, ukuran kanvas, lebar pena, density, baris aksara, dan skor ke `files/strokes/<waktu>_<latin>.json`. Ambil dengan `adb exec-out run-as com.algieba.njawani tar c files/strokes | tar x`. Berkas hilang bila aplikasi di-uninstall (termasuk saat `connectedDebugAndroidTest`). Tulisan benar untuk satu kata dipakai juga sebagai "kata salah" bagi kata lain.

**Skor v1 (F-score piksel toleran pada grid 64, dikoreksi peluang) dibuang.** Disetel pada simulasi warp halus, yang ternyata terlalu mudah. Pada 57 tulisan jari asli (14 kata, satu penulis, semuanya salinan yang baik) skornya acak antar-kata: lima tulisan "jam" yang nyaris sama mendapat 0,07–0,60, median per kata berkisar 0,18 (jam) – 0,86 (tetikus). Penyebab: toleransi 2 piksel grid relatif terhadap ukuran kata, bukan ukuran aksara (kata panjang dinilai lebih longgar); normalisasi kotak tinta peka pada sandhangan dan titik nyasar; batas toleransi yang tajam.

**Skor v2 (§3)**, dibandingkan pada data yang sama (port Python skor v1 cocok dengan skor di aplikasi, selisih rata-rata 0,005):

| | v1 | v2 (σ = 0,09 em) |
|---|---|---|
| std median per kata | 0,191 | 0,034 |
| AUC tulisan benar vs kata lain | 0,893 | 0,956 |
| kata paling cocok = kata yang benar | 58 % | 74 % |

Dicoba dan dibuang: penalti rasio lebar-tinggi (memperburuk; tulisan asli sering 1,5× lebih renggang dari font), pencarian geser/skala 81 kombinasi dan ICP (tidak menambah apa-apa). σ hanya menggeser angka; AUC sama untuk 0,06–0,12.

**Belum selesai / risiko:**
- **Penulis kedua** (13 tulisan): "cangkir" lengkap 0,43–0,47 (semua Mirip); "cangkir" tanpa sandhangan (hanya "ca ka") 0,29–0,36 (Lumayan/Kurang); "buku" yang baik 0,33–0,40, lebih rendah karena suku ditarik jauh lebih panjang dari font. Bobot recall lebih besar (F-beta, β 1,5–3) menurunkan tulisan tanpa sandhangan tetapi juga "buku" yang baik, dan AUC turun (0,952 → 0,939–0,947); tidak dipakai.
- Ambang sementara Mirip ≥ 0,36, Lumayan ≥ 0,30 dari 70 tulisan ini (kemudian Mirip dinaikkan ke 0,40, lihat di bawah) (tulisan benar p10 ≈ 0,32, kata lain p90 = 0,34). Tulisan tanpa sandhangan tetap Lumayan, bukan Kurang: sandhangan hanya sebagian kecil tinta. Membuatnya Kurang butuh penilaian per aksara/sandhangan. Coretan yang benar-benar sembarangan belum direkam.
- **Penalti jumlah bagian (usul pemilik):** aksara tersusun dari bentuk-bentuk terpisah. Jumlah bagian tinta yang tidak bersentuhan (8-tetangga, tanpa penggabungan) sama dengan referensi pada 74 % tulisan baik, tetapi hanya pada 18 % perbandingan dengan kata lain; tulisan tanpa sandhangan selisih 3. Penalti simetris 0,02 per bagian selisih: AUC 0,952 → 0,963, kata paling cocok 69 → 79 %, tulisan tanpa sandhangan 0,22–0,29 (Kurang). Akibatnya penulis yang mengangkat pena di tempat yang disambung font (suku pada "buku") ikut turun; pemilik memilih ini dengan sengaja, agar pengguna terbiasa tidak mengangkat pena tanpa perlu. Dicoba dan tidak dipakai: penalti hanya untuk bagian yang hilang (AUC 0,945), penggabungan bagian yang hampir bersentuhan (pembedaan memburuk). Titik tak sengaja juga dihitung sebagai bagian.
- Pembedaan antar-kata masih tipis (kata pendek atau padat bisa mirip tulisan kata lain). Langkah berikutnya bila perlu: penilaian per aksara (§6).
- Pemotongan baris di batas pita (pasangan dan sandhangan yang melewati garis ikut terpotong) belum diukur terpisah. Perbaikan murah: masukkan goresan utuh ke pita titik tengahnya.
- Kata baru dari 25 kelas grosir belum ada di `labels.csv`.
- **Rekaman ketiga** (17 "cangkir", 87 tulisan total). Dengan penalti bagian: tanpa sandhangan 0,24–0,26 dan coretan garis miring 0,18–0,19, jadi Kurang. Tetapi **kehilangan satu sandhangan kecil tidak tertangkap** (tanpa cecak 0,47; tanpa cecak dan layar 0,36). Dua cara dicoba dan dibuang: "bagian kurang berarti tidak bisa Mirip" (separuh tulisan dengan bagian kurang ternyata lengkap, hanya sandhangannya menempel ke aksara) dan jarak terburuk per bagian referensi (cecak yang hilang tetap dekat badan aksara, 0,15–0,17 em, setara tulisan baik 0,07–0,24 em).
- **Tulisan asal-asalan** (10 "cangkir" yang sengaja digores asal oleh pemilik) mendapat 0,35–0,48, jadi 8/10 Mirip pada ambang 0,36. Dalam satu kata skor bentuk memisahkannya (cangkir rapi 0,41–0,45, asal-asalan 0,35–0,40, AUC 0,90); jarak persentil-90 (0,87) dan kesamaan arah goresan (0,82) tidak lebih baik. Masalahnya ambang global: kata yang rumit memberi skor lebih rendah walau ditulis rapi.
- **Ambang Mirip dinaikkan ke 0,40** (pilihan pemilik, latihan boleh ketat): tulisan rapi Mirip 62 % (dari 79 %), asal-asalan Mirip 2/10 (dari 8/10). Akibatnya kata rumit hampir tidak pernah Mirip walau rapi (gedhang 5 dari 6, buku 4 dari 4 turun ke Lumayan). Menghapusnya butuh kalibrasi per kata atau penilaian per aksara.
