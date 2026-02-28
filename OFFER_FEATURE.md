# Kampanya ve Fiyatlandirma Ozelligi (Offer & Pricing Feature)

## Genel Bakis

Rota arama sistemi ilk versiyonunda sadece "nereden nereye hangi gunde gidilebilir" sorusuna cevap veriyordu. Ancak gercek bir ulasim sisteminde kullanicilarin en cok merak ettigi sey **fiyat**. Bu feature ile:

- Her ulasim bacagina (transportation) **sirket adi** ve **fiyat** bilgisi eklendi
- **Kampanya/teklif (offer) sistemi** kuruldu: belirli rotalara, ulasim tiplerine veya global olarak indirim uygulanabiliyor
- Rota arama sonuclarina **fiyat hesaplamasi** ve **kampanya eslestirme** mantigi eklendi
- Admin paneline **Offers CRUD sayfasi** eklendi
- Frontend'te fiyat ve kampanya bilgileri gorsel olarak gosteriliyor

### Ekran Goruntuleri

**Rota Arama — Kampanyali Fiyatlar:**
![Rota Arama Sonuclari](docs/offer-routes.png)

**Rota Detay — Bacak Bazli Fiyat ve Kampanya Bilgisi:**
![Rota Detaylari](docs/offer-route-details.png)

**Kampanya Yonetimi (Admin):**
![Kampanya Yonetimi](docs/offer-management.png)

---

## Backend Degisiklikleri

### Yeni Entity: `Offer`

| Alan | Tip | Aciklama |
|------|-----|----------|
| id | Long (PK) | Otomatik artan |
| title | String | Kampanya adi (orn: "Erken Rezervasyon Ucus Firsati") |
| description | String | Detayli aciklama (opsiyonel) |
| originLocation | Location (FK) | Hedef kalkis noktasi (null = tum kalkislar) |
| destinationLocation | Location (FK) | Hedef varis noktasi (null = tum varislar) |
| transportationType | TransportationType | Hedef ulasim tipi (null = tum tipler) |
| discountPercentage | BigDecimal(5,2) | Indirim yuzdesi (0.01 - 100.00) |
| validFrom | LocalDate | Kampanya baslangic tarihi |
| validTo | LocalDate | Kampanya bitis tarihi |
| active | Boolean | Admin tarafindan aktif/pasif yapilabilir |

**Nullable alan mantigi:** NULL deger "hepsini kapsa" anlamina gelir. Bu sayede tek bir kampanya ile "tum otobus transferlerinde %15 indirim" gibi genis kapsamli teklifler tanimlanabilir.

### Guncellenen Entity: `Transportation`

Iki yeni alan eklendi:

| Alan | Tip | Aciklama |
|------|-----|----------|
| company | String | Operator/sirket adi (orn: "National Airlines", "Metro Bus Co") |
| price | BigDecimal(10,2) | Bacak fiyati |

### Sirket Bazli Duplicate Validasyonu

Transportation olusturma ve guncelleme islemlerinde **origin + destination + type + company** dortlusu uzerinden benzersizlik kontrolu yapilir. Bu sayede ayni rotada ayni tipte birden fazla sirket tanımlanabilir:

```
CCIST → IST, BUS, Metro Bus Co   → OK (ilk kayit)
CCIST → IST, BUS, Ahmet Turizm  → OK (farkli sirket, izin verilir)
CCIST → IST, BUS, Metro Bus Co   → HATA 409 (ayni dortlu, duplicate)
```

Bu yaklasim gercek hayati yansitir: ayni guzergahta birden fazla otobus sirketi veya havayolu calismaktadir. Rota arama motoru tum sirketlerin seferlerini degerlendirir ve kullaniciya daha fazla alternatif sunar.

### Guncellenen Response DTO'lari

**RouteLegResponse** — yeni alanlar:
- `company`: Opertor adi
- `price`: Orijinal fiyat
- `discountedPrice`: Kampanya sonrasi fiyat (kampanya yoksa null)
- `discountPercentage`: Uygulanan indirim yuzdesi (kampanya yoksa null)
- `offerTitle`: Uygulanan kampanya adi (kampanya yoksa null)

**RouteResponse** — yeni alanlar:
- `totalPrice`: Tum bacaklarin fiyat toplami
- `totalDiscountedPrice`: Indirimli fiyat toplami (kampanya yoksa null)
- `hasOffer`: Herhangi bir bacakta kampanya var mi? (boolean)

---

## Kampanya Eslestirme Mantigi

Rota hesaplamasi sirasinda her bacak aktif kampanyalara karsi kontrol edilir:

```
1. Aktif kampanyalari sorgula:
   - validFrom <= aramaTarihi <= validTo
   - active = true
   - (kampanya.origin = bacak.origin VEYA kampanya.origin IS NULL)
   - (kampanya.destination = bacak.destination VEYA kampanya.destination IS NULL)
   - (kampanya.type = bacak.type VEYA kampanya.type IS NULL)

2. Birden fazla kampanya eslesirse → en yuksek indirim yuzdeli olan uygulanir
   (Kampanyalar birlestirilmez/stack edilmez)

3. Hesaplama: indirimli_fiyat = fiyat × (1 - indirim_yuzdesi / 100)

4. Tum bacak fiyatlari toplanarak totalPrice ve totalDiscountedPrice hesaplanir
```

### Kampanya Esneklik Matrisi

| origin | destination | type | Kapsam |
|--------|-------------|------|--------|
| IST | LHR | FLIGHT | Sadece IST→LHR ucuslari |
| IST | NULL | FLIGHT | IST'den kalkan tum ucuslar |
| NULL | LHR | NULL | LHR'ye giden tum ulasimlar |
| NULL | NULL | BUS | Tum otobus transferleri |
| NULL | NULL | NULL | Her sey (global kampanya) |

---

## API Endpointleri

### Offer CRUD (Sadece Admin)

| Method | Endpoint | Aciklama |
|--------|----------|----------|
| GET | `/api/offers` | Tum kampanyalari listele |
| GET | `/api/offers/{id}` | ID ile kampanya getir |
| GET | `/api/offers/active` | Aktif kampanyalari listele (tum kullanicilar) |
| POST | `/api/offers` | Yeni kampanya olustur |
| PUT | `/api/offers/{id}` | Kampanyayi guncelle |
| PATCH | `/api/offers/{id}/toggle` | Kampanyayi aktif/pasif yap |
| DELETE | `/api/offers/{id}` | Kampanyayi sil |

### Ornek Request Body

```json
{
  "title": "Erken Rezervasyon Ucus Firsati",
  "description": "IST-LHR ucuslarinda %20 indirim",
  "originLocationId": 1,
  "destinationLocationId": 3,
  "transportationType": "FLIGHT",
  "discountPercentage": 20.00,
  "validFrom": "2026-01-01",
  "validTo": "2026-06-30"
}
```

### Ornek Rota Arama Yaniti (Kampanyali)

```json
{
  "origin": "CCIST",
  "destination": "WEMBL",
  "totalPrice": 491.00,
  "totalDiscountedPrice": 400.10,
  "hasOffer": true,
  "legs": [
    {
      "originLocationCode": "CCIST",
      "destinationLocationCode": "IST",
      "transportationType": "UBER",
      "company": "City Rides",
      "price": 35.00,
      "discountedPrice": null,
      "discountPercentage": null,
      "offerTitle": null
    },
    {
      "originLocationCode": "IST",
      "destinationLocationCode": "LHR",
      "transportationType": "FLIGHT",
      "company": "National Airlines",
      "price": 450.00,
      "discountedPrice": 360.00,
      "discountPercentage": 20.00,
      "offerTitle": "Early Bird Flight Deal"
    },
    {
      "originLocationCode": "LHR",
      "destinationLocationCode": "WEMBL",
      "transportationType": "BUS",
      "company": "London Transit",
      "price": 6.00,
      "discountedPrice": 5.10,
      "discountPercentage": 15.00,
      "offerTitle": "Weekend Bus Special"
    }
  ]
}
```

---

## Veritabani Migration

`004-add-offers-and-pricing.xml` dosyasi 4 changeset icerir:

1. **Kolon ekleme** — `transportations` tablosuna `company` (varchar) ve `price` (decimal)
2. **Tablo olusturma** — `offers` tablosu, FK constraint'leri ile
3. **Fiyat seed** — Mevcut 15 transportation icin sirket adi ve fiyat
4. **Ornek kampanyalar** — 4 kampanya (2 aktif, 1 gelecek tarihli, 1 suresi dolmus/pasif)

---

## Test Kapsamasi

### Unit Testler (JUnit 5 + Mockito)

Offer ozelligi icin `RouteServiceTest` sinifina 6 yeni test eklendi:

| Test Adi | Ne Dogruluyor |
|----------|---------------|
| `pricedLegs_returnsTotalPrice` | Kampanya olmadan toplam fiyat hesaplamasi |
| `matchingOffer_appliesDiscount` | Tek bir kampanyanin dogru indirim uygulamasi |
| `multipleOffers_bestDiscountApplied` | Birden fazla kampanya eslestiginde en yuksek indirimin secilmesi |
| `offerOnOneLeg_partialDiscount` | Sadece bir bacakta kampanya: ucusta indirim, otobuste tam fiyat |
| `companyAndPrice_includedInLeg` | Sirket adi ve fiyat bilgisinin response'ta yer almasi |
| `noPriceSet_returnsZeroTotal` | Fiyati null olan bacaklarin sifir olarak islenmesi |

Test altyapisi:
- `OfferRepository` mock'landi (`@Mock`)
- `buildOffer()` helper metodu ile test offer'lari olusturuldu
- `buildTransportation()` overload'u ile company/price parametreleri eklendi
- Strict stubbing: her bacak icin eslesen offer sorgusu ayri ayri stub'landi

**TransportationServiceTest** — Sirket bazli duplicate validasyonu icin 8 yeni test:

| Test Adi | Ne Dogruluyor |
|----------|---------------|
| `create_sameRouteAndType_differentCompany_success` | Ayni rota+tip, farkli sirket → izin verilir |
| `create_sameRouteTypeAndCompany_throwsDuplicate` | Ayni rota+tip+sirket → DuplicateResourceException |
| `update_duplicateWithAnotherRecord_throwsDuplicate` | Update'te baska kayitla cakisma → hata |
| `update_sameRecord_allowed` | Kendi kaydini guncelleme → izin verilir |
| `create_withCompanyAndPrice_success` | Company ve price ile basarili olusturma |
| `create_originNotFound_throws` | Olmayan origin → ResourceNotFoundException |
| `delete_notFound_throws` | Olmayan kayit silme → ResourceNotFoundException |
| `delete_existing_success` | Var olan kayit silme → basarili |

**Toplam: 43 test (29 mevcut + 6 offer + 8 transportation), hepsi basarili.**

### E2E Testler (Playwright MCP)

Tarayici uzerinden yapilan ucan uca testler:

| # | Test | Sonuc |
|---|------|-------|
| 1 | Admin login → sidebar'da Offers menusu gorunuyor | PASSED |
| 2 | Offers sayfasi aciliyor, 4 seed kampanya listeleniyor | PASSED |
| 3 | Yeni kampanya olusturma (title, type, discount, tarih) | PASSED |
| 4 | Kampanya toggle (aktif/pasif gecisi) | PASSED |
| 5 | Kampanya duzenleme (title degistirme + Update) | PASSED |
| 6 | Kampanya silme (Popconfirm + OK) | PASSED |
| 7 | Transportations sayfasinda Company ve Price kolonlari gorunuyor | PASSED |
| 8 | Route search: fiyat ve kampanya bilgisi tabloda gorunuyor (ustu cizili orijinal, kirmizi indirimli, DEAL etiketi) | PASSED |
| 9 | Route details drawer: bacak bazli fiyat, sirket adi, kampanya adi | PASSED |
| 10 | Agency login → sidebar'da Offers menusu GORUNMUYOR (guvenlik) | PASSED |
| 11 | Agency route search: fiyat ve kampanya bilgisi gorunuyor | PASSED |
| 12 | Tum offer'lar kapatildiginda: sadece duz fiyat, indirim yok, DEAL etiketi yok | PASSED |
| 13 | Offer'lar tekrar acildiginda: indirimli fiyatlar geri geliyor | PASSED |
| 14 | Ayni rota+tip+company ile transportation olusturma → 409 duplicate hatasi | PASSED |
| 15 | Ayni rota+tip, farkli company ile transportation olusturma → basarili | PASSED |
| 16 | Yeni sirketin rotalari rota aramasinda gorunuyor (11 → 14 rota) | PASSED |
| 17 | Temizlik: test verisi silinip orijinal duruma donuldu | PASSED |

---

## Frontend Degisiklikleri

### Yeni Sayfa: `OffersPage.tsx`
- Kampanya CRUD tablosu (Ant Design Table + Modal)
- Title, description, origin/destination (dropdown), transportation type, discount %, tarih araligi formu
- Switch ile aktif/pasif toggle
- Nullable alanlar icin "All" etiketi
- Indirim yuzdeleri kirmizi bold olarak gosteriliyor

### Guncellenen Sayfa: `TransportationsPage.tsx`
- Tabloya **Company** ve **Price** kolonlari eklendi
- Formda **Company** (text input) ve **Price** (number input) alanlari eklendi
- Fiyat `$450.00` formatinda gosteriliyor

### Guncellenen Sayfa: `RoutesPage.tsx`
- Tablo: **Price** kolonu eklendi (kampanya varsa ustu cizili orijinal + kirmizi indirimli)
- Tablo: **Offer** kolonu eklendi (DEAL etiketi)
- Drawer: **Total Price** karti eklendi (kampanyali/kampanyasiz goruntu)
- Drawer: Her bacakta sirket adi, fiyat, kampanya detayi gosteriliyor

### Diger Degisiklikler
- `types/index.ts` — Offer interface, Transportation'a company/price, RouteLeg/Route'a fiyat alanlari
- `api/index.ts` — Offer CRUD endpointleri, transportation'a company/price
- `App.tsx` — `/offers` route eklendi
- `AppLayout.tsx` — Sidebar'a Offers (GiftOutlined) menu itemi eklendi

---

## Dosya Listesi

### Yeni Dosyalar (Backend)
- `entity/Offer.java` — JPA entity
- `dto/request/OfferRequest.java` — Validasyonlu request DTO
- `dto/response/OfferResponse.java` — Response DTO + `from()` mapper
- `repository/OfferRepository.java` — JPQL sorgusu ile kampanya eslestirme
- `service/OfferService.java` — CRUD + toggleActive + tarih validasyonu
- `controller/OfferController.java` — REST endpointleri + Swagger
- `db/changelog/004-add-offers-and-pricing.xml` — Liquibase migration

### Yeni Dosyalar (Frontend)
- `pages/OffersPage.tsx` — Kampanya yonetim sayfasi

### Degistirilen Dosyalar (Backend)
- `entity/Transportation.java` — company, price alanlari
- `dto/request/TransportationRequest.java` — company, price
- `dto/response/TransportationResponse.java` — company, price
- `dto/response/RouteLegResponse.java` — fiyat + kampanya alanlari
- `dto/response/RouteResponse.java` — totalPrice, totalDiscountedPrice, hasOffer
- `service/TransportationService.java` — company, price mapping
- `service/RouteService.java` — kampanya eslestirme + fiyat hesaplama
- `config/SecurityConfig.java` — offer endpointleri icin yetkilendirme + CORS PATCH
- `config/SpaForwardingController.java` — /offers path forwarding
- `db/changelog/db.changelog-master.xml` — 004 migration dahil edildi
- `RouteServiceTest.java` — OfferRepository mock + 6 yeni test
- `TransportationServiceTest.java` — Sirket bazli duplicate validasyon testleri (8 test)
- `repository/TransportationRepository.java` — Company dahil duplicate kontrol metodlari

### Degistirilen Dosyalar (Frontend)
- `types/index.ts` — Offer interface, fiyat alanlari
- `api/index.ts` — Offer CRUD endpointleri
- `App.tsx` — /offers route
- `components/AppLayout.tsx` — Offers menu itemi
- `pages/TransportationsPage.tsx` — company, price kolon ve form alanlari
- `pages/RoutesPage.tsx` — fiyat/kampanya gosterimi

---

## Mimari Kararlar

1. **Nullable offer alanlari** — NULL = "hepsini kapsa". Global kampanyalar icin maksimum esneklik saglar.

2. **En iyi kampanya kazanir** — Birden fazla kampanya eslestiginde en yuksek indirimli olan uygulanir. Kampanyalar stack edilmez. Havayolu sektorunde standart yaklasim budur.

3. **Fiyat Transportation uzerinde** — Her transportation'in bir fiyati var. Ayni rotada farkli operatorler varsa company alani ile ayirt edilir.

4. **Cache invalidation** — Kampanya CRUD islemleri route cache'ini temizler (`@CacheEvict`) cunku kampanyalar rota yanit fiyatlarini etkiler.

5. **PATCH /toggle** — Kampanyayi aktif/pasif yapmak icin ayri endpoint. Tam update payload'i gondermek gerekmez.

6. **Guvenlik** — Kampanya CRUD sadece ADMIN, aktif kampanya listesi tum authenticated kullanicilar icin erisime acik.

7. **Sirket bazli duplicate kontrolu** — Ayni origin+destination+type+company dortlusu tekrarlanamaz, ancak farkli sirketler ayni rotada ayni tipte hizmet verebilir. Gercek hayatta ayni hatta birden fazla otobus sirketi veya havayolu calismaktadir.
