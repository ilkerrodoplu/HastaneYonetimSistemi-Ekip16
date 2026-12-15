# Hastane Randevu Yönetim Sistemi (PRJ-3)

Hastaların çevrim içi randevu aldığı, doktorların takvimlerini ve muayene notlarını yönettiği, hastane çalışanlarının kayıtları ve randevuları düzenlediği web uygulaması. Yazılım Mimarisi dersi projesi.

**Teknolojiler:** Java 17, Spring Boot 4.1.2, Spring Security, Spring Data JPA (Hibernate), SQLite, Thymeleaf, Bootstrap 5.

## Çalıştırma

Gerekenler: JDK 17 veya üzeri. Ayrı bir veritabanı sunucusu gerekmez.

1. Proje kökündeki `.env.example` dosyasını `.env` adıyla kopyalayın ve doldurun:

   | Anahtar | Ne için |
   | --- | --- |
   | `HASTANE_ILK_ADMIN_EPOSTA` | İlk süper adminin e-postası. Açılışta hesabı oluşturulur, geçici şifresi bu adrese gider. |
   | `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | E-posta gönderimi. Gmail için `smtp.gmail.com`, `587` ve Google hesabında üretilen uygulama şifresi. |

   SMTP boş bırakılırsa uygulama çalışır ama e-posta, dolayısıyla geçici şifre de gitmez.

2. IntelliJ IDEA'da projeyi açıp `HastaneUygulamasi` sınıfını çalıştırın ya da komut satırında (Maven kuruluysa): `mvn spring-boot:run`
3. Tarayıcıda <http://localhost:8080> adresini açın.
4. İlk admin, e-postasına gelen geçici şifreyle girip kendi şifresini belirler. Ardından sırasıyla branş, poliklinik, doktor ve çalışma saati tanımlar. Hastalar `/kayit` sayfasından kendileri kayıt olur.

Testler: `mvn test` (kendi veritabanını `target/test.db` içinde kullanır, `.env` dosyasını okumaz).

## Roller

| Rol | Yapabildikleri |
| --- | --- |
| **Hasta** | Kayıt, profil, doktor arama, uygun saatlerden randevu alma, randevu saatini değiştirme ve iptal (24 saat öncesine kadar), geçmiş randevular ve muayene notları, bildirimler |
| **Doktor** | Günlük ve haftalık takvim, kendi hastalarının randevu bilgisi, geldi / gelmedi / tamamlandı işaretleme, muayene notu, izin talebi, branş, poliklinik ve çalışma saatlerini görme |
| **Personel (banko)** | Hasta kaydı, hasta ve doktor arama, bankodan randevu verme, randevuları tarih aralığı, doktor, hasta ve duruma göre listeleme |
| **Admin** | Doktor, personel ve hasta kayıtları, branş, poliklinik ve çalışma takvimi, randevu onayı, iptali ve saat değişikliği, izin onayı, doktor yoğunluğu |
| **Süper Admin** | Admin yetkileri + admin ekleme ve kaldırma |

### Yönergedeki "Personel" = banko personeli + admin

Yönerge, hastane çalışanlarının bütün işlerini tek bir "Personel" rolünde toplar. Bu projede rol bilerek ikiye ayrıldı: bankoda hastayla ilgilenen çalışanın doktor hesabı açması, çalışma takvimini değiştirmesi ya da randevu iptal etmesi gerekmez. Yönergedeki işlerin karşılığı:

| Yönergede "Personel" | Bu sistemde kim yapar | Ekran |
| --- | --- | --- |
| Hasta kaydı oluşturma | Personel (banko) ve Admin | `/personel/hastalar/yeni`, `/admin/hastalar/yeni` |
| Hasta kaydını düzeltme, pasife alma | Admin | `/admin/hastalar` |
| Doktor kaydı yönetimi | Admin | `/admin/doktorlar` |
| Branş ve poliklinik tanımlama | Admin | `/admin/branslar`, `/admin/poliklinikler` |
| Çalışma takvimi tanımlama | Admin | `/admin/doktorlar/{id}/calisma-saatleri` |
| Hasta ve doktor arama | Personel ve Admin | `/personel/hastalar`, `/personel/randevu-ver`, `/admin/hastalar`, `/admin/doktorlar` |
| Randevuları tarih aralığı, doktor ve hastaya göre listeleme | Personel ve Admin | `/personel`, `/admin/randevular` |
| Doktorun uygun saatlerini görme, bankodan randevu verme | Personel | `/personel/randevu-ver` |
| Doktor yoğunluğu | Admin | `/admin/yogunluk` |
| Randevu saatini güncelleme, iptal | Admin | `/admin/randevular` |

## İş kuralları

- Aynı doktora çakışan randevu verilmez; çalışma saati dışına, onaylı izin süresine ve 30 günden ileriye randevu alınamaz.
- Randevu süresi branşa göre belirlenir. Boş saatler saklanmaz, randevulardan hesaplanır: iptal edilen ya da başka saate taşınan randevunun eski saati hemen boşalır.
- Online randevu "Onay bekliyor" durumunda açılır ve en az 12 saat sonrası için alınabilir. Bankodan verilen randevu doğrudan "Planlandı" olur.
- Hasta, randevusunu 24 saat öncesine kadar iptal edebilir veya aynı doktorda başka bir saate taşıyabilir. Onaylı randevunun saatini hasta değiştirirse randevu yeniden onaya düşer.
- Hasta yalnızca kendi kayıtlarını, doktor yalnızca kendi randevularını görür. Şikâyet ve muayene notlarını personel ve admin göremez.

## Tasarım desenleri

| Desen | Nerede | Çözdüğü sorun |
| --- | --- | --- |
| Singleton | `config/VeritabaniBaglantisi`, `config/RandevuKurallari` | Tek veritabanı bağlantı kaynağı (SQLite tek yazıcıdır) ve tek yerden okunan kurallar |
| State | `entity/durum/RandevuDurumu` ve 7 durum | Her durumda yalnızca izin verilen işlem yapılır |
| Observer | `service/olay` | Randevu değişince bildirim ve işlem kaydı kendiliğinden oluşur |
| Abstract Factory | `service/bildirim` | E-posta ve uygulama içi bildirim aileleri |
| Chain of Responsibility | `service/kural` | Randevu kuralları sırayla denetlenir |
| Strategy | `service/kanal` | Online ve banko randevusunun farklı kuralları |
| Facade | `service/RandevuFacade` | Controller'ların randevu işlemleri için tek giriş noktası |

Abstract sınıflar: `Kullanici`, `RandevuDurumu`, `BildirimFabrikasi`, `KuralKontrol`.

## Veritabanı

Veriler proje kökündeki `hastane.db` dosyasındadır; şema `src/main/resources/schema.sql` içinde. Dosya depoya girmez, ilk açılışta boş olarak oluşur.

Tarih sütunları SQL'in kendi türleridir: `DATE` (`2026-12-13`), `TIME` (`09:00:00`), `TIMESTAMP` (`2026-12-13 09:00:00`).

Uygulama açılırken "Veritabanı dosyası eski tarih biçiminde" hatası verirse uygulamayı durdurun, `hastane.db` dosyasını silin ya da adını değiştirin ve yeniden başlatın.

## Belgeler

- [docs/TASARIM.md](docs/TASARIM.md): kararlar, kurallar, sınıf yapısı, veri modeli
- [docs/EKRANLAR.md](docs/EKRANLAR.md): sayfalar, adresler, parametreler
