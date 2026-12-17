package com.odev.altingumustakip

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Internetten canli piyasa fiyatlarini (Altin, Gumus, Dolar, Euro)
// ve gecmis gunluk / saatlik grafik verilerini ceken yardimci sinif
object ApiIslemleri {

    // 1 Troy Ons yaklasik 31.1035 grama esittir
    private const val ONS_GRAM = 31.1035

    // Onbellek kullanmadan HTTP GET istegi atar (baglanti koparsa 1 kez daha dener)
    private fun jsonGetir(adres: String, zamanDamgasiEkle: Boolean = true): String {
        var sonHata: Exception? = null
        for (deneme in 1..2) {
            val istekAdresi = if (zamanDamgasiEkle) {
                val ayirici = if (adres.contains("?")) "&" else "?"
                "${adres}${ayirici}_t=${System.currentTimeMillis()}"
            } else {
                adres
            }

            val baglanti = URL(istekAdresi).openConnection() as HttpURLConnection
            baglanti.requestMethod = "GET"
            baglanti.useCaches = false
            baglanti.setRequestProperty("Cache-Control", "no-cache, no-store")
            baglanti.setRequestProperty("Pragma", "no-cache")
            baglanti.setRequestProperty("User-Agent", "Mozilla/5.0")
            baglanti.setRequestProperty("Connection", "close")
            baglanti.connectTimeout = 8000
            baglanti.readTimeout = 8000

            try {
                if (baglanti.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("Sunucu hatasi: ${baglanti.responseCode}")
                }
                return baglanti.inputStream.bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                sonHata = e
                if (deneme == 1) {
                    try { Thread.sleep(350) } catch (_: InterruptedException) {}
                }
            } finally {
                baglanti.disconnect()
            }
        }
        throw sonHata ?: Exception("Baglanti kurulamadi")
    }

    // Canli piyasa verilerini ceker.
    // 1. kaynak: finans.truncgil.com (Turkiye serbest piyasa)
    // Eger sunucu baglantiyi kapatirsa otomatik olarak yedek kaynaklara (Yahoo + Gold-API) gecer.
    fun canliPiyasaGetir(): CanliPiyasa {
        // 1. Deneme: Turkiye serbest piyasa (Truncgil v4)
        val truncgilSonuc = runCatching { truncgilV4Getir() }.getOrNull()
        if (truncgilSonuc != null) return truncgilSonuc

        // 2. Deneme: Yedek global canli kaynaklar (Yahoo Finance + Gold-API / ER-API)
        return yedekCanliPiyasaGetir()
    }

    private fun truncgilV4Getir(): CanliPiyasa {
        val yanit = jsonGetir("https://finans.truncgil.com/v4/today.json", zamanDamgasiEkle = false)
        val json = JSONObject(yanit)
        val guncelleme = json.optString("Update_Date", "")

        fun oku(anahtar: String): CanliVarlik {
            val obj = json.getJSONObject(anahtar)
            val alis = obj.optDouble("Buying", 0.0)
            val satis = obj.optDouble("Selling", 0.0)
            if (satis <= 0.0) throw Exception("$anahtar bos")
            return CanliVarlik(
                alis = if (alis > 0.0) alis else satis,
                satis = satis,
                degisimYuzde = obj.optDouble("Change", 0.0)
            )
        }

        return CanliPiyasa(
            guncellemeZamani = guncelleme,
            altin = oku("GRA"),
            gumus = oku("GUMUS"),
            dolar = oku("USD"),
            euro = oku("EUR")
        )
    }

    // Birincil sunucu yanit vermezse canli doviz ve altin/gumus fiyatlarini yedekten hesaplar
    private fun yedekCanliPiyasaGetir(): CanliPiyasa {
        val (usdKur, usdDegisim) = yahooAnlikFiyat("TRY=X") ?: erApiDoviz("USD")
        val (eurKur, eurDegisim) = yahooAnlikFiyat("EURTRY=X") ?: erApiDoviz("EUR")

        val xauOns = goldApiOns("XAU")
        val xagOns = goldApiOns("XAG")

        val altinGram = (xauOns / ONS_GRAM) * usdKur
        val gumusGram = (xagOns / ONS_GRAM) * usdKur

        val saat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        return CanliPiyasa(
            guncellemeZamani = saat,
            altin = CanliVarlik(alis = altinGram, satis = altinGram, degisimYuzde = 0.0),
            gumus = CanliVarlik(alis = gumusGram, satis = gumusGram, degisimYuzde = 0.0),
            dolar = CanliVarlik(alis = usdKur, satis = usdKur, degisimYuzde = usdDegisim),
            euro = CanliVarlik(alis = eurKur, satis = eurKur, degisimYuzde = eurDegisim)
        )
    }

    private fun yahooAnlikFiyat(sembol: String): Pair<Double, Double>? {
        return runCatching {
            val yanit = jsonGetir(
                "https://query1.finance.yahoo.com/v8/finance/chart/$sembol?interval=1m&range=1d",
                zamanDamgasiEkle = false
            )
            val meta = JSONObject(yanit)
                .getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
                .getJSONObject("meta")
            val fiyat = meta.getDouble("regularMarketPrice")
            val onceki = meta.optDouble("chartPreviousClose", fiyat)
            val degisim = if (onceki > 0) ((fiyat - onceki) / onceki) * 100.0 else 0.0
            Pair(fiyat, degisim)
        }.getOrNull()
    }

    private fun erApiDoviz(birim: String): Pair<Double, Double> {
        val yanit = jsonGetir("https://open.er-api.com/v6/latest/USD", zamanDamgasiEkle = false)
        val kurlar = JSONObject(yanit).getJSONObject("rates")
        val usdTry = kurlar.getDouble("TRY")
        val fiyat = if (birim == "USD") usdTry else usdTry / kurlar.getDouble("EUR")
        return Pair(fiyat, 0.0)
    }

    private fun goldApiOns(sembol: String): Double {
        val yanit = jsonGetir("https://api.gold-api.com/price/$sembol", zamanDamgasiEkle = false)
        return JSONObject(yanit).getDouble("price")
    }

    // Altin (XAU) veya Gumus (XAG) icin gecmis gunluk verileri ceker
    fun gecmisMetalGetir(
        sembol: String,
        gunSayisi: Int,
        dolarKuru: Double,
        canliGramTl: Double
    ): List<GunlukVeri> {
        val adres = "https://alyawmgold.com/api/v1/history?metal=$sembol&interval=daily&limit=$gunSayisi"
        val veriDizisi = JSONObject(jsonGetir(adres, zamanDamgasiEkle = false)).getJSONArray("data")

        val liste = mutableListOf<GunlukVeri>()
        var oncekiOrtalama: Double? = null

        for (i in 0 until veriDizisi.length()) {
            val satir = veriDizisi.getJSONObject(i)
            val tarih = satir.getString("date")
            val enDusukUsd = satir.getDouble("minimum")
            val ortalamaUsd = satir.getDouble("average")
            val enYuksekUsd = satir.getDouble("maximum")

            val degisim = if (oncekiOrtalama != null && oncekiOrtalama > 0) {
                ((ortalamaUsd - oncekiOrtalama) / oncekiOrtalama) * 100.0
            } else null

            val acilisTl = if (oncekiOrtalama != null) {
                (oncekiOrtalama / ONS_GRAM) * dolarKuru
            } else {
                (ortalamaUsd / ONS_GRAM) * dolarKuru
            }
            oncekiOrtalama = ortalamaUsd

            liste.add(
                GunlukVeri(
                    tarih = tarih,
                    ortalamaOnsUsd = ortalamaUsd,
                    enDusukOnsUsd = enDusukUsd,
                    enYuksekOnsUsd = enYuksekUsd,
                    ortalamaGramTl = (ortalamaUsd / ONS_GRAM) * dolarKuru,
                    enDusukGramTl = (enDusukUsd / ONS_GRAM) * dolarKuru,
                    enYuksekGramTl = (enYuksekUsd / ONS_GRAM) * dolarKuru,
                    degisimYuzdesi = degisim,
                    acilisGramTl = acilisTl
                )
            )
        }

        if (liste.isNotEmpty() && canliGramTl > 0) {
            val son = liste.last()
            liste[liste.lastIndex] = son.copy(
                ortalamaGramTl = canliGramTl,
                enDusukGramTl = minOf(son.enDusukGramTl, canliGramTl),
                enYuksekGramTl = maxOf(son.enYuksekGramTl, canliGramTl)
            )
        }

        return liste.reversed()
    }

    // Dolar veya Euro icin gecmis gunluk TL kurlarini ceker
    fun gecmisDovizGetir(
        paraBirimi: String,
        gunSayisi: Int,
        canliKur: Double
    ): List<GunlukVeri> {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val takvim = Calendar.getInstance()
        val bugun = format.format(takvim.time)
        takvim.add(Calendar.DAY_OF_YEAR, -50)
        val baslangic = format.format(takvim.time)

        val adres = "https://api.frankfurter.app/$baslangic..$bugun?from=$paraBirimi&to=TRY"
        val kurlarObj = JSONObject(jsonGetir(adres, zamanDamgasiEkle = false)).getJSONObject("rates")

        val tarihler = mutableListOf<String>()
        val keys = kurlarObj.keys()
        while (keys.hasNext()) tarihler.add(keys.next())
        tarihler.sort()

        val liste = mutableListOf<GunlukVeri>()
        var oncekiDeger: Double? = null

        for (tarih in tarihler) {
            val kur = kurlarObj.getJSONObject(tarih).getDouble("TRY")
            val degisim = if (oncekiDeger != null && oncekiDeger > 0) {
                ((kur - oncekiDeger) / oncekiDeger) * 100.0
            } else null
            val acilis = oncekiDeger ?: kur
            oncekiDeger = kur

            liste.add(
                GunlukVeri(
                    tarih = tarih,
                    ortalamaOnsUsd = 0.0,
                    enDusukOnsUsd = 0.0,
                    enYuksekOnsUsd = 0.0,
                    ortalamaGramTl = kur,
                    enDusukGramTl = minOf(acilis, kur),
                    enYuksekGramTl = maxOf(acilis, kur),
                    degisimYuzdesi = degisim,
                    acilisGramTl = acilis
                )
            )
        }

        if (canliKur > 0 && liste.isNotEmpty()) {
            val son = liste.last()
            if (son.tarih == bugun) {
                liste[liste.lastIndex] = son.copy(
                    ortalamaGramTl = canliKur,
                    enDusukGramTl = minOf(son.acilisGramTl, canliKur),
                    enYuksekGramTl = maxOf(son.acilisGramTl, canliKur)
                )
            } else {
                val degisim = ((canliKur - son.ortalamaGramTl) / son.ortalamaGramTl) * 100.0
                liste.add(
                    GunlukVeri(
                        tarih = bugun,
                        ortalamaOnsUsd = 0.0,
                        enDusukOnsUsd = 0.0,
                        enYuksekOnsUsd = 0.0,
                        ortalamaGramTl = canliKur,
                        enDusukGramTl = minOf(son.ortalamaGramTl, canliKur),
                        enYuksekGramTl = maxOf(son.ortalamaGramTl, canliKur),
                        degisimYuzdesi = degisim,
                        acilisGramTl = son.ortalamaGramTl
                    )
                )
            }
        }

        return liste.reversed().take(gunSayisi)
    }

    // Gercek 1 saatlik OHLC (Acilis, Yuksek, Dusuk, Kapanis) mum verilerini ceker
    fun saatlikVeriGetir(varlikKodu: String, dolarKuru: Double): List<GunlukVeri> {
        val yahooSembol = when (varlikKodu) {
            "XAU" -> "GC=F"
            "XAG" -> "SI=F"
            "USD" -> "TRY=X"
            else -> "EURTRY=X"
        }
        val metalMi = varlikKodu == "XAU" || varlikKodu == "XAG"

        val adres = "https://query1.finance.yahoo.com/v8/finance/chart/$yahooSembol?interval=1h&range=5d"
        val json = JSONObject(jsonGetir(adres, zamanDamgasiEkle = false))
        val sonuc = json.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
        val zamanlar = sonuc.getJSONArray("timestamp")
        val quote = sonuc.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0)

        val opens = quote.getJSONArray("open")
        val highs = quote.getJSONArray("high")
        val lows = quote.getJSONArray("low")
        val closes = quote.getJSONArray("close")

        val saatFormati = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
        val liste = mutableListOf<GunlukVeri>()
        var oncekiKapanis: Double? = null

        for (i in 0 until zamanlar.length()) {
            if (opens.isNull(i) || highs.isNull(i) || lows.isNull(i) || closes.isNull(i)) continue

            val o = opens.getDouble(i)
            val h = highs.getDouble(i)
            val l = lows.getDouble(i)
            val c = closes.getDouble(i)
            if (c <= 0) continue

            val zamanMetni = saatFormati.format(Date(zamanlar.getLong(i) * 1000L))
            val carpan = if (metalMi) (dolarKuru / ONS_GRAM) else 1.0

            val acilisTl = o * carpan
            val yuksekTl = h * carpan
            val dusukTl = l * carpan
            val kapanisTl = c * carpan

            val degisim = if (oncekiKapanis != null && oncekiKapanis > 0) {
                ((kapanisTl - oncekiKapanis) / oncekiKapanis) * 100.0
            } else null
            oncekiKapanis = kapanisTl

            liste.add(
                GunlukVeri(
                    tarih = zamanMetni,
                    ortalamaOnsUsd = if (metalMi) c else 0.0,
                    enDusukOnsUsd = if (metalMi) l else 0.0,
                    enYuksekOnsUsd = if (metalMi) h else 0.0,
                    ortalamaGramTl = kapanisTl,
                    enDusukGramTl = dusukTl,
                    enYuksekGramTl = yuksekTl,
                    degisimYuzdesi = degisim,
                    acilisGramTl = acilisTl
                )
            )
        }

        return liste.reversed().take(48)
    }
}
