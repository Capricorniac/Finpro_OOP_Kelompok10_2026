[README.md](https://github.com/user-attachments/files/35942392/README.md)
# Shattering Realm

Game aksi platformer 2D bergaya pixel-art yang dibuat dengan **LibGDX** (Java 17), dengan layanan **Spring Boot + PostgreSQL** di sisi backend untuk menyimpan progres pemain dan papan peringkat (leaderboard).

Pemain melewati empat level. Setiap level diakhiri dengan seorang boss, dan keempat boss tersebut adalah satu musuh yang sama dalam wujud berbeda, ditandai dengan **Third Eye** (mata ketiga) yang bersinar merah-emas.

> Proyek Akhir OOP, Kelompok 10 (2026)

---

## Daftar Isi
1. [Gambaran Gameplay](#gambaran-gameplay)
2. [Level & Boss](#level--boss)
3. [Kontrol](#kontrol)
4. [Teknologi](#teknologi)
5. [Struktur Proyek](#struktur-proyek)
6. [Konsep OOP & Design Pattern](#konsep-oop--design-pattern)
7. [API Backend](#api-backend)
8. [Cara Menjalankan](#cara-menjalankan)
9. [Aset, Audio & Tipografi](#aset-audio--tipografi)
10. [Developer Mode](#developer-mode)
11. [Tim Pengembang](#tim-pengembang)

---

## Gambaran Gameplay
- **Pergerakan:** berlari, lompat, wall-jump, dash, roll, dan fast-fall.
- **Tiga senjata**, masing-masing punya set sprite pemain beranimasi sendiri:

  | Senjata | Gaya | Damage dasar | Cooldown dasar |
  |---|---|---|---|
  | Dual Blades | Kombo cepat | 10 | 0,18 dtk |
  | Bow (Busur) | Jarak jauh | 18 | 0,35 dtk |
  | War Axe (Kapak Perang) | Tebasan berat | 32 | 0,65 dtk |

- **Pertarungan:** proyektil yang bisa di-parry, properti yang bisa dihancurkan (tong peledak, peti suplai), efek status bleed, health orb, dan jump pad.
- **Progres boss:** setiap boss punya dua fase. Saat fase 2 dimulai muncul banner, musik meningkat, dan serangan menjadi lebih sulit.
- **Upgrade:** setelah mengalahkan boss, pemain memilih satu berkah (blessing) sebelum lanjut ke level berikutnya.
- **Tingkat kesulitan:** Easy, Normal, dan Hard memengaruhi HP musuh, damage, dan pola serangan boss.
- **Musik dinamis:** ada tiga trek (eksplorasi, boss fase 1, boss fase 2). Trek yang diputar mengikuti kondisi boss.

## Level & Boss

| # | Level | Tema | Boss (musuh yang sama, wujud baru) |
|---|---|---|---|
| 1 | **The Jade Sanctum** | Halaman kuil Tiongkok | **Erlang Shen**, dengan klon bayangan dan batu langit yang berjatuhan |
| 2 | **The Iron Sovereign** | Kapal perang darat, dengan modul dek yang disusun secara prosedural | **The Captain**, yang mengendalikan turret kapal dari anjungan komando |
| 3 | **The Miasma Ward** | Jalanan Eropa abad pertengahan yang dilanda wabah | **The Plague Doctor**, yang berteleportasi, meniru serangan lewat bayangan, dan memanggil naga, penduduk terinfeksi, serta sigil |
| 4 | **The Crimson Core** | Gua organik yang menjijikkan | **The Heart**, boss bullet-hell yang bergantian antara fase rentan dan fase tertutup, serta menembakkan laser silang berputar di fase 2 |

Setiap level punya tile, platform, dinding, latar parallax, dekorasi beranimasi, musuh, hazard, dan properti bertema sendiri. Setiap entitas memiliki animasi multi-frame (idle/bergerak, menyerang, dan varian state).

Tersedia juga **Training Room** (ruang latihan) untuk mencoba senjata dan berlatih pada dummy.

## Kontrol

| Aksi | Tombol |
|---|---|
| Gerak kiri / kanan | `A` / `D` atau `←` / `→` |
| Lompat (tahan untuk lebih tinggi) | `W` / `↑` |
| Fast-fall | `S` / `↓` |
| Turun menembus platform satu arah | `Ctrl` + `↓` |
| Serang | `J` / Klik kiri mouse |
| Dash | `Shift` |
| Roll | `Ctrl` |
| Interaksi (portal, dll.) | Ditampilkan di HUD dalam game |
| Jeda / kembali | `Esc` |

Tombol lompat, serang, dan interaksi dapat diubah lewat `GameSettings`.

Tombol pintasan senjata dan proyektil (`1`–`8`) adalah shortcut untuk pengujian. Tombol ini hanya aktif di Training Room dan Developer Mode (lihat di bawah).

## Teknologi

| Lapisan | Teknologi |
|---|---|
| Klien game | Java 17, LibGDX 1.13.1 (backend desktop LWJGL3), Gradle 8.14 |
| Font | FreeType (`Pixelta.ttf` untuk UI, `FetteClassicUNZFraktur.ttf` untuk judul) |
| Backend | Spring Boot 4.1.2, Spring Web, Spring Data JPA, Gradle |
| Database | PostgreSQL (di-host di Neon) |
| Jaringan | HTTP client `Net` milik LibGDX yang memanggil REST API |

## Struktur Proyek

```
.
├── ShatteringRealm-FE/               # Klien game LibGDX
│   ├── core/src/main/java/com/shatteringrealm/game/
│   │   ├── commands/                 # Command input (gerak, lompat, dash, roll, serang...)
│   │   ├── entities/                 # Pemain, musuh, boss, hazard, proyektil
│   │   ├── managers/                 # AssetsManager, AudioManager, SaveManager
│   │   ├── network/                  # ProgressApiClient + DTO (komunikasi ke backend)
│   │   ├── patterns/                 # Implementasi State dan Strategy
│   │   ├── systems/                  # Factory, kesulitan, pengaturan, upgrade, DevConfig
│   │   ├── ui/                       # Layar (Title, Game, End, Loading) dan helper HUD
│   │   ├── weapons/                  # Kelas dasar Weapon + Bow, DualBlades, WarAxe
│   │   └── world/                    # GameWorld, world tiap level, generator kapal perang prosedural
│   ├── lwjgl3/                       # Launcher desktop
│   └── assets/                       # textures/, audio/, fonts/, manifest assets.txt
└── shatteringrealm-BE/               # Backend Spring Boot
    └── src/main/java/com/shatteringrealm/shatteringrealmbe/
        ├── controller/               # Endpoint REST
        ├── service/                  # Logika bisnis
        ├── repository/               # Repository JPA
        └── model/                    # Entity PlayerProgress
```

## Konsep OOP & Design Pattern

| Konsep / Pattern | Penerapan |
|---|---|
| **Inheritance & polymorphism** | `GameObject` → `CombatTarget` → `Enemy`, boss, `DestructibleProp`. `Weapon` → `BowWeapon`, `DualBladesWeapon`, `WarAxeWeapon`. `GameWorld` → world tiap level. |
| **State pattern** | `GameStateManager` / `ScreenState`, dan implementasi `LevelState` (`ChineseTempleState`, `BattleshipBossState`, `PlagueStreetState`, `GrotesqueHeartState`, `TrainingRoomState`). Logika boss memakai enum state sendiri (`BossState`, `BossMode`, `Phase`). |
| **Command pattern** | `Command` / `InputHandler` dan package `commands/` (`MoveCommand`, `JumpCommand`, `DashCommand`, `RollCommand`, `AttackCommand`, dll.). |
| **Strategy pattern** | `ProjectileMovementStrategy` dengan pergerakan `Linear`, `Homing`, `Ballistic`, `Wave`, dan `Shockwave`. |
| **Factory** | `EnemyFactory`, `WeaponFactory`, `ProjectileFactory`. |
| **Singleton** | `AssetsManager`, `GameSettings`, `AudioManager`. |
| **Konfigurasi immutable (gaya builder)** | `EnemySpec`, `BossSpec`, `PlagueDoctorSpec`, `HeartBossSpec`, `TimedHazardSpec`, dan lainnya, dengan salinan `withX(...)`. |
| **Arsitektur berlapis (backend)** | Controller → Service → Repository → Entity. |

## API Backend

Base URL: `http://localhost:8081/api/progress`

| Method | Endpoint | Deskripsi |
|---|---|---|
| `POST` | `/save` | Menyimpan atau memperbarui progres pemain |
| `GET` | `/{playerId}` | Mengambil progres tersimpan milik pemain tertentu |
| `GET` | `/leaderboard` | Mengambil papan peringkat |

`PlayerProgress` menyimpan `playerId`, `selectedWeapon`, `score`, `level`, `stage`, dan `updatedAt`. Klien memanggil API secara asinkron lewat `ProgressApiClient`.

## Cara Menjalankan

### Prasyarat
- **JDK 17**
- Git
- Koneksi internet (backend memakai database PostgreSQL yang di-host online)

### 1. Clone
```bash
git clone https://github.com/Capricorniac/Finpro_OOP_Kelompok10_2026.git
cd Finpro_OOP_Kelompok10_2026
```

### 2. Jalankan backend (opsional, diperlukan untuk penyimpanan progres dan leaderboard)
```bash
cd shatteringrealm-BE
./gradlew bootRun          # Windows: .\gradlew.bat bootRun
```
Server berjalan di **port 8081**. Atur datasource di `src/main/resources/application.properties`. Sebaiknya gunakan environment variable atau file konfigurasi lokal yang di-ignore Git, jangan commit kredensial:
```properties
spring.datasource.url=jdbc:postgresql://<host>/<db>?sslmode=require
spring.datasource.username=<user>
spring.datasource.password=<password>
```

### 3. Jalankan game
```bash
cd ShatteringRealm-FE
./gradlew lwjgl3:run       # Windows: .\gradlew.bat lwjgl3:run
```
Game tetap bisa dijalankan tanpa backend. Fitur online akan otomatis beralih ke mode offline.

### 4. Build JAR yang bisa dijalankan
```bash
cd ShatteringRealm-FE
./gradlew lwjgl3:jar       # hasil di lwjgl3/build/libs/
```

## Aset, Audio & Tipografi
- **Seni visual:** sprite pixel-art tebal berukuran 16×16 hingga 48×48 dengan outline gelap dan shading datar. Setiap level punya tile, latar, dan dekorasi beranimasi bertema sendiri. `assets/assets.txt` mendaftar semua tekstur agar loader dapat memuatnya otomatis.
- **Animasi:** sprite strip horizontal yang diolah lewat `EntitySprite` (`ofStrip`, `resolveAnimated`, `resolveVariant`). Strip varian mengikuti penamaan `<nama>_<state>.png` (`_attack`, `_cast`, `_phase2`, dll.).
- **Audio:** tiga fase musik dan efek suara (SFX). SFX untuk serangan dagger, parry, ledakan, peti pecah, dan pickup heal dibuat oleh anggota tim.
- **Font:** `Pixelta.ttf` untuk seluruh teks UI. `FetteClassicUNZFraktur.ttf` hanya dipakai untuk judul "Shattering Realm".
- **Ikon:** ikon jendela Third Eye buatan sendiri.

## Developer Mode
`core/.../systems/DevConfig.java` memiliki flag `ENABLED`. Saat `true`, hotkey developer dan menu warp aktif: pindah ke level mana pun, warp ke arena boss, ganti senjata dan tingkat kesulitan, serta pratinjau layar akhir. **Setel `DevConfig.ENABLED = false` untuk build rilis.**

## Tim Pengembang

| Nama | Peran |
|---|---|
| Muhammad Naufal Rafi Yasykur | Backend |
| Arafah Akbar Satria | Aset, Audio, dan Animasi |
| Tobias Sutanto | Frontend dan Polishing |
| Rakha Rabbani Ardraputra Laitsy | Frontend dan Gameplay |
