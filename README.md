# Hesaplaşma

Arkadaş grupları için ortak harcama bölüştürücü Android uygulaması. Harcamaları gir, kimin kime ne kadar ödeyeceğini gör, özeti WhatsApp'ta paylaş.

Çevrimdışı çalışır, hesap açmak gerekmez, internet izni istemez.

<p>
  <img src="docs/harcamalar.png" width="19%" alt="Harcama listesi">
  <img src="docs/ekle.png" width="19%" alt="Harcama ekleme ekranı">
  <img src="docs/bakiyeler.png" width="19%" alt="Kişilerin bakiyeleri">
  <img src="docs/hesaplas.png" width="19%" alt="Kim kime ne ödeyecek listesi">
  <img src="docs/koyu.png" width="19%" alt="Koyu tema">
</p>

## Kurulum

[Releases](../../releases/latest) sayfasından `Hesaplasma.apk` dosyasını telefonuna indirip aç. Android 8.0 veya üstü gerekir.

## Özellikler

- Birden fazla grup; sonradan kişi ekleme, silme ve ad değiştirme
- Üç bölüşüm tipi: eşit, kişi başı tutar, yüzde
- Kişi başı net bakiye
- Borçları kapatan sade transfer listesi ve "Ödendi" ile ödeme kaydı
- Özeti WhatsApp'ta paylaşma veya kopyalama
- Sistem ayarına uyan açık ve koyu tema

## Nasıl hesaplıyor?

Para her yerde **kuruş cinsinden tamsayı** olarak tutulur. Bölününce artan kuruşlar listedeki sırayla dağıtılır: 100,00 ₺ üç kişiye 33,34 + 33,33 + 33,33 olarak bölünür.

Hesaplaşmada en büyük borçlu en büyük alacaklıyla eşleştirilir ve herkes sıfırlanana kadar tekrarlanır. Örnek:

- Ahmet 900 ₺ ödedi (Ahmet, Berk, Elif arasında eşit)
- Berk 300 ₺ ödedi (Berk ve Elif arasında eşit)

| Kişi | Bakiye |
|---|---|
| Ahmet | +600,00 ₺ |
| Berk | −150,00 ₺ |
| Elif | −450,00 ₺ |

Sonuç: **Elif → Ahmet 450,00 ₺**, **Berk → Ahmet 150,00 ₺**

## Derleme

Saf Java ve Android SDK ile yazıldı; Gradle ve harici kütüphane yok. Windows'ta Android Studio ve bir Android SDK kurulu olması yeterli:

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

Betik önce testleri çalıştırır, hata yoksa `Hesaplasma.apk` dosyasını üretir. İlk derlemede `hesaplasma.keystore` adında bir imza anahtarı oluşturur. Bu dosya repoya girmez; başka bir anahtarla imzalanan sürüm, telefondaki uygulamanın üstüne güncelleme olarak kurulamaz.

## Dosya yapısı

Hepsi `app/src/main/java/com/hesaplasma/` altında:

| Dosya | Görevi |
|---|---|
| `Money` | Kuruş ↔ Türkçe tutar dönüşümü |
| `Model` | Grup, kişi, harcama ve ödeme sınıfları |
| `Ledger` | Bölüşüm, bakiye ve hesaplaşma kuralları |
| `Store` | Telefonda kalıcı kayıt (JSON) |
| `MainActivity`, `Screen`, `Ui` | Gezinme ve ortak arayüz parçaları |
| `HomeScreen`, `GroupScreen`, `GroupEditScreen`, `ExpenseScreen` | Ekranlar |

Testler: `app/src/test/java/com/hesaplasma/LedgerTest.java`
