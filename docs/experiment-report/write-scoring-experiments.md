# Eksperimen penilaian Belajar Menulis

Rangkuman eksperimen 21 Desember 2026 untuk membuat nilai Belajar Menulis stabil dan lebih akurat. Rencana dan keputusan fitur ada di [write-feature-plan.md](../plan/write-feature-plan.md); berkas ini mencatat cara uji, angka, dan gambar.

## 1. Masalah awal

Nilai berubah-ubah antar-kata. Tulisan yang sama rapinya bisa Mirip di satu kata dan Kurang di kata lain, juga pada kata dengan jumlah baris yang sama. Skor lama (v1): F-score piksel pada grid 64×64 dengan toleransi 2 piksel, dikoreksi peluang. Ambangnya (Mirip ≥ 0,80, Lumayan ≥ 0,62) disetel dari simulasi warp halus pada glyph font.

## 2. Cara uji

- **Perekam goresan (build debug).** Setiap kali Nilai ditekan, goresan, ukuran kanvas, lebar pena, baris aksara, dan skor disimpan ke `files/strokes/*.json` di ponsel (SM-A566B). Terkumpul 87 tulisan jari dalam tiga sesi:

  | Sesi | Penulis | Isi |
  |---|---|---|
  | 1 | A (pemilik) | 57 tulisan rapi, 14 kata |
  | 2 | B (orang lain) | 13 tulisan: "cangkir" lengkap, "cangkir" tanpa sandhangan, "buku" |
  | 3 | A | 17 "cangkir": lengkap, tanpa sandhangan, coretan sembarangan, dan 10 yang sengaja digores asal |

- **Port Python.** Skor aplikasi ditiru di Python (font `nykngayogyan` asli, pena meruncing seperti `Pen.kt`). Port v1 cocok dengan skor yang dicatat aplikasi: selisih rata-rata 0,005. Skor v2 di Kotlin cocok dengan versi Python dalam ±0,01.
- **Ukuran yang dipakai.**
  - *std median per kata*: seberapa jauh nilai tulisan yang sama baiknya berbeda antar-kata (makin kecil makin stabil);
  - *AUC*: peluang tulisan sebuah kata mendapat skor lebih tinggi pada kata itu daripada pada kata lain (1,0 = selalu terpisah);
  - *top-1*: persentase tulisan yang paling cocok dengan katanya sendiri di antara semua kata.

## 3. Penyebab fluktuasi (v1)

1. Toleransi 2 piksel diukur terhadap ukuran kata. Kata panjang diperkecil lebih banyak ke grid, jadi toleransinya lebih longgar per aksara. Korelasi panjang kata dengan skor +0,52.
2. Normalisasi memakai kotak tinta, sehingga sandhangan, pasangan, atau titik nyasar menggeser dan menskalakan seluruh tulisan.
3. Batas toleransi tajam: jarak 2 piksel dihitung cocok, 3 piksel tidak.
4. Simulasi untuk menyetel ambang terlalu mudah. Penulis simulasi mendapat 0,9 ke atas, tulisan jari asli 0,29 sampai 0,88.

Bukti pada tulisan asli sesi 1: lima tulisan "jam" yang nyaris sama mendapat 0,07 sampai 0,60. Median per kata berkisar dari 0,18 ("jam") sampai 0,86 ("tetikus").

![Tulisan sesi 1 dan 2. Kiri: referensi. Angka di tiap tulisan: skor v1 / skor bentuk v2.](img/write-experiments/01-penulis-a-dan-b.png)

## 4. Skor v2

1. Referensi dan tulisan ditipiskan menjadi garis 1 piksel (Zhang-Suen), sehingga tebal pena tidak berpengaruh.
2. Referensi dirender pada ukuran font tetap (50 px = 1 em). Titik tulisan diselaraskan ke referensi lewat titik pusat dan jari-jari girasi, bukan kotak tinta.
3. Jarak rata-rata ke titik terdekat dihitung dua arah, diubah menjadi `exp(-d / 0,09 em)`, lalu digabung dengan rata-rata harmonik. Toleransinya sama untuk setiap kata.

Hasil pada 57 tulisan sesi 1:

| | v1 | v2 |
|---|---|---|
| std median per kata | 0,191 | 0,034 |
| median per kata, terendah sampai tertinggi | 0,18 sampai 0,86 | 0,36 sampai 0,47 |
| AUC | 0,893 | 0,956 |
| top-1 | 58 % | 74 % |

Pada simulasi yang lebih kasar (107 baris kata), std turun dari 0,143 menjadi 0,054 dan AUC naik dari 0,941 menjadi 0,989.

## 5. Varian yang dicoba dan dibuang

| Varian | Hasil | Alasan dibuang |
|---|---|---|
| Pencarian geser dan skala, 81 kombinasi | AUC 0,956 (tanpa pencarian 0,957) | Biaya 81× tanpa manfaat |
| Penyelarasan halus ICP | Sebaran antar-kata naik sedikit | Tidak membantu |
| Penalti rasio lebar-tinggi | AUC turun ke 0,917 sampai 0,959 | Tulisan asli sering 1,5× lebih renggang dari font |
| σ 0,06 / 0,12 em (alih-alih 0,09) | AUC sama | Hanya menggeser angka, ambang ikut digeser |
| F-beta, recall lebih berat (β 1,5 sampai 3) | AUC 0,952 turun ke 0,939 sampai 0,947 | Tulisan baik ikut turun |
| Penalti hanya untuk bagian yang hilang | AUC 0,945 | Tulisan kata lain justru punya bagian lebih banyak |
| Penggabungan bagian yang hampir bersentuhan | Pembedaan memburuk | Tidak membantu |
| "Bagian kurang = tidak bisa Mirip" | Separuh tulisan dengan bagian kurang ternyata lengkap | Sandhangan yang menempel ke aksara terhitung hilang |
| Jarak terburuk per bagian referensi | Cecak yang hilang 0,15 sampai 0,17 em, tulisan baik 0,07 sampai 0,24 em | Sandhangan kecil dekat badan aksara tidak tertangkap |
| Jarak persentil-90, kesamaan arah goresan | AUC rapi vs asal-asalan 0,87 dan 0,82 (skor bentuk 0,90) | Tidak lebih baik |

## 6. Penulis kedua (sesi 2)

| Tulisan | Skor v2 |
|---|---|
| "cangkir" lengkap (6) | 0,43 sampai 0,47 |
| "cangkir" tanpa sandhangan (4) | 0,29 sampai 0,36 |
| "buku" rapi (3) | 0,33 / 0,37 / 0,40 |

"Buku" lebih rendah karena suku ditarik jauh lebih panjang dari font dan ditulis dengan mengangkat pena. Pada tulisan yang sama, v1 memberi "cangkir" tanpa sandhangan 0,00 dan "cangkir" lengkap 0,08 sampai 0,57.

![Tulisan penulis B. Label: skor v2, kategori dengan ambang lama 0,38, skor v1.](img/write-experiments/02-penulis-b.png)

## 7. Penalti jumlah bagian

Usul pemilik: aksara Jawa tersusun dari bentuk-bentuk terpisah, jadi jumlah bagian tinta yang tidak bersentuhan ikut dinilai.

| Jumlah bagian dibanding referensi | Sama | Selisih 1 | Selisih ≥ 2 |
|---|---|---|---|
| Tulisan rapi (66) | 74 % | 18 % | 8 % |
| "cangkir" tanpa sandhangan (4) | 0 % | 0 % | 100 % |
| Dibandingkan dengan kata lain (510) | 18 % | 32 % | 50 % |

Dipakai: **potongan 0,02 per bagian yang lebih atau kurang**. AUC naik dari 0,952 ke 0,963, top-1 dari 69 % ke 79 %, dan tulisan tanpa sandhangan turun ke 0,22 sampai 0,29 (Kurang). Mengangkat pena di tempat yang disambung font ikut dipotong; pemilik memilih ini dengan sengaja supaya pengguna terbiasa tidak mengangkat pena tanpa perlu.

## 8. Tulisan asal-asalan (sesi 3)

Dengan penalti bagian dan ambang Mirip 0,36:

| Tulisan "cangkir" | Skor | Kategori |
|---|---|---|
| Tanpa sandhangan (2) | 0,24 / 0,26 | Kurang |
| Coretan garis miring dan titik (2) | 0,18 / 0,19 | Kurang |
| Tanpa cecak | 0,47 | Mirip |
| Tanpa cecak dan layar | 0,36 | Mirip |
| Digores asal (10) | 0,35 sampai 0,48 | 8 dari 10 Mirip |

![Sesi 3. Label: skor aplikasi, kategori dengan ambang 0,38, jumlah bagian tulisan/referensi, skor bentuk sebelum penalti.](img/write-experiments/03-cangkir-batch-3.png)

Dalam satu kata, skor bentuk memisahkan rapi dan asal-asalan ("cangkir" rapi 0,41 sampai 0,45, asal-asalan 0,35 sampai 0,40, AUC 0,90). Masalahnya ada di ambang global: kata yang rumit memberi skor lebih rendah walau ditulis rapi.

| Mirip ≥ | Tulisan rapi yang Mirip | Asal-asalan yang Mirip |
|---|---|---|
| 0,36 | 79 % | 8 / 10 |
| 0,38 | 73 % | 6 / 10 |
| **0,40 (dipakai)** | 62 % | 2 / 10 |
| 0,42 | 39 % | 1 / 10 |

![Semua tulisan dengan bagian lebih sedikit dari referensi. Separuh kehilangan sandhangan, separuh lengkap tetapi sandhangannya menempel. Skor pada tulisan sesi 1 adalah skor v1.](img/write-experiments/04-bagian-kurang.png)

## 9. Konfigurasi akhir v2 (diganti v3, §11)

| Konstanta | Nilai |
|---|---|
| `REFERENCE_EM` | 50 px |
| `SIGMA` | 0,09 em |
| `PIECE_PENALTY` | 0,02 per bagian |
| `MIRIP_MIN` | 0,40 |
| `LUMAYAN_MIN` | 0,30 |

Commit: `977dcb7` (perekam goresan), `d6cd0fc` (skor v2), `b2f3a50` (penalti bagian), `400a5ef` (ambang 0,40).

## 10. Batas yang tersisa

- Kata rumit (gedhang, buku, kursi) hampir tidak pernah Mirip walau rapi, karena ambangnya satu untuk semua kata.
- Satu atau dua sandhangan kecil yang hilang, misalnya cecak, tidak tertangkap.
- Data berasal dari dua penulis dan 15 kata; 25 kata kelas grosir belum diuji.
- Kedua batas pertama butuh kalibrasi per kata atau penilaian per aksara dan sandhangan.

## 11. Skor v3: per suku dan arah garis

Skor v2 masih terasa fluktuatif. Pada v3, goresan dibagi ke suku tulis (aksara dengan sandhangan dan pasangannya), lalu tiap suku dinilai sendiri. Angka di bagian ini memakai 66 tulisan rapi, 10 asal-asalan, 9 dengan sandhangan hilang, dan 2 coretan.

### Memisahkan suku

Acuannya hasil pembagian goresan yang diperiksa dengan mata. Untuk GMM dan K-Means, jumlah suku diberikan dan tiap goresan utuh ikut cluster mayoritasnya.

| Metode | Kata terpisah benar |
|---|---|
| GMM posisi x dan y | 33/66 |
| K-Means posisi x | 48/66 |
| GMM posisi x | 50/66 |
| Pembagian goresan (*dynamic programming*) | acuan |

### Sumber kenaikan

Ambang tiap metode disetel supaya sekitar 80 % tulisan rapi lolos.

| | v2 | Kata utuh + arah | Per suku, tanpa arah | Per suku + arah |
|---|---|---|---|---|
| AUC kata benar vs kata lain | 0,973 | 0,988 | 0,930 | 0,992 |
| top-1 | 83 % | 94 % | 61 % | 100 % |
| AUC rapi vs asal, semua kata | 0,68 | 0,87 | 0,82 | 0,94 |
| Asal yang lolos | 7/10 | 0/10 | 3/10 | 0/10 |
| Sebaran median antar-kata, relatif | 0,10 | 0,17 | 0,11 | 0,15 |

"Kata utuh + arah" dan "per suku + arah" sudah termasuk potongan 10 % per bagian. Ukuran kemiripan lain (korelasi gambar buram, HOG, *shape context*, Hu moments, *optimal transport*, *likelihood* GMM) lebih buruk: top-1 47 sampai 80 %.

### Patokan per suku

Nilai suku dibagi nilai lazim tulisan rapinya. Tiap tulisan diuji dengan patokan yang dihitung tanpa tulisan itu, atau tanpa semua tulisan kata itu (meniru kata yang belum pernah direkam).

| | Tanpa tulisan itu | Tanpa kata itu |
|---|---|---|
| Sebaran median antar-kata, relatif | 0,087 | 0,184 |
| top-1 | 92 % | 85 % |
| Rapi yang Mirip (≥ 0,80) | 76 % | 61 % |
| Asal yang Mirip | 1/10 | 0/10 |
| Sandhangan hilang yang Mirip | 2/9 | 0/9 |

Jadi patokan hanya membantu suku yang sudah direkam. Memperkirakan patokan dari panjang garis atau jumlah bagian di font hampir tidak membantu (sebaran 0,15 sampai 0,18).

### Konfigurasi

`SIGMA` 0,12 em, `PIECE_PENALTY` 0,1, `MIRIP_MIN` 0,80, `LUMAYAN_MIN` 0,60, patokan umum 0,345. Skor Kotlin cocok dengan Python: selisih rata-rata 0,002 pada 360 suku, terbesar 0,12.

### Batas

- Metode dan ambang dipilih pada data yang sama dengan pengujiannya, jadi angka pada tulisan baru kemungkinan lebih rendah.
- Semua tulisan asal dan yang kehilangan sandhangan adalah "cangkir".
- Dua tulisan yang dianggap rapi ternyata kehilangan sandhangan (tetikus 9992, wedhus 7917). Keduanya tidak dipakai untuk patokan, tetapi tetap dihitung sebagai rapi di tabel.
