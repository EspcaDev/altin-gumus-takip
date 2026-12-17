# Altın & Gümüş Takip (Android / Kotlin)

Canlı altın, gümüş, dolar ve euro fiyatlarını takip etmeyi, geçmiş fiyat hareketlerini çizgi/mum grafik üzerinde incelemeyi ve varlık hesaplaması yapmayı sağlayan Android uygulaması.

## Özellikler

- **Canlı Piyasa Takibi:** Truncgil v4 serbest piyasa ve yedek (Yahoo / Gold-API) kaynaklarından HTTP GET ile güncel fiyat çekme, bağlantı hatasında otomatik yedek kaynağa geçiş.
- **Özel Grafik Bileşeni (`BasitGrafikView`):** Android `Canvas` üzerinde özel olarak yazılmış; yakınlaştırma (pinch-to-zoom), kaydırma (pan), çizgi/mum (OHLC) modu ve 5 günlük hareketli ortalama (`MA5`) destekli grafik.
- **Tam Ekran Grafik ve Geçmiş Veriler:** `TamEkranGrafikActivity` ve `RecyclerView` (`GecmisAdapter`) ile 1 saat, 7 gün, 14 gün ve 30 günlük fiyat geçmişi listeleme.
- **Varlık Hesaplama:** Güncel fiyatlar üzerinden eldeki altın/gümüş/döviz miktarının TL karşılığını hesaplama.

## Kullanılan Teknolojiler

- **Dil:** Kotlin
- **Platform:** Android SDK (`minSdk 24`, `targetSdk 35`)
- **Asenkron İşlemler:** Kotlin Coroutines (`Dispatchers.IO`, `lifecycleScope`)
- **Arayüz:** Material Design (`MaterialCardView`), `RecyclerView`, `SwipeRefreshLayout`, Custom `View` (`Canvas`)
- **Ağ:** `HttpURLConnection` + `org.json`

## Kurulum

1. Depoyu klonlayın veya indirin.
2. **Android Studio** ile açıp Gradle senkronizasyonunun tamamlanmasını bekleyin.
3. Emülatör veya fiziksel Android cihazda çalıştırın.
