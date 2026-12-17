package com.odev.altingumustakip

// Anlik bir varligin (Altin, Gumus, Dolar, Euro) canli alis, satis ve gunluk degisim bilgisi
data class CanliVarlik(
    val alis: Double,
    val satis: Double,
    val degisimYuzde: Double
)

// Tum canli piyasa verilerini tek pakette tutar
data class CanliPiyasa(
    val guncellemeZamani: String,
    val altin: CanliVarlik,
    val gumus: CanliVarlik,
    val dolar: CanliVarlik,
    val euro: CanliVarlik
)

// Gunluk veya saatlik tek bir mum/veri noktasini tutan veri sinifi
data class GunlukVeri(
    val tarih: String,          // Gunlukte "2026-12-16", saatlikte "16.12 14:00"
    val ortalamaOnsUsd: Double,
    val enDusukOnsUsd: Double,
    val enYuksekOnsUsd: Double,
    val ortalamaGramTl: Double, // Kapanis / ortalama degeri (Close)
    val enDusukGramTl: Double,  // En dusuk deger (Low)
    val enYuksekGramTl: Double, // En yuksek deger (High)
    val degisimYuzdesi: Double?,
    val acilisGramTl: Double = ortalamaGramTl // Acilis degeri (Open)
)
