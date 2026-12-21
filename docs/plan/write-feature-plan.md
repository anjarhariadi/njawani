# Rencana fitur: Belajar Menulis Aksara

Rencana fitur baru di `mobile/`, terpisah dari `docs/plan/rewrite-plan.md` (rewrite sudah selesai; ini pengembangan lanjutan). Ditulis agar agen di sesi baru bisa melanjutkan tanpa percakapan asli. Baca `rewrite-plan.md` §1 (batasan) dan §8 (aturan agen) lebih dulu; semuanya tetap berlaku.

Status: **langkah 1–4 selesai. Skor v3 menilai per suku (§9) dan CNN memeriksa huruf dasarnya (§10); CNN belum dicoba di perangkat (2026-12-21).**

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
2. (Diganti 2026-12-21: pemilik memilih penilaian per suku, §9.) **Nilai kata utuh**, bukan per aksara. Nama benda sering terdiri dari beberapa aksara (sandhangan, pasangan), tetapi versi pertama menilai seluruh kata sekaligus.
3. Pemilik menerima bahwa **ketebalan goresan dan jari-jari dilate perlu disetel** (lihat §6).

## 3. Algoritma penilaian

Semua perbandingan memakai bitmap yang dirender dari data, **bukan tangkapan layar**, sehingga hasilnya tidak bergantung ukuran layar.

1. **Referensi.** Teks dipecah per suku (`clusters()`: aksara dengan sandhangan dan pasangannya). Tiap suku dirender dari font pada `REFERENCE_EM` = 50 px, lalu ditipiskan menjadi garis 1 piksel (Zhang-Suen).
2. **Goresan.** Titik goresan dipakai langsung sebagai garis (tidak dirender), dengan jarak antartitik seperempat lebar pena. Tiap goresan masuk ke pita baris tempat titik tengahnya berada.
3. **Pemisahan suku.** Dalam satu baris, goresan diurutkan dari kiri ke kanan lalu dibagi ke suku yang sudah diketahui dengan total kecocokan tertinggi (*dynamic programming*). Putaran kedua memakai ukuran tulisan baris itu, supaya sandhangan tunggal tidak dianggap aksara.
4. **Bentuk.** Goresan suku disejajarkan lewat titik pusat dan sebarannya. Nilai = `exp(-jarak / 0,12 em)` dua arah (rata-rata harmonik) × kesejajaran arah garis.
5. **Jumlah bagian.** Nilai suku dipotong 10 % untuk tiap bagian yang lebih atau kurang dari referensi.
6. **Patokan.** Nilai suku dibagi nilai lazim tulisan rapi suku itu (`Baselines.kt`); suku tanpa rekaman memakai patokan umum 0,345.
7. **Nilai kata** = rata-rata dari rerata suku dan suku terburuk. Mirip ≥ 0,80, Lumayan ≥ 0,60. Bila bukan Mirip, dialog menampilkan suku yang nilainya di bawah 0,80.
8. **Huruf dasar** diperiksa CNN (§10): huruf yang keliru membatasi nilai suku ke 0,4, kata tidak bisa Mirip, dan dialog menyebutnya terpisah.
9. Kanvas kosong mendapat Kurang. Urutan dan arah goresan diabaikan.

## 4. Struktur kode

Paket di bawah `com.algieba.njawani/` (susunan lengkap: `rewrite-plan.md` §5):

| File | Isi |
|---|---|
| `scoring/Suku.kt` | Pembagian goresan ke suku, nilai suku dan kata. |
| `scoring/Similarity.kt` | Penipisan, jumlah bagian, kecocokan satu suku, ambang. Tanpa dependensi Android. |
| `scoring/Baselines.kt` | Patokan nilai per suku (dibuat oleh skrip). |
| `scoring/Letters.kt` | Gambar masukan pengenal huruf dan keputusan apakah hurufnya keliru. |
| `scoring/Lines.kt` | Pemecahan suku dan baris, ukuran pita kanvas. |
| `scoring/Rasterizer.kt` | Android: gambar tiap suku dari font. |
| `ml/LetterRecognizer.kt` | Pengenal huruf dasar (LiteRT, `aksara_letters.tflite`). |
| `model/WriteResult.kt` | `Rating` dan `WriteResult`. |
| `ui/write/WriteViewModel.kt` | Daftar goresan, urungkan, hapus, hasil nilai. |
| `ui/write/WriteScreen.kt` | Layar dua bagian, bottom bar, dialog. |
| `ui/write/WritingCanvas.kt` | Kanvas dan pita panduan. |
| `ui/write/Pen.kt` | Bentuk goresan pena yang meruncing. |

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

## 8. Hasil penyetelan skor v1 dan v2 (2026-12-21, SM-A566B)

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

## 9. Skor v3: per suku (2026-12-21)

Usul pemilik, karena skor v2 masih terasa fluktuatif. Angka lengkap ada di [laporan eksperimen](../experiment-report/write-scoring-experiments.md) §11.

- **Yang paling menaikkan akurasi adalah arah garis**, bukan pemisahan suku. Pemisahan memungkinkan patokan per suku dan penunjuk suku yang kurang.
- **Patokan hanya menstabilkan suku yang punya rekaman:** 39 dari 143 suku di `labels.csv`. Kata dengan suku baru masih fluktuatif.
- Setelah mengubah konstanta penilai apa pun, patokan harus dihitung ulang (`scripts/suku/gen.py` di folder rekaman, di luar repo).

**Belum selesai:**
- [ ] Coba di perangkat: dialog dengan daftar suku, dan rasa penilaiannya.
- [ ] Rekam suku yang belum ada, juga tulisan asal untuk kata selain "cangkir", lalu ukur pada data baru itu sebelum menyetel lagi.
- [ ] Sandhangan kecil yang hilang (cecak) masih bisa lolos sebagai Mirip.
- [ ] Satu goresan yang menyambung dua suku diberikan ke satu suku saja; suku lainnya mendapat 0.

## 10. Pengenal huruf dasar (dimulai 2026-12-21)

Masalah: bentuk nglegena mirip, jadi skor v3 meloloskan huruf lain (sandhangan sama) sekitar 60 % dari waktu. **Pemilik mengizinkan CNN kecil sebagai model kedua di LiteRT** (mengubah keputusan §2.1): CNN memeriksa apakah hurufnya benar, skor v3 tetap menilai kerapian.

Percobaan awal (di luar repo, `scripts/huruf/` di folder rekaman): dilatih dari font yang diacak dan tulisan asli, 234 ribu parameter. Huruf lain yang lolos turun dari 63 % ke 9 %, huruf benar yang tidak ditolak 90 % (kata tidak ikut dilatih). Tebakan urutan pertama baru 62 %, jadi butuh data per huruf.

- [x] Perekam huruf di build debug: ikon kedua "Rekam Huruf" (`src/debug`), 21 huruf (20 nglegena dan ꦣ yang dipakai label untuk "dh") × 5 putaran per penulis. Ambil dengan `adb exec-out run-as com.algieba.njawani tar c files/letters | tar x`.
- [x] Rekaman terkumpul: 3 penulis, 315 huruf (di luar repo; nama berkas memuat kode penulis).
- [x] Latih ulang, ekspor (468 KB, bobot float16), pasang di penilaian, tandai suku yang hurufnya keliru di dialog.
- [ ] Coba di perangkat, lalu setel ulang `LETTER_MIN` pada rekaman baru.

Cara kerja: goresan suku disejajarkan ke referensi; goresan yang lebih dekat ke bagian huruf dasar daripada ke sandhangan digambar pada 40×40 piksel dan ditebak CNN (21 huruf). Huruf dianggap keliru bila peluangnya kurang dari `LETTER_MIN` = 0,1 kali huruf yang paling mungkin. ꦝ dan ꦣ dianggap sama karena ditulis hampir sama.

| Uji | Hasil |
|---|---|
| Huruf tunggal, penulis tidak dilatih | tebakan pertama benar 95–99 % |
| Kata tidak dilatih: huruf benar yang diterima | 92 % |
| Kata tidak dilatih: huruf lain yang lolos (tanpa CNN 63 %) | 4,3 % |
| Model akhir pada rekaman baru "manungsa" dan "cangkir" | benar 62/62 diterima, keliru 6/7 tertangkap |
| Kotlin dibanding Python | keputusan sama pada 266/266 suku |

Batas: sa dan pa paling sering tertukar; suku bercakra (ꦧꦿ, ꦠꦿꦸ, …) dan aksara swara (ꦄ, ꦊ, ꦎ) tidak diperiksa; huruf pasangan dan sandhangan hanya dinilai skor v3. Baris pertama diukur sebelum bagian huruf dasar "ba" dan "nga" di font diperbaiki.
