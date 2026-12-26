# Rencana BOTW Toolbox Native (Kotlin)

## Tujuan
Editor save BOTW tanpa WebView, lebih ringan saat scroll. Versi WebView tetap ada di `main`.

## Keputusan
- Branch terpisah dari `main`
- Kotlin + Jetpack Compose
- `applicationId` berbeda (usul: `io.github.jvrs0.botw.native2`) supaya bisa dipasang berdampingan
- Build lewat GitHub Actions
- Jangan buat tag `v*` sebelum siap rilis

## Status (27 Des 2026)
- Tahap 1-2: aman di HP
- Versi 0.2.2: crash tab Pakaian (data warna kosong) sudah diperbaiki, tidak crash lagi
- Delay pindah tab dan scroll: selesai
- Versi 0.2.3: build release + R8, sudah diuji di HP, tidak ada delay
- Tahap 3, 4, dan ZIP: ketepatan hasil edit belum diuji

## Langkah berikutnya (urut)

### A. Ukur delay
- [ ] Catat per aksi: buka file, pindah tab, scroll, mengetik (HP, kategori, jumlah item)
- [x] Coba build release dulu, karena Compose debug bisa jauh lebih lambat
  - Untuk uji coba, di blok `release`: `signingConfig = signingConfigs.getByName("debug")`
  - Workflow menjalankan `assembleRelease`
  - Kalau tanda tangan antar-build berbeda, APK harus dicopot dulu. Selamatkan backup sebelum mencopot

### B. Perbaiki yang masih lambat (sesuai hasil A)
- [ ] Buka file: baca dan parse di `Dispatchers.IO`
- [x] Pindah tab: susun daftar item sekali (`remember` atau ViewModel)
- [x] Scroll: `LazyColumn` dengan `key` unik dan `contentType`; decode ikon di latar belakang, lalu cache
- [ ] Mengetik: simpan teks di state lokal baris; tulis ke data save setelah selesai mengetik

### C. Uji ketepatan (sebelum menambah fitur)
Satu perubahan per uji, selalu dari save asli yang sama.
- [ ] Rupee, mon, hati, stamina
- [ ] Koordinat Link
- [ ] Ganti barang, jumlah, daya tahan, modifier, warna pakaian
- [ ] ZIP: ekstrak kedua hasil, lalu `cmp` isinya (metadata ZIP bisa berbeda walau isinya sama)

### D. Fitur yang belum ada
- [ ] Tambah item baru, ikon pakaian mengikuti warna
- [ ] Pulihkan backup, preset, edit massal
- [ ] Bahasa Indonesia dan Inggris
- [ ] Kuda, korok, lokasi, pin peta

## Tahapan

### 1. Kerangka (selesai)
- [x] Proyek Kotlin + Compose
- [x] Sesuaikan `build-apk.yml`
- [x] APK berhasil dipasang

### 2. File (selesai)
- [x] Buka `game_data.sav`
- [x] Kenali versi dan konsol
- [x] Backup otomatis
- [x] Simpan tanpa perubahan, diverifikasi

### 3. Statistik (kode ada, belum diuji)
- [ ] Rupee, mon, hati, stamina
- [ ] Koordinat Link

### 4. Daftar item (kode ada, belum diuji)
- [ ] Daftar per kategori, ikon, pencarian, ganti barang
- [ ] Jumlah, daya tahan, modifier, warna pakaian
- [ ] Tambah item baru (belum dibuat)
- [ ] Ikon pakaian mengikuti warna (belum dibuat)

### 5. Fitur lain
- [ ] Buka dan simpan ZIP (kode ada, belum diuji)
- [ ] Preset, edit massal, pulihkan backup
- [ ] Bahasa Indonesia dan Inggris
- [ ] Kuda, korok, lokasi, pin peta

### Ditunda
- Editor master (datanya sangat besar)

## Acuan kode lama
| Bagian | File |
|---|---|
| Offset, hash, baca/tulis | `js/zelda-botw.js` |
| Data item | `js/zelda-botw.data.js` |
| Ikon | `js/zelda-botw.icons.js` |
| Lokasi dan korok | `js/zelda-botw.locations.js` |
| ZIP | `js/zip-save.js` |
| Preset, edit massal | `js/extras.js` |
| Buka, simpan, backup Android | `MainActivity.java` |

## Cara uji tiap tahap
1. Salin satu save cadangan.
2. Ubah nilai yang sama di app lama dan app native.
3. Bandingkan kedua hasil: `cmp lama.sav native.sav`
4. Kalau berbeda, perbaiki sebelum lanjut.

## Catatan push
- 2026-12-27 01:09: perbaikan delay, build release
- 2026-12-27 01:15: 0.2.3 aman di HP, delay hilang
- 2026-12-27 01:22: 0.4.0 pulihkan backup, tambah item, ikon warna, edit massal (belum diuji)
