# Rencana BOTW Toolbox Native (Kotlin)

## Tujuan
Editor save BOTW tanpa WebView, lebih ringan saat scroll. Versi WebView tetap ada di `main`.

## Keputusan
- Branch `native`, terpisah dari `main`
- Kotlin + Jetpack Compose
- `applicationId`: `io.github.jvrs0.botw.native2` supaya bisa dipasang berdampingan
- Build lewat GitHub Actions
- Jangan buat tag `v*` sebelum siap rilis

## Aturan catatan
- Setiap ada update atau bug baru, langsung catat di file ini pada saat itu juga
- Update: tambah baris di "Status" dan centang tahapannya
- Bug: tambah baris di "Catatan bug" (tanggal, versi, gejala, status); ubah statusnya kalau sudah diperbaiki

## Catatan bug
| Tanggal | Versi | Gejala | Status |
|---|---|---|---|
| - | 0.2.2 | Crash tab Pakaian (data warna kosong) | Sudah diperbaiki |

## Status (27 Des 2026)
- Tahap 1-4 dan ZIP: aman
- Delay pindah tab dan scroll: selesai (0.2.3)
- Versi 0.4.0: aman di HP
- Versi 0.5.0 (paket 1): aman, tidak crash
- Versi 0.5.1: layar penuh sampai area notch, aman
- Versi 0.6.0 (paket 2): aman
- Versi 0.7.0 (editor master tahap 1): aman
- Versi 0.8.0 (editor master tahap 2): aman
- Versi 0.9.0 (menu pengaturan): aman, tidak crash
- Versi 0.10.0 (UI liquid glass): aman
- Versi 0.11.0 (layar awal baru): aman, tidak crash
- Versi 0.12.0 (ringkasan perubahan, teleport, progres, kelola backup, set favorit): aman
- Versi 0.13.0 (menu Shrine, 120 shrine): aman
- Versi 0.13.1 (nama shrine lengkap): belum di-build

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

### 3. Statistik (selesai)
- [x] Rupee, mon, hati, stamina
- [x] Koordinat Link

### 4. Daftar item
- [x] Daftar per kategori, ikon, pencarian, ganti barang
- [x] Jumlah, daya tahan, modifier, warna pakaian
- [x] Tambah item baru (0.4.0, aman)
- [x] Ikon pakaian mengikuti warna (0.4.0, aman)

### 5. Fitur lain
- [x] Buka dan simpan ZIP
- [x] Pulihkan backup (0.4.0, aman)
- [x] Edit massal: isi maksimal, semua pakaian, batalkan (0.4.0, aman)
- [x] Preset sekali tekan (0.5.0, aman)
- [x] Bahasa Indonesia dan Inggris (0.5.0, aman)
- [x] Kuda (0.5.0, aman)
- [x] Paket 2: korok, lokasi, pin peta (0.6.0, aman)

### Optimasi delay (selesai)
- [x] Build release + R8
- [x] Muat gambar ikon di latar belakang
- [x] Hitung daftar item sekali saja

### 6. Editor master (selesai)
- [x] Tahap 1: muat data di latar belakang, cari, ubah nilai ya/tidak dan angka, batalkan (0.7.0, aman)
- [x] Tahap 2: koordinat, teks, dan larik (0.8.0, aman)

### 7. Menu pengaturan (selesai)
- [x] Bahasa, layar penuh, backup, tentang (0.9.0, aman)

### 8. UI liquid glass (selesai)
- [x] Tema kaca, top bar, navigasi bawah, grid inventaris, panel edit (0.10.0, aman)

### 9. Layar awal (selesai)
- [x] Kartu Buka Save, ringkasan fitur, panduan, ikon menu bawah (0.11.0, aman)

### 10. Fitur tambahan (selesai)
- [x] Ringkasan perubahan sebelum menyimpan (0.12.0, aman)
- [x] Teleport dari daftar lokasi (0.12.0, aman)
- [x] Progres korok, lokasi, dan mini-boss (0.12.0, aman)
- [x] Kelola backup: nama, bagikan, hapus (0.12.0, aman)
- [x] Set item favorit (0.12.0, aman)

### Sebelum rilis
- [ ] Uji menyeluruh sekali lagi
- [ ] Buat tag `v*`

## Acuan kode lama
| Bagian | File |
|---|---|
| Editor master | `js/zelda-botw.master.js` |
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
3. Bandingkan kedua hasil: `cmp lama.sav native.sav` (untuk ZIP, ekstrak dulu).
4. Kalau berbeda, perbaiki sebelum lanjut.


## Perintah Termux

### 0. Masuk ke folder repo (tiap buka Termux baru)
```bash
R=$(for d in ~/*/; do [ "$(git -C "$d" branch --show-current 2>/dev/null)" = native ] && [ -d "$d/native" ] && echo "$d" && break; done)
cd "${R:?folder repo tidak ketemu}"
```

### 1. Pasang ZIP, push, build
Ganti nama ZIP dan pesan commit.
```bash
unzip -o ~/storage/downloads/BOTW-native-0.13.1.zip &&
git add native RENCANA-NATIVE.md && git commit -m "0.13.1: nama shrine lengkap" &&
git push && gh workflow run build-apk.yml --ref native
```

### 2. Pantau build
```bash
gh run list --workflow=build-apk.yml --branch native -L 3
gh run watch
```
Kalau gagal:
```bash
gh run view --log-failed
```

### 3. Download APK (build sukses terbaru)
```bash
id=$(gh run list --workflow=build-apk.yml --branch native --status success -L 1 --json databaseId -q '.[0].databaseId') &&
gh run download $id -n BOTW-Native-apk -D ~/storage/downloads/botw-$(date +%m%d-%H%M)
```

### 11. Menu Shrine
- [x] Tab Dunia > Shrine: teleport ke 120 shrine (0.13.0, aman)
- [x] Lengkapi nama dari LocationMarker.csv (0.13.1)
- [ ] Shrine DLC (16) belum ada datanya

## Rencana rilis F-Droid
F-Droid mem-build dari source; APK tidak diunggah. Panduan: https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/

### Syarat
- Repo publik berisi source terbaru, lisensi FOSS (sudah MIT)
- Semua dependensi dan alat build FOSS
- Tag rilis sesuai versionName (misal v0.13.0), versionCode naik tiap rilis
- Akun GitLab untuk merge request ke fdroiddata

### Tahapan
- [ ] Pastikan applicationId final (io.github.jvrs0.botw.native2)
- [ ] PENGHALANG: assets/*.png berisi ikon item dari game (milik Nintendo); hapus atau ganti dengan gambar sendiri
- [ ] Cek data dan nama terkait Nintendo yang masuk APK
- [x] README sudah menyebut proyek fan, bukan resmi Nintendo
- [ ] Branch yang dirilis berisi source final
- [ ] fastlane/metadata/android/en-US/short_description.txt (< 80 karakter, tanpa titik di akhir)
- [ ] fastlane/metadata/android/en-US/full_description.txt
- [ ] fastlane/metadata/android/en-US/changelogs/<versionCode>.txt (maks 500 karakter)
- [ ] fastlane/metadata/android/en-US/images/icon.png dan phoneScreenshots/
- [ ] Buat tag v* (paling akhir, setelah semua siap)
- [ ] Fork fdroiddata, buat metadata/io.github.jvrs0.botw.native2.yml (subdir: native/app)
- [ ] Ajukan merge request dan jawab masukan reviewer

### Catatan
- Tanda tangan APK F-Droid bisa berbeda dari versi GitHub: pengguna harus uninstall dulu, amankan backup save
- Alternatif: IzzyOnDroid (mengambil APK dari GitHub Releases)
