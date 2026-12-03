# Trackify — Catatan Serah Terima Sesi

> Diperbarui: 3 Des 2026. Ringkasan ini dibuat supaya sesi baru bisa langsung nyambung.
> **Sumber kebenaran tetap** `docs/LOCKED_DECISIONS.md` dan `CHANGELOG.md`, bukan file ini.

## 1. Status saat ini

- Commit terakhir: selalu cek `git log -1`. Perubahan Redesain iOS Cupertino & Modularisasi masuk riwayat Des 2026.
- Working tree bersih. `main` sudah di-push.
- Versi aplikasi masih `versionCode = 4`, `versionName = "1.2.0"`.
- **Belum ada tag/rilis baru** setelah `v1.2.0`. Jangan membuat tag/rilis tanpa perintah eksplisit user.
- DB tetap v8. Autobackup tetap ditunda. Tidak ada migrasi v9/index komposit.
- Arsitektur: **Feature-First Modular Architecture** (`:core:designsystem`, `:core:model`, `:core:database`, `:feature:home`, `:feature:rekap`, `:feature:locations`, `:feature:notes`, `:feature:settings`, `:app`).
- Tampilan: **Modern iOS-Inspired Cupertino Style** (Large Title Header, Inset Grouped Lists, Translucent Frosted Glass, Iconoir Solid Icons).
- Pengujian: **54 unit test** hijau, ktlint bersih (`0 error`), seluruh karakter *mojibake* dibersihkan.

## 2. Keputusan terbaru yang paling sering terlewat

- **Fase 19 (3 Des 2026):** tema memakai palet netral 14 token (`colors.xml` + `TrackifyColors`). Dark
  `900/950`, surface `850/800`, garis `700`, teks `White`; light `100/50/200`, garis `300`, teks `Ink`.
  Hero dark `700/850/950`, hero light `700/800/900`. Geometri kartu/dialog/tombol, spacing, dan `ScreenTitle`
  tidak berubah.
- **Splash screen tidak dipakai.** File `ui/splash/TrackifySplash.kt` sudah dihapus dan `MainActivity`
  dikembalikan ke versi tanpa overlay/animasi startup. Buka aplikasi langsung masuk layar utama.
- **Ikon launcher solid fill**, bukan stroke. `drawable/ic_launcher_foreground.xml` adalah satu path
  `fillType="evenOdd"` berwarna token `trackify_inverse`; pita bookmark dan dua garis halaman adalah potongan
  negatif. `drawable/ic_launcher_background.xml` memakai gradien charcoal dari token yang sama dengan hero app.
- Ikon UI tetap Coolicons `fill/round`, satu-satunya di `ui/theme/TrackifyIcons.kt`. Pengecualian brand hanya
  untuk launcher, bukan ikon navigasi/UI.
- TPG logging memakai `Log.i` (bukan `Log.d`) karena perangkat uji menyaring priority `D`. Satu baris
  `TPG/Frame` hanya saat grade berubah; `:core:performance` tetap murni JVM.

## 3. Kontrak permanen (ringkas)

- Bahasa respons: **Indonesia**. User tidak paham git; assistant yang mengurus commit/push/tag/release.
- Warna hanya dari `app/src/main/res/values/colors.xml`; Kotlin UI hanya lewat
  `ui/theme/TrackifyColors.kt`. Dilarang `Color(0x…)`, `Color.White`, `colorResource(...)` langsung,
  hex di XML lain, atau warna non-netral.
- Ikon: dilarang `sharp`, ikon Material, `painterResource` untuk ikon, dan aset ikon UI baru di luar
  `TrackifyIcons.kt`.
- Format **Bagikan Lokasi** terkunci 4 baris. Bottom navigation final jangan diubah. Tema mengikuti perangkat
  otomatis. Orientasi portrait. Hilt `2.60.1`. ktlint `1.8.0`.
- Gate tiap perubahan: `CHANGELOG.md`, ktlint exit `0`,
  `:app:assembleDebug :app:assembleRelease :app:testDebugUnitTest` hijau, tes lama tetap hijau, grep kontrak
  bersih, smoke light/dark, CI `validate` hijau.

## 4. Gate & perintah yang sudah terpakai

```powershell
# ktlint
$files = Get-ChildItem -Recurse -File -Include *.kt,*.kts |
  Where-Object { $_.FullName -notmatch '\\(backup[^\\]*|trackify_fix|build|\.git)(\\|$)' } |
  ForEach-Object { $_.FullName.Substring((Get-Location).Path.Length + 1) }
java -jar 'C:/Users/muham/AppData/Local/Temp/opencode/ktlint-cli-1.8.0-all.jar' @files --relative

# build + tes
.\gradlew.bat :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest `
  --no-configuration-cache --console=plain
```

 hasil terakhir: ktlint `0`, `BUILD SUCCESSFUL`, `SUITES=9 TESTS=50 FAILURES=0 ERRORS=0 SKIPPED=0`,
 kontrak `ICON_CONTRACT_HITS=0`, `RAW_COLOR_HITS=0` (kecuali facade), `XML_HEX_HITS=0`,
 `NON_NEUTRAL_TOTAL=0`, `CORE_ANDROID_HITS=0`.

## 5. Kondisi perangkat

- Yang terpasang sekarang: **debug build** dengan ikon solid fill dan tanpa splash (`DEBUGGABLE`, `versionCode=4`).
- Data asli sudah dipulihkan dari backup; data sintetis stress test sudah dihapus.
- APK rilis `v1.2.0` cadangan ada di
  `C:/Users/muham/AppData/Local/Temp/opencode/Trackify-v1.2.0.apk`.
- **Logcat perangkat ini tidak bisa dipakai untuk verifikasi log aplikasi**: bahkan `Log.e` sementara dan
  `log` shell tidak muncul. Jangan simpulkan "governor idle" dari logcat kosong. Unit test `TpgGovernorTest`
  yang membuktikan transisi grade.
- Instal APK sering gagal kalau path absolut tidak ter-stat. Solusi: `Resolve-Path` lalu `Copy-Item -LiteralPath`
  ke temp, baru `adb install -r`.
- Token CI diambil via `git credential fill`; `gh` tidak tersedia.

## 6. File kunci

- `app/src/main/java/com/blankpages/trackify/MainActivity.kt` — root UI, sudah tanpa splash.
- `app/src/main/res/drawable/ic_launcher_foreground.xml` / `ic_launcher_background.xml` — brand launcher.
- `app/src/main/java/com/blankpages/trackify/performance/TpgFrameLogger.kt` — observabilitas grade TPG.
- `core/data/src/main/java/com/blankpages/trackify/data/performance/RoomQueryGuard.kt` — verdict query TPG.
- `app/src/main/java/com/blankpages/trackify/ui/theme/TrackifyIcons.kt` — satu-satunya ImageVector UI.
- `docs/LOCKED_DECISIONS.md`, `CHANGELOG.md` — keputusan dan riwayat.

## 7. Kalau lanjut di sesi baru

1. Baca `git status`, `git log -3`, lalu dua dokumen di atas.
2. Jangan menghidupkan lagi splash kecuali user meminta eksplisit.
3. Jangan buat tag/rilis/DB v9/autobackup tanpa perintah eksplisit.
4. Setiap perubahan: jalankan gate, update `CHANGELOG.md`, commit+push, tunggu CI `validate`.
