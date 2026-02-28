# Route Optimizer

Havacilik sektoru icin gelistirilmis full-stack multimodal rota optimizasyon sistemi. A noktasindan B noktasina kara transferi + ucus kombinasyonlariyla tum gecerli rotalari hesaplar, operasyon takvimlerine gore filtreler ve kampanya sistemi ile dinamik fiyatlandirma saglar.

![Rota Arama — Kampanyali Fiyatlar](docs/offer-routes.png)

![Rota Detay — Bacak Bazli Fiyat](docs/offer-route-details.png)

## Ne Yaptik

### Main Branch — Temel Sistem

Ilk asamada rota arama motorunun temelini kurduk:

- **Rota Hesaplama Motoru** — Her rotada tam 1 ucus olacak sekilde tum gecerli coklu-bacakli rotalari hesaplar
- **Kartezyen Kombinasyon** — Kalkis oncesi transfer + ucus + varis sonrasi transfer icin tum olasi kombinasyonlari otomatik uretir
- **Gun Filtrelemesi** — Sadece secilen gunde calisan bacaklari dondurur (operatingDays)
- **Rol Tabanli Erisim** — Admin: lokasyon ve ulasim CRUD'i; Agency: sadece rota arama
- **JWT Kimlik Dogrulama** — Spring Security ile stateless token tabanli auth
- **Redis Cache** — Rota hesaplamalari 30 dakika onbellekte, veri degisikliginde otomatik invalidasyon
- **Interaktif Harita** — Leaflet.js ile isaretciler ve ulasim tipine gore renkli cizgiler
- **Swagger UI** — JWT destekli tam API dokumantasyonu
- **Liquibase** — Versiyon kontrollu veritabani migration'lari
- **Docker** — Multi-stage build ile tek komutla ayaga kalkan sistem
- **29 Unit Test** — Rota algoritmasi icin kapsamli test coverage

### Feature/Offer Branch — Kampanya ve Fiyatlandirma

Temel sistem kurulduktan sonra, gercek bir ulasim platformunun en kritik ihtiyaclarindan biri olan **fiyatlandirma ve kampanya yonetimi** icin yeni bir feature gelistirdik. Cunku sadece "rota bul" yetmiyordu — kullanicilarin fiyat gormesi, isletmenin kampanya yonetebilmesi gerekiyordu.

Bu feature ile:

- **Transportation'lara fiyat ve sirket bilgisi** eklendi
- **Offer (kampanya) entity'si** olusturuldu — belirli rotalara, ulasim tiplerine veya global olarak indirim tanimlanabiliyor
- **Kampanya eslestirme mantigi** — Rota hesaplamasi sirasinda her bacak aktif kampanyalara karsi kontrol edilir, en yuksek indirim uygulanir
- **Offer CRUD** — Admin panelinden kampanya olusturma, duzenleme, aktif/pasif yapma, silme
- **Frontend fiyat gosterimi** — Orijinal fiyat (ustu cizili), indirimli fiyat (kirmizi), DEAL etiketi, bacak bazli detay
- **Sirket bazli duplicate validasyonu** — Ayni rotada farkli sirketler (orn: Metro Bus Co ve Ahmet Turizm) ayri transportation olarak tanimlanabilir
- **14 yeni unit test + 17 E2E test** — Toplam 43 unit test, hepsi basarili

Detayli dokumantasyon: [OFFER_FEATURE.md](OFFER_FEATURE.md)

## Teknoloji Yigini

| Katman | Teknoloji |
|--------|-----------|
| Backend | Spring Boot 3.2 + Java 17 |
| Veritabani | PostgreSQL 15 |
| Cache | Redis 7 + Spring Cache |
| Auth | JWT (HMAC-SHA) + Spring Security |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Frontend | React 18 + TypeScript + Vite |
| UI | Ant Design 5 |
| Harita | Leaflet.js |
| Migration | Liquibase |
| Test | JUnit 5 + Mockito + AssertJ |
| E2E Test | Playwright |
| Container | Docker (multi-stage) + docker-compose |

## Hizli Baslangic

### Gereksinimler
- Docker & Docker Compose yuklu olmali

### Calistirma
```bash
cp .env.example .env    # .env dosyasini duzenleyin
docker-compose up --build
```

3 container ayaga kalkar (PostgreSQL + Redis + Uygulama):
- **Web UI:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/swagger-ui.html

### Varsayilan Kullanicilar

| Kullanici | Sifre | Rol | Erisim |
|-----------|-------|-----|--------|
| admin | admin123 | ADMIN | Tam erisim (CRUD + rota arama + kampanya yonetimi) |
| agency | agency123 | AGENCY | Sadece rota arama |

## Rota Algoritmasi

Gecerli bir rota **max 3 bacak** ve **tam 1 ucus** icerir:

```
[Opsiyonel Kara Transferi] --> [UCUS] --> [Opsiyonel Kara Transferi]
      BUS / SUBWAY / UBER      (zorunlu)       BUS / SUBWAY / UBER
```

### Gecerli Rota Ornekleri
```
UBER   --> FLIGHT --> BUS       (3 bacak: on-transfer + ucus + son-transfer)
FLIGHT --> BUS                  (2 bacak: ucus + son-transfer)
SUBWAY --> FLIGHT               (2 bacak: on-transfer + ucus)
FLIGHT                          (1 bacak: direkt ucus)
```

### Nasil Calisiyor

1. Secilen gunde calisan tum transportation'lari cek (tek DB sorgusu)
2. Ucuslar ve kara transferleri olarak ayir
3. Her ucus icin eslesen on-transferleri (origin → ucus kalkis) ve son-transferleri (ucus varis → destination) bul
4. Tum gecerli kombinasyonlarin kartezyen carpimini uret
5. Her bacak icin aktif kampanyalari kontrol et, en yuksek indirimi uygula
6. Sonuclari Redis cache'e yaz (30dk TTL)

### Ornek: Istanbul Taksim → London Wembley (Cuma)

```
Ucus 1: IST → LHR
  On:  UBER, BUS, SUBWAY (3)  x  Son: BUS, UBER (2)  =  6 rota

Ucus 2: SAW → LHR
  On:  BUS (1)                x  Son: BUS, UBER (2)  =  2 rota

Ucus 3: IST → LGW
  On:  UBER, BUS, SUBWAY (3)  x  Son: UBER (1)       =  3 rota

Toplam: 11 rota
```

## API Endpointleri

### Kimlik Dogrulama
```
POST   /api/auth/login                    Public
```

### Lokasyonlar (Sadece Admin)
```
GET    /api/locations                     Tum lokasyonlari listele
GET    /api/locations/{id}                ID ile lokasyon getir
POST   /api/locations                     Lokasyon olustur
PUT    /api/locations/{id}                Lokasyon guncelle
DELETE /api/locations/{id}                Lokasyon sil
```

### Ulasimlar (Sadece Admin)
```
GET    /api/transportations               Tum ulasimlari listele
GET    /api/transportations/{id}          ID ile ulasim getir
POST   /api/transportations               Ulasim olustur
PUT    /api/transportations/{id}          Ulasim guncelle
DELETE /api/transportations/{id}          Ulasim sil
```

### Kampanyalar (CRUD: Admin, Aktif liste: Tum kullanicilar)
```
GET    /api/offers                        Tum kampanyalari listele
GET    /api/offers/{id}                   ID ile kampanya getir
GET    /api/offers/active                 Aktif kampanyalari listele
POST   /api/offers                        Kampanya olustur
PUT    /api/offers/{id}                   Kampanya guncelle
PATCH  /api/offers/{id}/toggle            Aktif/pasif gecisi
DELETE /api/offers/{id}                   Kampanya sil
```

### Rota Arama (Tum authenticated kullanicilar)
```
GET    /api/routes?origin={code}&destination={code}&date={yyyy-MM-dd}
```

## Proje Yapisi

```
├── docker-compose.yml                    # PostgreSQL + Redis + App
├── Dockerfile                            # Multi-stage: Node → Maven → JRE
├── pom.xml
├── OFFER_FEATURE.md                      # Kampanya feature dokumantasyonu
├── frontend/
│   └── src/
│       ├── api/                          # Axios client + JWT interceptor
│       ├── components/                   # Layout, ProtectedRoute, RouteMap
│       ├── context/                      # AuthContext (React Context + localStorage)
│       ├── pages/                        # Login, Locations, Transportations, Offers, Routes
│       └── types/                        # TypeScript interfaceleri
└── src/main/java/com/thy/route/
    ├── config/                           # SecurityConfig, RedisConfig, SwaggerConfig
    ├── security/                         # JwtProvider, JwtAuthFilter, EntryPoint
    ├── entity/                           # Location, Transportation, User, Offer
    ├── dto/                              # Request/Response DTO'lar (validasyonlu)
    ├── repository/                       # Spring Data JPA + JPQL sorgulari
    ├── service/                          # RouteService (core), OfferService, CRUD servisleri
    ├── controller/                       # REST controller'lar
    └── exception/                        # GlobalExceptionHandler
```

## Test Coverage

### Unit Testler (43 test — hepsi basarili)

| Kategori | Test Sayisi | Kapsam |
|----------|-------------|--------|
| Direkt Ucus | 2 | Tek bacakli ucus rotalari |
| On-Transfer | 2 | Kara transferi + ucus |
| Son-Transfer | 2 | Ucus + kara transferi |
| Tam Rota | 2 | 3 bacakli rotalar |
| Kartezyen Carpim | 3 | Kombinasyon uretimi |
| Gun Filtreleme | 5 | Hafta ici/sonu, tek gun |
| Edge Case | 5 | Bos sonuc, ayni nokta, null kontrol |
| Validasyon | 4 | Parametre dogrulama |
| No Route | 4 | Rota bulunamama senaryolari |
| **Offer/Fiyat** | **6** | **Fiyat hesaplama, kampanya eslestirme, en iyi indirim** |
| **Transportation CRUD** | **8** | **Sirket bazli duplicate validasyon, CRUD islemleri** |

### E2E Testler (Playwright)

Admin ve Agency rolleriyle tarayici uzerinden ucan uca testler:
- Login/logout akislari
- Lokasyon CRUD (olustur, duzenle, sil)
- Ulasim CRUD (olustur, duzenle, sil)
- Kampanya CRUD (olustur, duzenle, toggle, sil)
- Rota arama + fiyat gosterimi + kampanya detayi
- Rol bazli erisim kontrolu (Agency'de admin sayfalari gorunmemeli)
- Sirket bazli duplicate validasyonu (ayni sirket → 409, farkli sirket → basarili)

## Lokal Gelistirme

```bash
# Gereksinim: PostgreSQL ve Redis lokal olarak calisiyor olmali

# Backend
./mvnw spring-boot:run

# Frontend (dev server, :8080'e proxy)
cd frontend && npm install && npm run dev

# Testleri calistir
./mvnw test
```

## Mimari Dokumantasyon

Detayli teknik dokumantasyon icin: [ARCHITECTURE.md](ARCHITECTURE.md)
- Rota algoritmasi adim adim
- JWT kimlik dogrulama akisi
- Redis cache stratejisi
- Veritabani semasi ve Liquibase migration'lari
- Frontend mimarisi

Kampanya ozelligi icin: [OFFER_FEATURE.md](OFFER_FEATURE.md)
- Kampanya eslestirme mantigi
- Fiyat hesaplama
- API ornekleri
- Test kapsamasi
