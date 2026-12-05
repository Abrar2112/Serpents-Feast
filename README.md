# Serpent's Feast

<p align="center"><img src="./cover_itchio_630x500.png" ...></p>

**Proyek Akhir Pemrograman Berorientasi Objek (OOP) 2026 — Kelompok 23**

**Serpent's Feast** adalah game *Arcade Survival Snake* modern berbasis Java & **LibGDX** (mendukung **Desktop** maupun **HTML5/Web**) yang terintegrasi dengan **Spring Boot Backend** dan database **Neon PostgreSQL** untuk sistem autentikasi akun pemain serta *leaderboard* online secara *real-time*.

---

## Tautan Penting

- **GitHub Repository:** https://github.com/Abrar2112/Serpents-Feast
- **Halaman Game (itch.io):** `[Tambahkan link itch.io game di sini]`
- **Netlab Game Jam 2026:** https://itch.io/jam/netlab-game-jam-oop-final-project-2026
- **Video Presentasi (YouTube):** `[Tambahkan link video YouTube di sini]`

---

## Tentang Game

Berbeda dari game Snake klasik biasa, **Serpent's Feast** membawa pemain ke dalam arena dungeon berpetak (`20 × 14` tile, area bermain `18 × 12` petak) yang penuh rintangan dinamis:

- **Layar Loading Beranimasi & Server Health Check:** Menampilkan mini-simulasi pergerakan ular di arena sambil membangunkan server backend cloud (`/api/health`).
- **Sistem Akun & Keamanan Password:** Pemain dapat membuat akun baru atau login ke akun yang sudah terdaftar dengan validasi password (minimal 8 karakter, kombinasi huruf besar, huruf kecil, angka, simbol, tidak memuat info pribadi, dan unik untuk tiap akun).
- **Rintangan Dinamis & Efek Visual:**
  - **Batu Statis (`Wall`):** Rintangan keras yang berpindah posisi secara acak setiap 10 detik.
  - **Batu Patroli (`MovingObstacle`):** Batu bergerak sepanjang jalur 3 petak yang berbalik arah otomatis dan berpindah area patroli setiap 5 detik.
  - **Bom Berwaktu (`Bomb`):** Memiliki sumbu hitung mundur 5 detik dengan area bahaya **3×3 petak**. Menyentuh bom atau berada di zona ledakan saat meledak langsung memicu ledakan (`ExplosionEffect`) dan mengakhiri permainan.
  - **Efek Tabrakan & Makan Apel:** Memakan apel memberi **+10 poin** disertai popup skor dan percikan partikel; menabrak dinding, batu, atau tubuh sendiri memicu efek *bounce-back* serta animasi bintang pusing (`DizzyStarsEffect`).
- **3 Power-Up Strategis** (aktif 10 detik, respawn 10 detik setelah diambil/hilang):
  - **Boost:** Mempercepat laju gerak ular.
  - **Body Shrinkage:** Menyusutkan panjang tubuh ular sebanyak 2 segmen.
  - **Time Slows Down:** Memperlambat laju ular agar lebih mudah bermanuver.
- **Kontrol Audio Terpisah:** Slider volume **Musik (BGM)** dan **Efek Suara (SFX)** + tombol **Mute/Unmute** yang tersimpan otomatis.
- **Online Leaderboard (Top 10):** Menampilkan 10 pemain dengan skor tertinggi terbaik masing-masing akun secara online dari database PostgreSQL.

---

## Cara Bermain & Kontrol

### 1. Memulai Game
1. Tunggu layar **Loading** selesai menghubungkan aplikasi ke server backend.
2. Pada halaman **Autentikasi**, pilih tab **`LOGIN`** atau **`BUAT AKUN BARU`**:
   - Klik kolom **Username** dan **Password** untuk mengetik.
   - Gunakan tombol **`LIHAT` / `TUTUP`** untuk menampilkan atau menyembunyikan password.
   - Pada tab Login, kamu juga bisa mengatur volume **Musik (BGM)** dan **Efek (SFX)** lewat slider.
3. Klik **`MASUK KE GAME`** atau **`DAFTAR & MASUK`** untuk masuk ke **Main Menu**, lalu klik **`MULAI GAME`**.

### 2. Kontrol di Dalam Permainan
| Aksi | Kontrol |
| :--- | :--- |
| Menggerakkan ular (Atas / Bawah / Kiri / Kanan) | `W` `A` `S` `D` atau Tombol Panah (`↑` `↓` `←` `→`) |
| Navigasi seluruh menu (`MULAI GAME`, `LEADERBOARD`, `PAUSE`, `MUTE`, `MENU`, `REFRESH`, `LOGOUT`, `KELUAR`) | Klik Kursor (Mouse) |
| Mengetik Username & Password | Keyboard |

### 3. Aturan Skor & Kondisi Kalah
- **+10 Poin** untuk setiap apel yang dimakan (tubuh ular bertambah panjang 1 segmen).
- **Game Over** terjadi jika kepala ular menabrak dinding arena, menabrak batu statis/patroli, menabrak tubuhnya sendiri, atau terkena bom / berada di dalam radius ledakan `3×3` saat sumbu bom habis.
- Skor akhir otomatis dikirim ke backend dan langsung diperbarui di **Leaderboard** pada layar Game Over.

---

## Penerapan OOP & Design Patterns

### Empat Pilar OOP
1. **Encapsulation:** Atribut inti pada model dan entitas (`Snake`, `Apple`, `Obstacle`, `Position`, `PlayerAccount`, `Score`, `BackendFacade`) dibungkus sebagai `private`/`protected` dengan akses terkontrol melalui method/getter/setter dan validasi (misalnya aturan anti-balik arah 180° pada `Snake` dan validasi kriteria password pada `PasswordValidator`).
2. **Inheritance:** `Wall`, `MovingObstacle`, dan `Bomb` mewarisi kelas abstrak induk `Obstacle`, sementara kelas utama `Main` mewarisi `ApplicationAdapter` milik LibGDX.
3. **Polymorphism:** Method `update(float deltaTime)`, `hitsSnake(Snake)`, `onCollision(Snake)`, dan `reset(Position)` di-*override* oleh masing-masing subkelas `Obstacle` sesuai perilaku spesifiknya (batu diam, batu patroli 3 petak bolak-balik, atau sumbu bom & radius ledakan `3×3`).
4. **Abstraction:** Kelas abstrak `Obstacle` mendefinisikan kontrak dasar rintangan arena; `BackendFacade` menyembunyikan detail request HTTP, serialisasi JSON, dan kompatibilitas GWT; serta struktur Controller–Service–Repository di Spring Boot memisahkan logika bisnis dari akses database.

### Design Patterns yang Diterapkan (Sesuai Proposal & Implementasi Aktual)

Dari rancangan awal pada proposal (*Game Loop, Object Pool, Factory Method, State, Composition & Strategy*) dan penyesuaian pengembangan hingga versi final, berikut pola-pola yang benar-benar diterapkan di dalam kode game:

1. **Game Loop Pattern** *(sesuai proposal)*
   - Dijalankan melalui `Main.render()` (berbasis siklus `ApplicationAdapter` LibGDX) yang membaca `Gdx.graphics.getDeltaTime()` lalu mengarahkan pembaruan logika dan rendering tiap frame ke layar aktif (`LoadingScreen`, `AuthScreen`, atau `GamePanel`).
   - Di dalam `GamePanel.update(float delta)`, seluruh detak permainan diatur berbasis `delta`: interval langkah ular (`moveInterval`), timer relokasi rintangan (`stoneTimer`, `movingStoneTimer`), sumbu & respawn bom, durasi *power-up*, animasi *bounce-back*, efek `+10`, ledakan, serta bintang pusing.

2. **Object Pool / Reuse Pattern** *(sesuai proposal)*
   - Objek arena tidak dibuat ulang terus-menerus setiap kali dimakan, meledak, atau berpindah lokasi, melainkan didaur ulang status aktif dan posisinya:
     - `Apple.respawn(Position)` dan `onEaten(Snake)` mendaur ulang satu instance `Apple`.
     - `Obstacle.reset(Position)` pada `Wall`, `MovingObstacle.relocatePatrol(...)`, serta `Bomb.reset(Position)` & `detonate()` menggunakan ulang instance rintangan yang sama.
     - `TimedPowerUp.spawn(Position)` & `deactivate()` pada `GamePanel` mendaur ulang 3 slot power-up, serta array buffer tetap pada `DizzyStarsEffect` (`starX[]`, `starY[]`) dan `LoadingScreen` (`sparks[]`, `fireflies[]`) mencegah alokasi objek berulang tiap frame.

3. **State Pattern (State Machine Berbasis Enum)** *(sesuai proposal)*
   - Status aplikasi dikontrol melalui `enum AppScreen` pada `Main.java` (`LOADING`, `AUTH`, `MENU`, `LEADERBOARD`, `PLAYING`) beserta state pendukung `paused`, `gamePanel.isGameOver()`, dan `registerMode` di `AuthScreen`.
   - Perilaku input dan render berubah otomatis mengikuti state aktif: misalnya `WASD`/Panah hanya menggerakkan ular saat state `PLAYING` aktif (belum `paused` dan belum `gameOver`), saat `AUTH` input dipakai untuk mengetik form, dan saat `gameOver` permainan beralih menampilkan animasi tabrakan lalu `LeaderboardOverlay`. *(Diimplementasikan menggunakan enum & state flag pada `Main` / `AuthScreen`, bukan kelas state terpisah.)*

4. **Composition Pattern** *(sesuai proposal)*
   - Alih-alih menumpuk seluruh logika ke dalam satu kelas raksasa lewat pewarisan kaku, perilaku aplikasi disusun dari komponen-komponen modular:
     - `GamePanel` menyusun komponen `Snake`, `Apple`, `Wall`, `MovingObstacle`, `Bomb`, `ExplosionEffect`, `DizzyStarsEffect`, serta daftar `TimedPowerUp`.
     - `Main` menyusun komponen `LoadingScreen`, `AuthScreen`, `LeaderboardOverlay`, `GamePanel`, dan `BackendFacade`.

5. **Singleton & Flyweight Pattern** *(penambahan pada implementasi final)*
   - **`AudioManager`** dan **`AssetManager`** menerapkan **Singleton** (`getInstance()`) agar seluruh sistem game mengakses satu pengelola audio dan aset yang sama.
   - Keduanya juga menerapkan **Flyweight** dengan meng-*cache* aset `Texture` (`AssetManager.textures`), `Sound` (`AudioManager.sfxMap`), dan `Music` (`AudioManager.bgmMap`) di dalam `HashMap` sehingga berkas gambar maupun audio cukup dimuat sekali dan dipakai ulang.

6. **Facade Pattern** *(penambahan untuk integrasi Backend)*
   - **`BackendFacade`** membungkus kerumitan komunikasi HTTP asinkron (`Gdx.net.sendHttpRequest`), timeout *cold-start* server cloud, pembuatan payload JSON, serta parsing JSON aman GWT (`JsonReader`) menjadi method sederhana (`checkHealth`, `warmUp`, `register`, `login`, `submitScore`, `fetchLeaderboard`).

7. **Observer / Callback & Command Queue** *(pola pendukung interaksi & input)*
   - **Observer / Callback:** `AuthScreen.AuthSuccessListener`, `BackendFacade.ResultCallback<T>`, `BackendFacade.ErrorCallback`, dan `InputAdapter` memisahkan pemrosesan jaringan/input dari thread render UI.
   - **Command Queue (Input Buffering):** `directionQueue` (`ArrayDeque<Direction>`) pada `Snake` menampung hingga 2 input arah berurutan agar belokan cepat tetap akurat per tick grid.

> **Catatan Penyesuaian dari Proposal Awal:**
> Pada rancangan awal proposal sempat tercantum *Factory Method* dan *Strategy Pattern* sebagai pola terpisah. Dalam implementasi final, pembuatan objek dan logika variasi disederhanakan agar ringkas dan bebas konflik di modul HTML/GWT: inisialisasi entitas ditangani langsung di `GamePanel.spawnInitialEntities()` serta `TmxMapLoader` (`maps/arena.tmx`), sedangkan variasi efek power-up (`BOOST`, `SHRINK`, `SLOW`) dan rintangan ditangani melalui **Composition + `enum PowerUpType`** (`GamePanel.applyPowerUp`) serta **Polymorphism** pada hierarki `Obstacle` (`Wall`, `MovingObstacle`, `Bomb`).

---

## Tech Stack & Arsitektur

```text
[ Frontend: LibGDX (Desktop LWJGL3 & HTML5/GWT) ]
                      │
                 HTTP / REST JSON
                      ▼
[ Backend: Spring Boot 4.1.1 (Java 17, Spring Web & JPA) ]
                      │
                JDBC (SSL)
                      ▼
[ Database Online: Neon PostgreSQL (tabel sf_accounts & sf_scores) ]
```

- **Bahasa Pemrograman:** Java 17 (modul `core` kompatibel Java 11 untuk build HTML/GWT)
- **Game Framework:** LibGDX `1.13.1`, GWT `2.11.0`, Tiled Map (`arena.tmx`)
- **Backend Framework:** Spring Boot `4.1.1` (Spring Web MVC, Spring Data JPA, PBKDF2WithHmacSHA256 Password Hashing)
- **Database:** Neon PostgreSQL (Cloud) & H2 Database (untuk unit test)
- **Build Tool:** Gradle Wrapper (`8.14.1`)

---

## Struktur Proyek

```text
Serpents-Feast/
├── cover_itchio_630x500.png          # Cover image itch.io (630x500 px)
├── Backend/                          # REST API Spring Boot (Auth & Leaderboard)
│   ├── Dockerfile                    # Konfigurasi container untuk cloud deploy
│   ├── neon.properties.example       # Template konfigurasi koneksi Neon PostgreSQL
│   ├── build.gradle
│   └── src/main/java/com/serpentsfeast/backend/
│       ├── controller/               # AuthController, ScoreController, HealthController
│       ├── dto/                      # Request & Response DTO
│       ├── model/                    # Entity JPA (PlayerAccount, Score)
│       ├── repository/               # PlayerAccountRepository, ScoreRepository
│       └── service/                  # AuthService, ScoreService, PasswordValidator, PasswordHasher
└── Frontend/                         # Aplikasi Game LibGDX (Multi-platform)
    ├── assets/                       # Sprite element, audio (BGM/SFX), font bitmap, & Tiled map
    ├── core/                         # Logika game & UI bersama (Desktop + HTML)
    │   └── src/main/java/com/serpentsfeast/frontend/
    │       ├── audio/                # AudioManager, AudioKey, SoundType
    │       ├── entity/               # Apple
    │       ├── model/                # Snake, Position, Direction
    │       ├── network/              # BackendFacade, ScoreEntry, UserSession
    │       ├── obstacle/             # Obstacle, Wall, MovingObstacle, Bomb
    │       ├── systems/              # AssetManager
    │       └── ui/                   # LoadingScreen, AuthScreen, GamePanel, LeaderboardOverlay,
    │                                 # ExplosionEffect, DizzyStarsEffect, UiStyle
    ├── lwjgl3/                       # Launcher Desktop
    └── html/                         # Launcher & Build Web (GWT / itch.io)
```

---

## Cara Menjalankan Proyek Secara Lokal

### Prasyarat
- **Java Development Kit (JDK) 17**

### 1. Jalankan Backend (`Backend/`)
1. Salin file `Backend/neon.properties.example` menjadi `Backend/neon.properties` (file ini diabaikan oleh `.gitignore`), lalu isi URL JDBC, username, dan password database **Neon PostgreSQL** Anda:
   ```properties
   spring.datasource.url=jdbc:postgresql://<HOST_NEON>/neondb?sslmode=require&channelBinding=require
   spring.datasource.username=<USERNAME_NEON>
   spring.datasource.password=<PASSWORD_NEON>
   ```
2. Jalankan server Spring Boot (port default `8081`):
   ```powershell
   cd Backend
   .\gradlew.bat bootRun
   ```
   Tunggu hingga muncul log `Started BackendApplication`.

### 2. Jalankan Frontend (`Frontend/`)
Buka terminal baru, lalu pilih salah satu mode:

- **Mode Desktop (LWJGL3):**
  ```powershell
  cd Frontend
  .\gradlew.bat :lwjgl3:run
  ```
- **Mode Web Dev (HTML/GWT di `http://localhost:8080`):**
  ```powershell
  cd Frontend
  .\gradlew.bat :html:superDev
  ```
- **Build Paket Web Siap Upload (`Frontend/html/build/dist/`):**
  ```powershell
  cd Frontend
  .\gradlew.bat :html:dist
  ```

---

## Tim Pengembang — Kelompok 23

| Nama | NPM | Peran & Kontribusi Utama |
| :--- | :--- | :--- |
| **Muhammad Abrar Herlando** | `2506619341` | Gameplay Mechanics, Main Menu, Pause, & Collision System |
| **Alystio Steven Xiang** | `2506535140` | Game Logic, Backend Spring Boot, Integrasi Database Neon, HTML/GWT Build |
| **Christian Gavrila Raffandi** | `2506601104` | Logika Obstacle (Bomb & Timer Ledakan 3×3), Power-Up Spawning, & Sprite Ular |
| **Hillary Salendah** | `2506533923` | Arena Tiled Map (`20×14`), UI/UX Design, Asset Visual, & Animasi Efek |

---

## Credits Aset

- **Tileset Arena Dungeon:** [Kenney — Roguelike Caves & Dungeons](https://kenney.nl/assets/roguelike-caves-dungeons) (`roguelikeDungeon_transparent.png`)
- **Framework & Tooling:** [libGDX](https://libgdx.com/), [Tiled Map Editor](https://www.mapeditor.org/), [Spring Boot](https://spring.io/projects/spring-boot), [Neon PostgreSQL](https://neon.tech/)
