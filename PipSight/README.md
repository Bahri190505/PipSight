# PipSight

PipSight adalah aplikasi mobile Android untuk jurnal dan analisis trading forex, emas/XAUUSD, dan komoditas. Aplikasi ini dibuat untuk tugas Mobile Programming dengan fokus pada database lokal, visualisasi data, attachment gambar, dan konsumsi REST API.

## Fitur Utama

1. Trade Logger
   - Input symbol, arah posisi BUY/SELL, entry, exit, stop loss, take profit, lot, strategi, dan catatan evaluasi.
   - Risk/Reward Ratio dihitung otomatis dari entry, stop loss, dan take profit.

2. Analytics Dashboard
   - Ringkasan total trade, win-rate, average R:R, dan posisi open.
   - Grafik performa bulanan dibuat dengan Canvas Compose.

3. Attachment Setup
   - Upload screenshot chart dari MetaTrader atau aplikasi trading lain.
   - URI gambar disimpan ke database dan ditampilkan kembali pada kartu trade.

4. Official Market Impact Calendar
   - Mendukung feed kalender ekonomi realtime/upcoming melalui Finnhub Economic Calendar API.
   - Mengambil jadwal FOMC yang akan datang dari halaman resmi Federal Reserve FOMC Calendar.
   - Mengambil FOMC/monetary policy news yang sudah terjadi dari RSS resmi Federal Reserve.
   - Mengambil indikator makro USD seperti PPI, CPI, NFP, dan unemployment rate dari BLS Public API.
   - Menampilkan status `Upcoming`, `Today`, atau `Released`, impact level, actual value, source resmi, dan catatan risiko trading.
   - Tetap memiliki fallback high-impact calendar agar demo tidak kosong saat koneksi internet bermasalah.

5. Local Database
   - Data trade disimpan memakai Room Database.
   - Arsitektur memakai Repository + ViewModel agar mudah dikembangkan.

## Teknologi

- Kotlin
- Jetpack Compose Material 3
- Room Database
- Retrofit + Gson
- Coil Compose
- MVVM ringan

## Watermark

UI memiliki watermark kecil di bagian bawah layar:

`septian ulum bahari`

## Cara Membuka di Android Studio

1. Buka Android Studio.
2. Pilih `Open`.
3. Arahkan ke folder `PipSight`.
4. Tunggu Gradle Sync selesai.
5. Jalankan konfigurasi `app` pada emulator atau perangkat Android.

## Kalender Ekonomi Resmi

Repository kalender ada di:

`app/src/main/java/com/pipsight/app/network/EconomicCalendarRepository.kt`

Sumber yang dipakai:

- Finnhub Economic Calendar API: event ekonomi upcoming/released lintas negara jika API key tersedia.
- Federal Reserve FOMC Calendar: jadwal FOMC upcoming dan released meeting.
- Federal Reserve RSS: FOMC dan monetary policy update yang sudah dipublikasikan.
- U.S. BLS Public API: PPI, CPI, Non-Farm Payrolls, dan Unemployment Rate.
- Fallback static high-impact events jika internet/API tidak tersedia.

Untuk mengaktifkan feed kalender ekonomi realtime/upcoming, tambahkan API key Finnhub ke `gradle.properties`:

```properties
FINNHUB_API_KEY=isi_api_key_kamu
```

Tanpa API key, aplikasi tetap menampilkan kalender preview + sumber resmi Federal Reserve/BLS agar demo tidak kosong.

## UI/UX

Tampilan aplikasi memakai gaya claymorphism ringan:

- Background terang.
- Card putih dengan elevasi lembut.
- Chip filter untuk impact.
- Kalender ekonomi bergaya list seperti aplikasi broker, dengan country badge, impact bar, countdown/status, dan grouping waktu.

## Catatan Build

Project sudah dikonfigurasi memakai JDK bawaan Android Studio lewat `gradle.properties`:

```properties
org.gradle.java.home=C:/Program Files/Android/Android Studio/jbr
```

Jika lokasi Android Studio berbeda, hapus baris tersebut atau ubah ke lokasi JDK Android Studio di komputer kamu.
