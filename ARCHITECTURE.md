# Route Optimizer - Teknik Dokumantasyon

## Genel Bakis

Havacilik sektoru icin A noktasindan B noktasina tum gecerli rotalari bulan full-stack uygulama.
Kullanici sehir merkezinden yola cikar, ucusla havalimanina varir, inis yapinca varisa ulasim saglar.

**Ornek:** Taksim → (UBER) → IST → (UCUS) → LHR → (OTOBUS) → Wembley

---

## Teknoloji Yigini

| Katman | Teknoloji | Neden |
|--------|-----------|-------|
| Backend | Spring Boot 3.2.5 + Java 17 | Enterprise standart, case study gereksinimleri |
| ORM | Hibernate (Spring Data JPA) | Entity-tablo mapleme, repository pattern |
| DB | PostgreSQL 15 | JSONB destegi (operatingDays), production-ready |
| Cache | Redis 7 | Distributed cache, Spring Cache entegrasyonu |
| Auth | JWT + Spring Security | Stateless auth, role-based access |
| API Docs | SpringDoc OpenAPI (Swagger) | Interaktif API dokumantasyonu |
| Frontend | React 18 + TypeScript + Vite | Modern SPA, tip guvenligi |
| UI | Ant Design 5 | Hazir CRUD tablolari, formlar, drawer |
| Harita | Leaflet.js | Rota gorsellemesi, hafif kutuphane |
| DB Migration | Liquibase | Versiyon kontrollu sema yonetimi |
| Container | Docker + docker-compose | Tek komutla tum sistem ayaga kalkar |
| Test | JUnit 5 + Mockito + AssertJ | Unit test, mock'lu izole testler |

---

## Proje Yapisi

```
thy/
├── pom.xml                          # Maven bagimliliklari
├── Dockerfile                       # Multi-stage build (Node → Maven → JRE)
├── docker-compose.yml               # 3 servis: postgres, redis, app
├── .gitignore
│
├── frontend/                        # React + Vite + TypeScript
│   ├── package.json
│   ├── vite.config.ts               # Proxy: /api → localhost:8080
│   └── src/
│       ├── api/
│       │   ├── client.ts            # Axios + JWT interceptor
│       │   └── index.ts             # API fonksiyonlari (CRUD + routes)
│       ├── components/
│       │   ├── AppLayout.tsx         # Header + Sidebar + Outlet
│       │   ├── ProtectedRoute.tsx    # Auth guard + role guard
│       │   └── RouteMap.tsx          # Leaflet harita componenti
│       ├── context/
│       │   └── AuthContext.tsx        # JWT state yonetimi (login/logout)
│       ├── pages/
│       │   ├── LoginPage.tsx         # Giris ekrani
│       │   ├── LocationsPage.tsx     # Lokasyon CRUD tablosu (Admin)
│       │   ├── TransportationsPage.tsx # Ulasim CRUD tablosu (Admin)
│       │   └── RoutesPage.tsx        # Rota arama + sonuclar + harita
│       └── types/
│           └── index.ts             # TypeScript interfaceleri
│
└── src/main/java/com/thy/route/
    ├── ThyRouteApplication.java     # Main + @EnableCaching
    ├── config/
    │   ├── SecurityConfig.java      # JWT filter, CORS, role-based erisimleri
    │   ├── RedisConfig.java         # Cache manager, 30dk TTL
    │   └── SwaggerConfig.java       # OpenAPI + JWT destegi
    ├── security/
    │   ├── JwtProvider.java         # Token uretme/dogrulama (HMAC-SHA)
    │   ├── JwtAuthFilter.java       # Her istekte token kontrolu
    │   ├── JwtAuthEntryPoint.java   # 401 donusu (token yoksa)
    │   ├── CustomAccessDeniedHandler.java  # 403 donusu (yetkisizse)
    │   └── CustomUserDetailsService.java   # DB'den kullanici yukleme
    ├── entity/
    │   ├── Location.java            # id, name, country, city, locationCode, lat, lng
    │   ├── Transportation.java      # id, origin, destination, type, operatingDays (JSONB)
    │   ├── User.java                # id, username, password (BCrypt), role
    │   ├── TransportationType.java  # ENUM: FLIGHT, BUS, SUBWAY, UBER
    │   └── Role.java                # ENUM: ADMIN, AGENCY
    ├── dto/
    │   ├── request/                 # LocationRequest, TransportationRequest, LoginRequest
    │   └── response/                # LocationResponse, TransportationResponse, RouteResponse,
    │                                #   RouteLegResponse, AuthResponse, ErrorResponse
    ├── repository/
    │   ├── LocationRepository.java
    │   ├── TransportationRepository.java  # Native query: JSONB @> operatoru
    │   └── UserRepository.java
    ├── service/
    │   ├── LocationService.java     # CRUD + @Transactional + @CacheEvict
    │   ├── TransportationService.java  # CRUD + @Transactional + @CacheEvict
    │   └── RouteService.java        # ROTA ALGORITMASI + @Cacheable
    ├── controller/
    │   ├── AuthController.java      # POST /api/auth/login
    │   ├── LocationController.java  # CRUD /api/locations
    │   ├── TransportationController.java  # CRUD /api/transportations
    │   └── RouteController.java     # GET /api/routes
    └── exception/
        ├── GlobalExceptionHandler.java     # Merkezi hata yonetimi
        ├── ResourceNotFoundException.java  # 404
        ├── DuplicateResourceException.java # 409
        └── BadRequestException.java        # 400
```

---

## Veritabani

### Tablolar

```
locations                        transportations                     users
┌────────────────────────┐      ┌──────────────────────────────┐    ┌──────────────────────┐
│ id (PK, SERIAL)        │      │ id (PK, SERIAL)              │    │ id (PK, SERIAL)      │
│ name                   │◄──── │ origin_location_id (FK)      │    │ username (UNIQUE)    │
│ country                │◄──── │ destination_location_id (FK)  │    │ password (BCrypt)    │
│ city                   │      │ transportation_type (ENUM)    │    │ role (ADMIN/AGENCY)  │
│ location_code (UNIQUE) │      │ operating_days (JSONB)        │    │ created_at           │
│ latitude               │      │ created_at                    │    │ updated_at           │
│ longitude              │      │ updated_at                    │    └──────────────────────┘
│ created_at             │      └──────────────────────────────┘
│ updated_at             │
└────────────────────────┘
```

### operating_days Alani (JSONB)

Haftanin gunlerini JSON array olarak tutar. 1=Pazartesi, 7=Pazar.

```json
[1,2,3,4,5]     → Hafta ici her gun
[1,2,3,4,5,6,7] → Her gun
[1,3,5,7]        → Pazartesi, Carsamba, Cuma, Pazar
```

**Neden JSONB?** PostgreSQL'in `@>` (contains) operatoru ile verimli sorgulama:
```sql
SELECT * FROM transportations WHERE operating_days @> '[3]'::jsonb
-- Carsamba gunu calisan tum ulasimlari getirir
```

**Not:** Hibernate 6'da `MEMBER OF` JPQL operatoru JSONB ile calismadi.
Bu yuzden native query kullaniyoruz. Bu bir Hibernate 6 kisitlamasi.

### Liquibase Migrasyon Sistemi

Veritabanı sema degisikliklerini versiyonlayarak takip eden sistem.
Git kodlar icin ne ise, Liquibase veritabani icin odur.

```
db/changelog/
├── db.changelog-master.xml     ← Ana dosya (include sirasi)
├── 001-create-tables.xml       ← CREATE TABLE (locations, transportations, users)
├── 002-seed-data.xml           ← Baslangic verileri (seed.sql calistirir)
├── 003-add-coordinates.xml     ← ALTER TABLE: latitude/longitude ekleme
└── seed.sql                    ← 10 lokasyon, 15 ulasim, 2 kullanici INSERT
```

**Nasil calisir?**
1. Spring Boot basladiginda Liquibase devreye girer
2. `databasechangelog` tablosunda hangi migration'larin calistigini kontrol eder
3. Sadece yeni olanlari calistirir, calisanlari atlar
4. Ikinci sefer hicbir sey yapmaz → idempotent

**Neden `ddl-auto=none`?** Hibernate'in otomatik sema yonetimi yerine Liquibase kullaniyoruz.
Liquibase'de her degisiklik dosyada kayitli, code review yapilabilir, rollback destegi var.
`ddl-auto=update` kontrolsuz — production'da veri kaybina yol acabilir.

### Seed Data

Baslangiçta 10 lokasyon, 15 ulasim baglantisi ve 2 kullanici yuklenir:

**Lokasyonlar:** IST, SAW, LHR, AYT, CCIST (Taksim), WEMBL, KDKOY, ESB, KZLAY, LGW

**Ucuslar (5 adet):**
- IST → LHR (her gun), SAW → LHR (Pzt/Car/Cum/Paz), IST → AYT (her gun)
- ESB → LHR (Sal/Per/Cmt), IST → LGW (Pzt/Car/Cum)

**Sehir ici transferler (10 adet):**
- Pre-flight: Taksim→IST (uber/bus/subway), Taksim→SAW (bus), Kadikoy→SAW (bus), Kizilay→ESB (bus/subway)
- Post-flight: LHR→Wembley (bus/uber), LGW→Wembley (uber)

**Kullanicilar:** admin/admin123 (ADMIN), agency/agency123 (AGENCY)

---

## Rota Algoritmasi (Core Business Logic)

Bu projenin en kritik kismi. Tum gecerli rotalari bulma algoritmasi.

### Kurallar
1. Her rotada **tam 1 UCUS** olmali (FLIGHT)
2. Ucustan once **en fazla 1 kara transfer** olabilir (BUS, SUBWAY, UBER)
3. Ucustan sonra **en fazla 1 kara transfer** olabilir
4. Yani max **3 bacak**: [pre-transfer] → UCUS → [post-transfer]
5. Sadece secilen **gunde calisan** ulasimlar kullanilir

### Algoritma Akisi (Satir Satir)

BFS/DFS yerine **dogrudan enumeration** yaklasimi. Cunku yapi sabit (max 3, tam 1 ucus):

```
findRoutes("CCIST", "WEMBL", 2026-02-27)
```

**Adim 1 — Validasyon:**
```java
if (originCode.equalsIgnoreCase(destinationCode))
    throw new BadRequestException("Origin and destination cannot be the same");
```
IST → IST gibi sacma aramayi engeller. equalsIgnoreCase ile "ist" = "IST" de yakalanir.

**Adim 2 — Lokasyonlari bul:**
```java
Location origin = locationRepository.findByLocationCode("CCIST")
        .orElseThrow(() -> new ResourceNotFoundException(...));
```
DB'den origin/destination lokasyonlarini cek. Yoksa 404.
`orElseThrow` = Optional pattern. Icinde `isPresent` kontrolu zaten var:
deger varsa dondur, yoksa exception firlat. Null check'i biz yazmiyoruz.

**Adim 3 — Gun numarasi:**
```java
String dayOfWeek = "[" + toDayNumber(date.getDayOfWeek()) + "]";
// 2026-02-27 (Cuma) → FRIDAY → 5 → "[5]"
```
Neden "[5]" string? PostgreSQL native query: `operating_days @> '[5]'::jsonb`

**Adim 4 — O gun calisan tum ulasimlari tek sorguda cek:**
```java
List<Transportation> allForDay = transportationRepository.findByOperatingDay("[5]");
// Tek DB sorgusu → ~15 kayit gelir (ucuslar + transferler hepsi)
```

**Adim 5 — Ikiye ayir (Java'da filtreleme):**
```java
List<Transportation> flights = allForDay.stream()
        .filter(t -> t.getTransportationType() == FLIGHT).toList();
List<Transportation> nonFlights = allForDay.stream()
        .filter(t -> t.getTransportationType() != FLIGHT).toList();

// flights:    [IST→LHR, SAW→LHR, IST→LGW]
// nonFlights: [Taksim→IST(uber), Taksim→IST(bus), Taksim→IST(subway),
//              Taksim→SAW(bus), LHR→Wembley(bus), LHR→Wembley(uber), ...]
```

**Adim 6 — Her ucus icin pre/post transfer bul:**
```java
for (Transportation flight : flights) {
    // Ornek: flight = IST → LHR

    // Pre-transfer: origin → ucusun kalkis noktasi olan non-flight'lar
    // Taksim → IST olan: UBER, BUS, SUBWAY (3 adet)
    List<Transportation> preTransfers = nonFlights.stream()
            .filter(t -> t.origin == kullanicininOrigini      // Taksim'den kalkan
                    && t.destination == flight.origin)         // IST'ye varan
            .toList();

    // Post-transfer: ucusun varis noktasi → destination olan non-flight'lar
    // LHR → Wembley olan: BUS, UBER (2 adet)
    List<Transportation> postTransfers = nonFlights.stream()
            .filter(t -> t.origin == flight.destination       // LHR'den kalkan
                    && t.destination == kullanicininDestinasyonu) // Wembley'e varan
            .toList();
```

**Adim 7 — 4 durum kontrolu:**
```java
    boolean originIsFlight = origin == flight.origin;    // Taksim == IST? → false
    boolean destIsFlight = destination == flight.dest;   // Wembley == LHR? → false

    // DURUM 1: Direkt ucus (origin zaten havaalani, dest zaten havaalani)
    // Ornek: IST → LHR aramasi → [UCUS]
    if (originIsFlight && destIsFlight)
        routes.add([flight]);

    // DURUM 2: Ucus + post (origin havaalani, dest sehir merkezi)
    // Ornek: IST → Wembley → [UCUS, BUS] ve [UCUS, UBER]
    if (originIsFlight)
        for (post : postTransfers)
            routes.add([flight, post]);

    // DURUM 3: Pre + ucus (origin sehir merkezi, dest havaalani)
    // Ornek: Taksim → LHR → [UBER, UCUS] ve [BUS, UCUS] ve [SUBWAY, UCUS]
    if (destIsFlight)
        for (pre : preTransfers)
            routes.add([pre, flight]);

    // DURUM 4: Pre + ucus + post (iki taraf da sehir merkezi — KARTEZYEN CARPIM)
    // Ornek: Taksim → Wembley → 3 pre × 2 post = 6 rota
    for (pre : preTransfers)
        for (post : postTransfers)
            routes.add([pre, flight, post]);
}
```

Taksim → Wembley icin her sey Case 4'e duser cunku ikisi de havalimani degil.

### Kartezyen Carpim Ornegi

Taksim → Wembley aramasi, Cuma gunu:

```
UCUS 1: IST → LHR (her gun calisiyor)
  Pre  (Taksim → IST): UBER, BUS, SUBWAY = 3 secenek
  Post (LHR → Wembley): BUS, UBER         = 2 secenek
  → 3 × 2 = 6 rota

UCUS 2: SAW → LHR (Pzt/Car/Cum/Paz — Cuma ✅)
  Pre  (Taksim → SAW): BUS                = 1 secenek
  Post (LHR → Wembley): BUS, UBER         = 2 secenek
  → 1 × 2 = 2 rota

UCUS 3: IST → LGW (Pzt/Car/Cum — Cuma ✅)
  Pre  (Taksim → IST): UBER, BUS, SUBWAY = 3 secenek
  Post (LGW → Wembley): UBER              = 1 secenek
  → 3 × 1 = 3 rota

TOPLAM: 6 + 2 + 3 = 11 rota
```

### Neden BFS/DFS Degil?

Yapi sabit oldugu icin (max 3 bacak, tam 1 ucus) graf aramasi gereksiz.
Dogrudan enumeration:
- Daha basit, anlasilir
- Daha performansli (gereksiz dal budama yok)
- Edge case'leri daha kolay kontrol edilir

### Olceklenme Analizi ve Kisitlamalar

**Mevcut yaklasim:** Secilen gundeki TUM transportation'lari tek sorguda cekip JVM'de filtreliyoruz.

**Neden sorun olabilir?**
```
Simdi:   ~15 transportation, ~5 ucus → cok hizli
Gercek:  100.000 transportation, 10.000 ucus olsa?
         → Tek sorgu 100K satir cekerdi
         → JVM heap'te 100K obje olururdu
         → 10K ucus × stream filter = O(flights × nonFlights) islem
         → Bellek ve CPU patlar
```

**Cozum olarak ne yapilabilirdi? (Interview'da sorulursa)**

1. **DB tarafinda filtreleme** — En etkili cozum:
```sql
-- Pre-transfer'lari DB'de bul (JVM'e cekme)
SELECT t.* FROM transportations t
WHERE t.origin_location_id = :originId
  AND t.destination_location_id IN (
      SELECT f.origin_location_id FROM transportations f
      WHERE f.transportation_type = 'FLIGHT'
        AND f.operating_days @> :day
  )
  AND t.operating_days @> :day
  AND t.transportation_type != 'FLIGHT';
```
Boylece sadece ilgili kayitlar gelir, 100K yerine 5-10 satir.

2. **Indexed query'ler** — origin_location_id + operating_days uzerine composite index

3. **Sayfalama (pagination)** — Rota sonuclarini sayfalayarak dondurme

4. **Cache zaten var** — Ayni sorgu 30dk icinde tekrarlanirsa DB'ye gitmez

**Neden simdi bu sekilde biraktik?**
Case study'deki veri seti kucuk (~15 transportation). Over-engineering yapmak yerine
basit ve anlasilir kod yazdik. Redis cache ile ayni sorgu tekrarinda DB'ye hic gidilmiyor.
Buyuk veri seti icin yukardaki optimizasyonlar uygulanabilir.

---

## Authentication & Authorization

### JWT (JSON Web Token) Akisi

```
[Kullanici]                    [Frontend]                    [Backend]
    │                              │                              │
    │  username + password         │                              │
    │─────────────────────────────>│  POST /api/auth/login        │
    │                              │─────────────────────────────>│
    │                              │                              │ AuthenticationManager
    │                              │                              │ → DB'den kullanici bul
    │                              │                              │ → BCrypt ile sifre dogrula
    │                              │                              │ → JWT token uret
    │                              │      { token, role }         │
    │                              │<─────────────────────────────│
    │                              │                              │
    │                              │ localStorage.setItem(token)  │
    │                              │                              │
    │  "Rota ara"                  │                              │
    │─────────────────────────────>│  GET /api/routes             │
    │                              │  Header: Bearer <JWT>        │
    │                              │─────────────────────────────>│
    │                              │                              │ JwtAuthFilter
    │                              │                              │ → Token'i parse et
    │                              │                              │ → Imza dogrula (HMAC-SHA)
    │                              │                              │ → Suresi dolmus mu?
    │                              │                              │ → SecurityContext'e koy
    │                              │      [rota sonuclari]        │
    │                              │<─────────────────────────────│
```

### JWT Token Yapisi

```
Header:   { "alg": "HS256", "typ": "JWT" }
Payload:  { "sub": "admin", "role": "ADMIN", "iat": 1708900000, "exp": 1708986400 }
Signature: HMAC-SHA256(header + payload, SECRET_KEY)
```

- **sub:** Kullanici adi
- **role:** ADMIN veya AGENCY
- **iat:** Olusturulma zamani
- **exp:** Son kullanma zamani (24 saat sonra)

### Yetkilendirme Matrisi

| Endpoint | Admin | Agency | Token yok |
|----------|-------|--------|-----------|
| POST /api/auth/login | ✅ | ✅ | ✅ (public) |
| GET /api/routes | ✅ | ✅ | ❌ 401 |
| GET /api/locations | ✅ | ❌ 403 | ❌ 401 |
| POST /api/locations | ✅ | ❌ 403 | ❌ 401 |
| PUT /api/locations/{id} | ✅ | ❌ 403 | ❌ 401 |
| DELETE /api/locations/{id} | ✅ | ❌ 403 | ❌ 401 |
| GET /api/transportations | ✅ | ❌ 403 | ❌ 401 |
| POST /api/transportations | ✅ | ❌ 403 | ❌ 401 |
| Swagger UI | ✅ | ✅ | ✅ (public) |

### Spring Security Konfigurasyonu

```java
// SecurityConfig.java — Kritik satirlar
http
  .csrf(csrf -> csrf.disable())              // JWT kullaniyoruz, CSRF gereksiz
  .sessionManagement(sm -> sm
      .sessionCreationPolicy(STATELESS))     // Session yok, her istek JWT ile
  .authorizeHttpRequests(auth -> auth
      .requestMatchers("/api/auth/**").permitAll()           // Login: herkese acik
      .requestMatchers("/swagger-ui/**").permitAll()         // Swagger: herkese acik
      .requestMatchers(HttpMethod.GET, "/api/routes").authenticated()  // Route: giris yeterli
      .requestMatchers("/api/locations/**").hasRole("ADMIN")           // CRUD: sadece Admin
      .requestMatchers("/api/transportations/**").hasRole("ADMIN")     // CRUD: sadece Admin
      .anyRequest().authenticated()
  )
  .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
```

### JwtAuthFilter — Her Istekte Ne Olur?

```
Istek geldi
  → Authorization header var mi?
    → Hayir → Filter zinciri devam eder → Spring Security 401 doner
    → Evet → "Bearer " ile basliyor mu?
      → Hayir → devam (unauthenticated)
      → Evet → Token'i parse et
        → Gecerli mi? (imza + sure)
          → Hayir → devam (unauthenticated, Spring 401 doner)
          → Evet → UserDetails'i DB'den yukle
            → SecurityContext'e UsernamePasswordAuthenticationToken koy
            → Istek authenticated olarak devam eder
```

### Frontend Tarafinda Auth

**AuthContext:** React Context ile global state yonetimi.
```
Login → API'den token al → localStorage'a kaydet → state guncelle
Logout → localStorage temizle → state sifirla → /login'e yonlendir
```

**Axios Interceptor (client.ts):**
- **Request:** Her istege otomatik `Authorization: Bearer <token>` header'i ekler
- **Response:** 401 donerse localStorage temizler, /login'e yonlendirir (token suresi dolmussa)

**ProtectedRoute:** Token yoksa /login'e yonlendirir. `adminOnly` prop'u ile role kontrol.

---

## Cache Stratejisi (Redis)

### Neden Cache?

Rota hesaplamasi pahali bir islem: DB sorgusu + tum kombinasyonlarin hesaplanmasi.
Ayni rota ayni gun icin tekrar sorgulandiginda sonuc degismez → cache'ten don.

### Nasil Calisiyor?

```
[Kullanici] → GET /api/routes?origin=IST&destination=LHR&date=2026-02-27
                │
                ▼
         [RouteService.findRoutes()]
                │
                ▼
         Redis'te "IST::LHR::2026-02-27" key'i var mi?
           │                    │
           Evet                 Hayir
           │                    │
           ▼                    ▼
    Cache'ten dondur      Hesapla → Redis'e yaz → Dondur
```

### Anotasyonlar

```java
// RouteService.java
@Cacheable(value = "routes", key = "#originCode + '::' + #destinationCode + '::' + #date")
public List<RouteResponse> findRoutes(String originCode, String destinationCode, LocalDate date) {
    // Bu method'un sonucu Redis'te 30 dakika saklanir
}

// LocationService.java + TransportationService.java
@CacheEvict(value = "routes", allEntries = true)
@Transactional
public LocationResponse create(LocationRequest request) {
    // Lokasyon degistiginde TUM rota cache'i temizlenir
    // Cunku yeni lokasyon yeni rotalara yol acabilir
}
```

### TTL (Time To Live)

- Cache suresi: **30 dakika** (application.yml'de 1800000ms)
- 30 dakika sonra eski cache otomatik silinir, sonraki sorgu yeniden hesaplanir
- CRUD islemlerinde cache aninda temizlenir (@CacheEvict)

### Redis Konfigurasyonu

```java
// RedisConfig.java
@Bean
public CacheManager cacheManager(RedisConnectionFactory factory) {
    RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
        .entryTtl(Duration.ofMillis(ttl))                        // 30dk
        .serializeValuesWith(                                     // JSON olarak kaydet
            RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));
    return RedisCacheManager.builder(factory)
        .cacheDefaults(config)
        .build();
}
```

---

## Hata Yonetimi (Exception Handling)

Tum hatalar `GlobalExceptionHandler` uzerinden merkezi sekilde yonetilir.
Her hata ayni formatta doner:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Location not found with code: XYZ",
  "fieldErrors": null
}
```

### Hata Tipleri

| Exception | HTTP | Ne zaman |
|-----------|------|----------|
| ResourceNotFoundException | 404 | Lokasyon/ulasim bulunamadi |
| DuplicateResourceException | 409 | Ayni location_code zaten var |
| BadRequestException | 400 | Origin = destination, gecersiz parametre |
| BadCredentialsException | 401 | Yanlis username/password |
| MethodArgumentNotValidException | 400 | @Valid DTO dogrulamasi basarisiz |
| MethodArgumentTypeMismatchException | 400 | date parametresine sayi gonderildi |
| Exception (catch-all) | 500 | Beklenmeyen hata |

### Validation Hatasi Ornegi

```json
POST /api/locations
Body: { "name": "", "country": "", "city": "IST", "locationCode": "A" }

Response 400:
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "name": "Name is required",
    "country": "Country is required",
    "locationCode": "Location code must be 2-10 characters"
  }
}
```

---

## Frontend Mimarisi

### Component Yapisi

```
App.tsx
├── AuthProvider (JWT state yonetimi)
└── BrowserRouter
    ├── /login → LoginPage
    └── ProtectedRoute (auth guard)
        └── AppLayout (Header + Sidebar + Outlet)
            ├── /locations → ProtectedRoute(adminOnly) → LocationsPage
            ├── /transportations → ProtectedRoute(adminOnly) → TransportationsPage
            └── /routes → RoutesPage
                               └── Drawer → RouteMap + Steps (timeline)
```

### Sayfa Detaylari

**LoginPage:** Username + password formu. Basarili login sonrasi /routes'a yonlendirir.

**LocationsPage (Admin):**
- Ant Design Table ile tum lokasyonlar listelenir
- Ekle/Duzenle: Modal icerisinde form (name, country, city, locationCode, lat, lng)
- Sil: Popconfirm ile onay sonrasi silme
- Sadece ADMIN rolu gorebilir (ProtectedRoute adminOnly)

**TransportationsPage (Admin):**
- Benzer CRUD tablosu
- Origin/Destination dropdown'lardan secilir (lokasyon listesinden)
- TransportationType: FLIGHT, BUS, SUBWAY, UBER secenekleri
- OperatingDays: Checkbox group (Pazartesi-Pazar)

**RoutesPage (Herkes):**
- Origin/Destination dropdown (arama destekli)
- Tarih secici (DatePicker)
- Sonuclar: Tablo — her satir bir rota, emoji tag'lar (✈ FLIGHT, 🚌 BUS, 🚇 SUBWAY, 🚗 UBER)
- "Details" butonu: Drawer acar → Leaflet harita + Steps timeline

### RouteMap Componenti

Vanilla Leaflet.js kullanilir (react-leaflet degil, React 18 uyumsuzlugu nedeniyle).

```tsx
// useRef ile DOM elementi, useEffect ile Leaflet lifecycle yonetimi
const map = L.map(mapRef.current);
L.tileLayer('https://{s}.tile.openstreetmap.org/...').addTo(map);

// Her nokta icin marker
points.forEach(pt => L.marker([pt.lat, pt.lng]).addTo(map).bindPopup(...));

// Her bacak icin cizgi (renk ve desen ulasim tipine gore)
route.legs.forEach(leg => L.polyline([...], {
  color: LINE_COLORS[leg.transportationType],  // FLIGHT=mavi, BUS=yesil...
  dashArray: DASH_PATTERNS[leg.transportationType]  // FLIGHT=duz, BUS=kesikli...
}).addTo(map));

map.fitBounds(bounds);  // Tum noktalar gorunsun
```

### Axios Client

```typescript
// client.ts — Iki interceptor
// 1. Request: Her istege JWT token ekle
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// 2. Response: 401 gelirse otomatik logout
api.interceptors.response.use(res => res, err => {
  if (err.response?.status === 401) {
    localStorage.clear();
    window.location.href = '/login';
  }
  return Promise.reject(err);
});
```

---

## Test Stratejisi

### RouteServiceTest — 29 Test, 9 Kategori

En kritik sinif olan `RouteService` kapsamli test edilmistir:

| Kategori | Test | Ne dogrulanir |
|----------|------|---------------|
| Input Validation | 4 | Ayni origin/dest → BadRequest, bilinmeyen kod → NotFound |
| Direct Flight | 2 | Tek direkt ucus, coklu direkt ucus |
| Pre-transfer | 2 | Otobus+ucus, metro+ucus |
| Post-transfer | 2 | Ucus+otobus, ucus+uber |
| Full 3-leg | 2 | 3 bacakli rota, lokasyon isim dogrulamasi |
| Cartesian Product | 3 | 2pre×2post=4 rota, coklu ucus, karisik senaryo |
| No Routes | 4 | Ucus yok, baglanti yok, sadece kara, transfer eksik |
| Day Filtering | 5 | Yanlis gun, pre/post eksik, Pazar=7 dogrulamasi |
| Edge Cases | 4 | Ilgisiz ucus, direkt kara, 2 ucus yasak, repo cagri verify |

### Test Yaklasimi

- **@ExtendWith(MockitoExtension.class):** Spring Context yuklemez, sadece mock'larla calisir → hizli
- **@Mock:** `LocationRepository` ve `TransportationRepository` mock'lanir
- **@InjectMocks:** `RouteService`'e mock'lar enjekte edilir
- **AssertJ:** Akici assertion API'si (`assertThat(...).hasSize(4)`)
- **Negatif testler:** Rota bulunamama senaryolari (4 test) — sadece happy path degil

### Ornek Test

```java
@Test
@DisplayName("2 pre-transfers x 1 flight x 2 post-transfers yields 4 three-leg routes")
void cartesianProduct_generatesAllCombinations() {
    stubLocations("IST_CITY", ISTANBUL_CITY, "ANK_CITY", ANKARA_CITY);

    Transportation preBus = buildTransportation(1L, ISTANBUL_CITY, IST_AIRPORT, BUS, List.of(1));
    Transportation preSubway = buildTransportation(2L, ISTANBUL_CITY, IST_AIRPORT, SUBWAY, List.of(1));
    Transportation flight = buildTransportation(3L, IST_AIRPORT, ESB_AIRPORT, FLIGHT, List.of(1));
    Transportation postBus = buildTransportation(4L, ESB_AIRPORT, ANKARA_CITY, BUS, List.of(1));
    Transportation postUber = buildTransportation(5L, ESB_AIRPORT, ANKARA_CITY, UBER, List.of(1));
    stubTransportationsForDay(1, List.of(preBus, preSubway, flight, postBus, postUber));

    List<RouteResponse> routes = routeService.findRoutes("IST_CITY", "ANK_CITY", MONDAY);

    assertThat(routes).hasSize(4);                          // 2 pre × 2 post = 4
    assertThat(routes).allSatisfy(r ->
        assertThat(r.getLegs()).hasSize(3));                // Hepsi 3 bacakli
    routes.forEach(r ->
        assertLeg(r.getLegs().get(1), "IST", "ESB", FLIGHT));  // Ortadaki hep ucus
}
```

---

## Docker Mimarisi

### docker-compose.yml — 3 Servis

```
┌─────────────────────────────────────────────────────┐
│                    Docker Network                     │
│                                                       │
│  ┌──────────┐    ┌──────────┐    ┌───────────────┐  │
│  │ postgres │    │  redis   │    │     app       │  │
│  │ :5432    │    │  :6379   │    │    :8080      │  │
│  │ pgdata   │    │          │    │ Spring Boot   │  │
│  │ volume   │    │          │    │ + React SPA   │  │
│  └──────────┘    └──────────┘    └───────────────┘  │
│       ▲               ▲              │    │          │
│       │               │              │    │          │
│       └───────────────┴──── depends ─┘    │          │
│                                           │          │
└───────────────────────────────────────────┼──────────┘
                                            │
                                     localhost:8080
                                     (Tarayici erisimi)
```

### Dockerfile — Multi-Stage Build

```dockerfile
# Stage 1: Frontend build (Node.js)
FROM node:20-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm install --legacy-peer-deps     # leaflet peer dep sorunu icin
COPY frontend/ ./
RUN npm run build                       # → /app/frontend/dist/

# Stage 2: Backend build (Maven)
FROM maven:3.9-eclipse-temurin-17 AS backend-build
WORKDIR /app
COPY pom.xml ./
RUN mvn dependency:go-offline -B        # Bagimliliklari once indir (cache layer)
COPY src/ ./src/
COPY --from=frontend-build /app/frontend/dist ./frontend/dist  # React build'i kopyala
RUN mvn package -DskipTests -B          # → /app/target/app.jar (React icinde gomulu)

# Stage 3: Runtime (minimal JRE)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=backend-build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Neden multi-stage?**
- Build araclari (Node, Maven, JDK) final image'da yok → kucuk image (~200MB vs ~1.5GB)
- React SPA, Spring Boot JAR icine gomulur → tek port (8080), ayri web server gereksiz
- Docker layer caching: `dependency:go-offline` satiri degismedikce tekrar indirilmez

### Calistirma

```bash
# Tum sistemi ayaga kaldir
docker-compose up --build

# Erisim
# Web UI:    http://localhost:8080
# Swagger:   http://localhost:8080/swagger-ui.html
# API:       http://localhost:8080/api/...
```

---

## API Endpoint Ozeti

| Method | Endpoint | Aciklama | Yetki |
|--------|----------|----------|-------|
| POST | /api/auth/login | JWT token al | Public |
| GET | /api/locations | Tum lokasyonlar | Admin |
| POST | /api/locations | Lokasyon ekle | Admin |
| PUT | /api/locations/{id} | Lokasyon guncelle | Admin |
| DELETE | /api/locations/{id} | Lokasyon sil | Admin |
| GET | /api/transportations | Tum ulasimlar | Admin |
| POST | /api/transportations | Ulasim ekle | Admin |
| PUT | /api/transportations/{id} | Ulasim guncelle | Admin |
| DELETE | /api/transportations/{id} | Ulasim sil | Admin |
| GET | /api/routes?origin=X&destination=Y&date=Z | Rota ara | Authenticated |

---

## @Transactional Kullanimi

### Nerede kullanildi?

| Service | Method | @Transactional | Neden |
|---------|--------|---------------|-------|
| LocationService | create, update, delete | Evet (method-level) | DB yazma islemi, atomik olmali |
| LocationService | findAll, findById | Hayir | Sadece okuma |
| TransportationService | create, update, delete | Evet (method-level) | DB yazma islemi |
| TransportationService | findAll, findById | Hayir | Sadece okuma |
| RouteService | findRoutes | Hayir | Sadece okuma + cache |

### Proxy Sorunu Neden Yok?

Spring `@Transactional` bir proxy pattern kullanir. Dısaridan cagri gelince proxy araya girer:
```
Controller → [PROXY] → Service.create()  ← Transaction CALISIR ✅
```

Sorun: Ayni sinif icinde bir method baska bir @Transactional methodu cagirir
(self-invocation):
```java
public void processOrder() {
    this.saveOrder();  // PROXY BYPASS! Transaction calismaz ❌
}
```

**Bizde bu sorun yok cunku:**
- create/update/delete birbirini cagirmiyor
- Private helper'lar (getLocationOrThrow) @Transactional degil
- Tum @Transactional methodlar Controller'dan cagriliyor → proxy duzgun devrede

---

## Karsilasilan Sorunlar ve Cozumleri

| Sorun | Neden | Cozum |
|-------|-------|-------|
| `MEMBER OF` JPQL hatasi | Hibernate 6 + JSONB uyumsuz | Native query: `operating_days @> CAST(:day AS jsonb)` |
| npm install basarisiz (Docker) | react-leaflet peer dep conflict | `--legacy-peer-deps` flag'i |
| react-leaflet runtime hata | react-leaflet v5 + React 18 uyumsuz | Vanilla Leaflet.js kullanimi |
| BCrypt hash uretimi | Seed data icin hash lazim | Python bcrypt ile uretildi |
