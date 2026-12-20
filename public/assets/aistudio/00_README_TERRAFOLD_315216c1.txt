TERRAFOLD — PHASE 1 PROJECT PACKAGE
==================================

Isi paket:
1. 01_GAME_DESIGN_VISION.txt
   Visi produk, identitas game, pengalaman pemain, dunia, gameplay, simulasi,
   progresi, UI/UX, visual, audio, dan prinsip desain.

2. 02_TECHNICAL_SPECIFICATION.txt
   Spesifikasi teknis Android, arsitektur frontend/backend, renderer, world
   streaming, simulasi, persistence, save security, fingerprinting, performa,
   ukuran build, dan batasan teknis.

3. 03_IMPLEMENTATION_ROADMAP.txt
   Milestone, urutan implementasi, acceptance criteria, pengujian, risiko,
   dan definisi selesai.

4. 04_GEMINI_MASTER_PROMPT.txt
   Instruksi utama untuk Gemini agar membangun proyek berdasarkan dokumen
   lainnya. Prompt ini mengharuskan Gemini memeriksa lingkungan kerja dahulu,
   membuat proyek yang benar-benar buildable, dan tidak mengklaim fitur palsu.

KEPUTUSAN PROYEK YANG SUDAH DITETAPKAN
--------------------------------------
- Nama game: TERRAFOLD
- Platform: Android native
- Genre: Open-world fantasy survival RPG + sandbox + deep world simulation
- Kamera: First-person dan third-person
- Dunia: Seamless open world
- Arah visual: Fantasy realistis, organik, tidak blocky/kubikal
- Simulasi: Deep, saling terhubung, tetapi memakai tingkat simulasi adaptif
- Progresi: Hybrid antara progression terarah dan emergent progression
- Ukuran dunia: Belum dikunci. Konsep 8 x 8 km ditolak sebagai batas final.
  32 x 32 km pernah diusulkan sebagai titik eksplorasi desain, bukan keputusan
  final atau janji implementasi.
- Ukuran aplikasi: target akhir 500 MB–4 GB; Milestone 1 ditargetkan memiliki
  build distribusi minimal 100 MB dengan konten dan aset yang benar-benar
  digunakan. Dilarang menambahkan data sampah untuk mengejar ukuran.
- Save: multi-world, local-first, persistent, backup/export/import.
- Integritas: SHA-256 content fingerprinting; SHA-1 bukan pilihan keamanan.
- Enkripsi save: AES-256-GCM bila implementasi dan pengelolaan kunci Android
  Keystore sudah benar. Enkripsi bukan jaminan anti-modifikasi mutlak.
- Package ID yang diusulkan: com.akaiwis.terrafold
  Periksa ketersediaan dan konsistensi sebelum menetapkannya di proyek.
- Tidak boleh menampilkan “Made by Gemini” atau branding AI. Identitas game
  dan studio harus berdiri sendiri.

PENTING
-------
Dokumen ini adalah spesifikasi dan instruksi proyek, bukan bukti bahwa game
sudah dibangun atau diuji. Semua kemampuan harus dibuktikan lewat kode,
build, pengujian, profiling, dan demonstrasi yang benar-benar tersedia.

Jangan mengubah keputusan produk secara diam-diam. Jika ada keputusan teknis
yang mustahil atau berisiko, jelaskan dampaknya dan ajukan alternatif sebelum
mengganti fondasi proyek.
