package com.odev.altingumustakip

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    // Ust ortak bar
    private lateinit var tvDurum: TextView
    private lateinit var btnYenile: Button
    private lateinit var pbYukleniyor: ProgressBar

    // 3 Sayfa kapsayicisi ve yukaridan cekerek yenileme
    private lateinit var swipeAna: SwipeRefreshLayout
    private lateinit var swipeGecmis: SwipeRefreshLayout
    private lateinit var sayfaAna: ScrollView
    private lateinit var sayfaGecmis: LinearLayout
    private lateinit var sayfaHesapla: LinearLayout

    // Alt menu elemanlari (Modern pill tasarimi)
    private lateinit var navAnaSayfa: LinearLayout
    private lateinit var navGecmis: LinearLayout
    private lateinit var navHesapla: LinearLayout
    private lateinit var pillAnaSayfa: FrameLayout
    private lateinit var pillGecmis: FrameLayout
    private lateinit var pillHesapla: FrameLayout
    private lateinit var ivNavAna: ImageView
    private lateinit var ivNavGecmis: ImageView
    private lateinit var ivNavHesapla: ImageView
    private lateinit var tvNavAna: TextView
    private lateinit var tvNavGecmis: TextView
    private lateinit var tvNavHesapla: TextView

    // Ana Sayfa 4 piyasa karti
    private lateinit var kartAltin: MaterialCardView
    private lateinit var kartGumus: MaterialCardView
    private lateinit var kartDolar: MaterialCardView
    private lateinit var kartEuro: MaterialCardView

    private lateinit var tvAltinGram: TextView
    private lateinit var tvAltinOns: TextView
    private lateinit var tvAltinDegisim: TextView
    private lateinit var tvGumusGram: TextView
    private lateinit var tvGumusOns: TextView
    private lateinit var tvGumusDegisim: TextView
    private lateinit var tvDolarFiyat: TextView
    private lateinit var tvDolarDegisim: TextView
    private lateinit var tvEuroFiyat: TextView
    private lateinit var tvEuroDegisim: TextView

    // Ana Sayfa grafik kontrolleri
    private lateinit var tvGrafikBaslik: TextView
    private lateinit var btnTamEkran: Button
    private lateinit var btn1Saat: Button
    private lateinit var btn7Gun: Button
    private lateinit var btn14Gun: Button
    private lateinit var btn30Gun: Button
    private lateinit var btnCizgiMod: Button
    private lateinit var btnMumMod: Button
    private lateinit var btnMaMod: Button
    private lateinit var grafikView: BasitGrafikView
    private lateinit var tvOzetAna: TextView

    // Gecmis sayfasi kontrolleri
    private lateinit var btnAltinGecmis: Button
    private lateinit var btnGumusGecmis: Button
    private lateinit var btnDolarGecmis: Button
    private lateinit var btnEuroGecmis: Button
    private lateinit var btn1SGecmis: Button
    private lateinit var btn7GunGecmis: Button
    private lateinit var btn14GunGecmis: Button
    private lateinit var btn30GunGecmis: Button
    private lateinit var tvOzetGecmis: TextView
    private lateinit var rvGecmis: RecyclerView

    // Hesapla sayfasi kontrolleri
    private lateinit var etHesapMiktar: EditText
    private lateinit var btnHesaplaUygula: Button
    private lateinit var tvHesapSonuc: TextView

    private val gecmisAdapter = GecmisAdapter { tiklanan ->
        grafikView.tarihSec(tiklanan.tarih)
        gunDetayGoster(tiklanan)
    }

    // Hafizada tutulan canli, gunluk ve saatlik veriler
    private var sonPiyasa: CanliPiyasa? = null

    private var altinGunluk: List<GunlukVeri> = emptyList()
    private var gumusGunluk: List<GunlukVeri> = emptyList()
    private var dolarGunluk: List<GunlukVeri> = emptyList()
    private var euroGunluk: List<GunlukVeri> = emptyList()

    private var altinSaatlik: List<GunlukVeri> = emptyList()
    private var gumusSaatlik: List<GunlukVeri> = emptyList()
    private var dolarSaatlik: List<GunlukVeri> = emptyList()
    private var euroSaatlik: List<GunlukVeri> = emptyList()

    // Secili durumlar
    private var seciliVarlik = "XAU" // XAU, XAG, USD, EUR
    private var seciliZaman = "14G"  // 1S, 7G, 14G, 30G
    private var mumModu = true       // Mum grafigi varsayilan acik
    private var maGoster = true      // MA5 hareketli ortalama varsayilan acik

    // 30 saniyede bir otomatik yenileme
    private val zamanlayici = Handler(Looper.getMainLooper())
    private val yenilemeSuresiMs = 30_000L
    private val otomatikYenile = object : Runnable {
        override fun run() {
            verileriGetir(sessiz = true)
            zamanlayici.postDelayed(this, yenilemeSuresiMs)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gorunumleriBagla()
        butonlariAyarla()

        rvGecmis.layoutManager = LinearLayoutManager(this)
        rvGecmis.adapter = gecmisAdapter

        sekmeSec(0)
        verileriGetir(sessiz = false)
    }

    override fun onResume() {
        super.onResume()
        zamanlayici.postDelayed(otomatikYenile, yenilemeSuresiMs)
    }

    override fun onPause() {
        super.onPause()
        zamanlayici.removeCallbacks(otomatikYenile)
    }

    private fun gorunumleriBagla() {
        tvDurum = findViewById(R.id.tvDurum)
        btnYenile = findViewById(R.id.btnYenile)
        pbYukleniyor = findViewById(R.id.pbYukleniyor)

        swipeAna = findViewById(R.id.swipeAna)
        swipeGecmis = findViewById(R.id.swipeGecmis)
        sayfaAna = findViewById(R.id.sayfaAna)
        sayfaGecmis = findViewById(R.id.sayfaGecmis)
        sayfaHesapla = findViewById(R.id.sayfaHesapla)

        navAnaSayfa = findViewById(R.id.navAnaSayfa)
        navGecmis = findViewById(R.id.navGecmis)
        navHesapla = findViewById(R.id.navHesapla)
        pillAnaSayfa = findViewById(R.id.pillAnaSayfa)
        pillGecmis = findViewById(R.id.pillGecmis)
        pillHesapla = findViewById(R.id.pillHesapla)
        ivNavAna = findViewById(R.id.ivNavAna)
        ivNavGecmis = findViewById(R.id.ivNavGecmis)
        ivNavHesapla = findViewById(R.id.ivNavHesapla)
        tvNavAna = findViewById(R.id.tvNavAna)
        tvNavGecmis = findViewById(R.id.tvNavGecmis)
        tvNavHesapla = findViewById(R.id.tvNavHesapla)

        kartAltin = findViewById(R.id.kartAltin)
        kartGumus = findViewById(R.id.kartGumus)
        kartDolar = findViewById(R.id.kartDolar)
        kartEuro = findViewById(R.id.kartEuro)

        tvAltinGram = findViewById(R.id.tvAltinGram)
        tvAltinOns = findViewById(R.id.tvAltinOns)
        tvAltinDegisim = findViewById(R.id.tvAltinDegisim)
        tvGumusGram = findViewById(R.id.tvGumusGram)
        tvGumusOns = findViewById(R.id.tvGumusOns)
        tvGumusDegisim = findViewById(R.id.tvGumusDegisim)
        tvDolarFiyat = findViewById(R.id.tvDolarFiyat)
        tvDolarDegisim = findViewById(R.id.tvDolarDegisim)
        tvEuroFiyat = findViewById(R.id.tvEuroFiyat)
        tvEuroDegisim = findViewById(R.id.tvEuroDegisim)

        tvGrafikBaslik = findViewById(R.id.tvGrafikBaslik)
        btnTamEkran = findViewById(R.id.btnTamEkran)
        btn1Saat = findViewById(R.id.btn1Saat)
        btn7Gun = findViewById(R.id.btn7Gun)
        btn14Gun = findViewById(R.id.btn14Gun)
        btn30Gun = findViewById(R.id.btn30Gun)
        btnCizgiMod = findViewById(R.id.btnCizgiMod)
        btnMumMod = findViewById(R.id.btnMumMod)
        btnMaMod = findViewById(R.id.btnMaMod)
        grafikView = findViewById(R.id.grafikView)
        tvOzetAna = findViewById(R.id.tvOzetAna)

        btnAltinGecmis = findViewById(R.id.btnAltinGecmis)
        btnGumusGecmis = findViewById(R.id.btnGumusGecmis)
        btnDolarGecmis = findViewById(R.id.btnDolarGecmis)
        btnEuroGecmis = findViewById(R.id.btnEuroGecmis)
        btn1SGecmis = findViewById(R.id.btn1SGecmis)
        btn7GunGecmis = findViewById(R.id.btn7GunGecmis)
        btn14GunGecmis = findViewById(R.id.btn14GunGecmis)
        btn30GunGecmis = findViewById(R.id.btn30GunGecmis)
        tvOzetGecmis = findViewById(R.id.tvOzetGecmis)
        rvGecmis = findViewById(R.id.rvGecmis)

        etHesapMiktar = findViewById(R.id.etHesapMiktar)
        btnHesaplaUygula = findViewById(R.id.btnHesaplaUygula)
        tvHesapSonuc = findViewById(R.id.tvHesapSonuc)
    }

    private fun butonlariAyarla() {
        btnYenile.setOnClickListener { verileriGetir(sessiz = false) }

        // Yukaridan asagiya surukleyince yenileme (Ana Sayfa ve Gecmis)
        val yenilemeRengi = Color.parseColor("#1B5E7B")
        swipeAna.setColorSchemeColors(yenilemeRengi)
        swipeGecmis.setColorSchemeColors(yenilemeRengi)
        swipeAna.setOnRefreshListener { verileriGetir(sessiz = true) }
        swipeGecmis.setOnRefreshListener { verileriGetir(sessiz = true) }

        // Alt menu sekmeleri
        navAnaSayfa.setOnClickListener { sekmeSec(0) }
        navGecmis.setOnClickListener { sekmeSec(1) }
        navHesapla.setOnClickListener { sekmeSec(2) }

        // Kartlara tiklayinca o varligin grafigini sec
        kartAltin.setOnClickListener { varlikSec("XAU") }
        kartGumus.setOnClickListener { varlikSec("XAG") }
        kartDolar.setOnClickListener { varlikSec("USD") }
        kartEuro.setOnClickListener { varlikSec("EUR") }

        btnAltinGecmis.setOnClickListener { varlikSec("XAU") }
        btnGumusGecmis.setOnClickListener { varlikSec("XAG") }
        btnDolarGecmis.setOnClickListener { varlikSec("USD") }
        btnEuroGecmis.setOnClickListener { varlikSec("EUR") }

        // Zaman dilimleri (1S / 7G / 14G / 30G)
        btn1Saat.setOnClickListener { zamanSec("1S") }
        btn7Gun.setOnClickListener { zamanSec("7G") }
        btn14Gun.setOnClickListener { zamanSec("14G") }
        btn30Gun.setOnClickListener { zamanSec("30G") }

        btn1SGecmis.setOnClickListener { zamanSec("1S") }
        btn7GunGecmis.setOnClickListener { zamanSec("7G") }
        btn14GunGecmis.setOnClickListener { zamanSec("14G") }
        btn30GunGecmis.setOnClickListener { zamanSec("30G") }

        // Grafik modlari (Cizgi / Mum / MA)
        btnCizgiMod.setOnClickListener { mumModu = false; ekraniGuncelle() }
        btnMumMod.setOnClickListener { mumModu = true; ekraniGuncelle() }
        btnMaMod.setOnClickListener { maGoster = !maGoster; ekraniGuncelle() }

        // Yatay tam ekran grafigi ac
        btnTamEkran.setOnClickListener { tamEkranAc() }

        // Hesapla sekmesi butonu
        btnHesaplaUygula.setOnClickListener { hesaplaUygula() }
    }

    // Modern pill alt menu gecisi (0: Ana Sayfa, 1: Gecmis, 2: Hesapla)
    private fun sekmeSec(indeks: Int) {
        swipeAna.visibility = if (indeks == 0) View.VISIBLE else View.GONE
        sayfaGecmis.visibility = if (indeks == 1) View.VISIBLE else View.GONE
        sayfaHesapla.visibility = if (indeks == 2) View.VISIBLE else View.GONE

        val aktifRenk = Color.parseColor("#1B5E7B")
        val pasifRenk = Color.parseColor("#4B5563")

        navOgeAyarla(pillAnaSayfa, ivNavAna, tvNavAna, indeks == 0, aktifRenk, pasifRenk)
        navOgeAyarla(pillGecmis, ivNavGecmis, tvNavGecmis, indeks == 1, aktifRenk, pasifRenk)
        navOgeAyarla(pillHesapla, ivNavHesapla, tvNavHesapla, indeks == 2, aktifRenk, pasifRenk)
    }

    private fun navOgeAyarla(
        pill: FrameLayout,
        ikon: ImageView,
        yazi: TextView,
        aktif: Boolean,
        aktifRenk: Int,
        pasifRenk: Int
    ) {
        if (aktif) {
            pill.setBackgroundResource(R.drawable.bg_nav_pill)
            ikon.setColorFilter(Color.WHITE)
            yazi.setTextColor(aktifRenk)
            yazi.setTypeface(null, Typeface.BOLD)
        } else {
            pill.background = null
            ikon.setColorFilter(pasifRenk)
            yazi.setTextColor(pasifRenk)
            yazi.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun varlikSec(kod: String) {
        seciliVarlik = kod
        ekraniGuncelle()
    }

    private fun zamanSec(zaman: String) {
        seciliZaman = zaman
        ekraniGuncelle()
    }

    // Yatay (landscape) tam ekran grafik ekranini acar
    private fun tamEkranAc() {
        TamEkranGrafikActivity.varlikAdi = varlikAdi()
        TamEkranGrafikActivity.renk = aktifRenk()
        TamEkranGrafikActivity.gunlukListe = aktifGunlukListe()
        TamEkranGrafikActivity.saatlikListe = aktifSaatlikListe()
        TamEkranGrafikActivity.baslangicZaman = seciliZaman
        TamEkranGrafikActivity.baslangicMumModu = mumModu
        TamEkranGrafikActivity.baslangicMaGoster = maGoster
        startActivity(Intent(this, TamEkranGrafikActivity::class.java))
    }

    // Tum canli, gunluk ve saatlik verileri arka planda ceker
    private fun verileriGetir(sessiz: Boolean) {
        if (!sessiz) {
            pbYukleniyor.visibility = View.VISIBLE
            tvDurum.text = getString(R.string.yukleniyor)
        }
        btnYenile.isEnabled = false

        lifecycleScope.launch {
            try {
                val sonuc = withContext(Dispatchers.IO) {
                    // 1) Canli Turkiye serbest piyasa fiyatlari (dakikalik guncel)
                    val canli = ApiIslemleri.canliPiyasaGetir()
                    val usdKur = canli.dolar.satis

                    // 2) Gunluk gecmis veriler (hata olursa canli ekran bozulmasin diye runCatching)
                    val altin30 = runCatching {
                        ApiIslemleri.gecmisMetalGetir("XAU", 30, usdKur, canli.altin.satis)
                    }.getOrDefault(altinGunluk)
                    val gumus30 = runCatching {
                        ApiIslemleri.gecmisMetalGetir("XAG", 30, usdKur, canli.gumus.satis)
                    }.getOrDefault(gumusGunluk)
                    val dolar30 = runCatching {
                        ApiIslemleri.gecmisDovizGetir("USD", 30, canli.dolar.satis)
                    }.getOrDefault(dolarGunluk)
                    val euro30 = runCatching {
                        ApiIslemleri.gecmisDovizGetir("EUR", 30, canli.euro.satis)
                    }.getOrDefault(euroGunluk)

                    // 3) Gercek 1 saatlik OHLC mum verileri
                    val altin1S = runCatching { ApiIslemleri.saatlikVeriGetir("XAU", usdKur) }.getOrDefault(altinSaatlik)
                    val gumus1S = runCatching { ApiIslemleri.saatlikVeriGetir("XAG", usdKur) }.getOrDefault(gumusSaatlik)
                    val dolar1S = runCatching { ApiIslemleri.saatlikVeriGetir("USD", usdKur) }.getOrDefault(dolarSaatlik)
                    val euro1S = runCatching { ApiIslemleri.saatlikVeriGetir("EUR", usdKur) }.getOrDefault(euroSaatlik)

                    VeriPaketi(
                        canli,
                        altin30, gumus30, dolar30, euro30,
                        altin1S, gumus1S, dolar1S, euro1S
                    )
                }

                val c = sonuc.canli
                sonPiyasa = c

                altinGunluk = sonuc.altin30
                gumusGunluk = sonuc.gumus30
                dolarGunluk = sonuc.dolar30
                euroGunluk = sonuc.euro30

                altinSaatlik = sonuc.altin1S
                gumusSaatlik = sonuc.gumus1S
                dolarSaatlik = sonuc.dolar1S
                euroSaatlik = sonuc.euro1S

                // Canli Altin, Gumus, Dolar ve Euro kartlarini guncelle
                tvAltinGram.text = String.format(Locale.getDefault(), "%.2f TL", c.altin.satis)
                tvAltinOns.text = String.format(Locale.getDefault(), "Alış: %.2f TL", c.altin.alis)
                yuzdeYazdir(tvAltinDegisim, c.altin.degisimYuzde)

                tvGumusGram.text = String.format(Locale.getDefault(), "%.2f TL", c.gumus.satis)
                tvGumusOns.text = String.format(Locale.getDefault(), "Alış: %.2f TL", c.gumus.alis)
                yuzdeYazdir(tvGumusDegisim, c.gumus.degisimYuzde)

                tvDolarFiyat.text = String.format(Locale.getDefault(), "%.4f TL", c.dolar.satis)
                yuzdeYazdir(tvDolarDegisim, c.dolar.degisimYuzde)

                tvEuroFiyat.text = String.format(Locale.getDefault(), "%.4f TL", c.euro.satis)
                yuzdeYazdir(tvEuroDegisim, c.euro.degisimYuzde)

                ekraniGuncelle()

                val saat = if (c.guncellemeZamani.length >= 19) {
                    c.guncellemeZamani.substring(11, 19)
                } else {
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                }
                tvDurum.text = "Canlı Piyasa • $saat"
            } catch (e: Exception) {
                if (sonPiyasa == null) {
                    tvDurum.text = "Bağlantı hatası • Yenilemek için aşağı çekin"
                }
                if (!sessiz) {
                    Toast.makeText(
                        this@MainActivity,
                        "Sunucuya ulaşılamadı, tekrar denemek için aşağı çekin.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                pbYukleniyor.visibility = View.GONE
                btnYenile.isEnabled = true
                swipeAna.isRefreshing = false
                swipeGecmis.isRefreshing = false
            }
        }
    }

    private fun yuzdeYazdir(textView: TextView, yuzde: Double) {
        if (yuzde >= 0) {
            textView.text = String.format(Locale.getDefault(), "+%%%.2f", yuzde)
            textView.setTextColor(ContextCompat.getColor(this, R.color.artis_yesil))
        } else {
            textView.text = String.format(Locale.getDefault(), "-%%%.2f", abs(yuzde))
            textView.setTextColor(ContextCompat.getColor(this, R.color.dusus_kirmizi))
        }
    }

    private fun ekraniGuncelle() {
        val altinRengi = ContextCompat.getColor(this, R.color.altin_renk)
        val gumusRengi = ContextCompat.getColor(this, R.color.gumus_renk)
        val dolarRengi = ContextCompat.getColor(this, R.color.dolar_renk)
        val euroRengi = ContextCompat.getColor(this, R.color.euro_renk)
        val pasifRenk = ContextCompat.getColor(this, R.color.cubuk_arka_plan)
        val beyaz = Color.WHITE
        val koyuYazi = ContextCompat.getColor(this, R.color.yazi_ana)

        val aktifRenk = aktifRenk()
        val kenarKalinlik = (2 * resources.displayMetrics.density).toInt()

        // Secili kartin etrafinda renkli cerceve goster
        kartAltin.strokeWidth = if (seciliVarlik == "XAU") kenarKalinlik else 0
        kartAltin.strokeColor = altinRengi
        kartGumus.strokeWidth = if (seciliVarlik == "XAG") kenarKalinlik else 0
        kartGumus.strokeColor = gumusRengi
        kartDolar.strokeWidth = if (seciliVarlik == "USD") kenarKalinlik else 0
        kartDolar.strokeColor = dolarRengi
        kartEuro.strokeWidth = if (seciliVarlik == "EUR") kenarKalinlik else 0
        kartEuro.strokeColor = euroRengi

        tvGrafikBaslik.text = "${varlikAdi()} Grafiği ($seciliZaman)"

        // Gecmis sekmesi varlik butonlari
        butonRenklendir(btnAltinGecmis, seciliVarlik == "XAU", altinRengi, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btnGumusGecmis, seciliVarlik == "XAG", gumusRengi, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btnDolarGecmis, seciliVarlik == "USD", dolarRengi, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btnEuroGecmis, seciliVarlik == "EUR", euroRengi, pasifRenk, beyaz, koyuYazi)

        // Zaman dilimi butonlari
        butonRenklendir(btn1Saat, seciliZaman == "1S", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn7Gun, seciliZaman == "7G", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn14Gun, seciliZaman == "14G", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn30Gun, seciliZaman == "30G", aktifRenk, pasifRenk, beyaz, koyuYazi)

        butonRenklendir(btn1SGecmis, seciliZaman == "1S", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn7GunGecmis, seciliZaman == "7G", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn14GunGecmis, seciliZaman == "14G", aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btn30GunGecmis, seciliZaman == "30G", aktifRenk, pasifRenk, beyaz, koyuYazi)

        // Grafik mod butonlari
        butonRenklendir(btnCizgiMod, !mumModu, aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btnMumMod, mumModu, aktifRenk, pasifRenk, beyaz, koyuYazi)
        butonRenklendir(btnMaMod, maGoster, Color.parseColor("#FFA726"), pasifRenk, Color.BLACK, koyuYazi)

        val gosterilecekListe = when (seciliZaman) {
            "1S" -> aktifSaatlikListe()
            "7G" -> aktifGunlukListe().take(7)
            "14G" -> aktifGunlukListe().take(14)
            else -> aktifGunlukListe().take(30)
        }
        val metalMi = seciliVarlik == "XAU" || seciliVarlik == "XAG"

        grafikView.mumModu = mumModu
        grafikView.maGoster = maGoster
        grafikView.verileriAyarla(gosterilecekListe, aktifRenk, "TL")
        gecmisAdapter.verileriGuncelle(gosterilecekListe, aktifRenk, metalMi)

        if (gosterilecekListe.isNotEmpty()) {
            val enDusuk = gosterilecekListe.minOf { it.enDusukGramTl }
            val enYuksek = gosterilecekListe.maxOf { it.enYuksekGramTl }
            val ortalama = gosterilecekListe.map { it.ortalamaGramTl }.average()

            val ozetMetin = String.format(
                Locale.getDefault(),
                "%s (%s)  •  Min: %.2f TL  |  Ort: %.2f TL  |  Max: %.2f TL",
                varlikAdi(), seciliZaman, enDusuk, ortalama, enYuksek
            )
            tvOzetAna.text = ozetMetin
            tvOzetGecmis.text = ozetMetin
        }
    }

    private fun aktifGunlukListe(): List<GunlukVeri> = when (seciliVarlik) {
        "XAU" -> altinGunluk
        "XAG" -> gumusGunluk
        "USD" -> dolarGunluk
        else -> euroGunluk
    }

    private fun aktifSaatlikListe(): List<GunlukVeri> = when (seciliVarlik) {
        "XAU" -> altinSaatlik
        "XAG" -> gumusSaatlik
        "USD" -> dolarSaatlik
        else -> euroSaatlik
    }

    private fun varlikAdi(): String = when (seciliVarlik) {
        "XAU" -> "Altın"
        "XAG" -> "Gümüş"
        "USD" -> "Dolar"
        else -> "Euro"
    }

    private fun aktifRenk(): Int = when (seciliVarlik) {
        "XAU" -> ContextCompat.getColor(this, R.color.altin_renk)
        "XAG" -> ContextCompat.getColor(this, R.color.gumus_renk)
        "USD" -> ContextCompat.getColor(this, R.color.dolar_renk)
        else -> ContextCompat.getColor(this, R.color.euro_renk)
    }

    private fun butonRenklendir(
        buton: Button,
        seciliMi: Boolean,
        aktifRenk: Int,
        pasifRenk: Int,
        beyaz: Int,
        koyuYazi: Int
    ) {
        buton.backgroundTintList = ColorStateList.valueOf(if (seciliMi) aktifRenk else pasifRenk)
        buton.setTextColor(if (seciliMi) beyaz else koyuYazi)
    }

    // Gecmis listeden bir satira tiklaninca detay ve yakin cekim grafigini acar
    private fun gunDetayGoster(veri: GunlukVeri) {
        val tumListe = if (seciliZaman == "1S") aktifSaatlikListe() else aktifGunlukListe()
        val indeks = tumListe.indexOfFirst { it.tarih == veri.tarih }
        if (indeks == -1) return

        val bas = (indeks - 4).coerceAtLeast(0)
        val bit = (indeks + 4).coerceAtMost(tumListe.lastIndex)
        val yakinListe = tumListe.subList(bas, bit + 1)

        val degisimMetni = when {
            veri.degisimYuzdesi == null -> "Veri yok"
            veri.degisimYuzdesi >= 0 -> String.format(Locale.getDefault(), "+%%%.2f (Artış)", veri.degisimYuzdesi)
            else -> String.format(Locale.getDefault(), "-%%%.2f (Düşüş)", abs(veri.degisimYuzdesi))
        }

        val icerik = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 14, 24, 8)
        }

        val tvBilgi = TextView(this).apply {
            textSize = 13f
            setPadding(4, 0, 4, 12)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.yazi_ana))
            text = String.format(
                Locale.getDefault(),
                "Açılış: %.2f TL   |   Kapanış: %.2f TL\nEn Düşük: %.2f TL   |   En Yüksek: %.2f TL\nDeğişim: %s",
                veri.acilisGramTl, veri.ortalamaGramTl,
                veri.enDusukGramTl, veri.enYuksekGramTl,
                degisimMetni
            )
        }

        // Yuvarlatilmis koyu kart icinde tam genislikte duzgun oranli grafik
        val grafikKarti = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (235 * resources.displayMetrics.density).toInt()
            )
            radius = 12 * resources.displayMetrics.density
            setCardBackgroundColor(Color.parseColor("#131722"))
            cardElevation = 2f
        }

        val detayGrafik = BasitGrafikView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            mumModu = this@MainActivity.mumModu
            maGoster = this@MainActivity.maGoster
            verileriAyarla(yakinListe, aktifRenk(), "TL")
            tarihSec(veri.tarih)
        }
        grafikKarti.addView(detayGrafik)

        // Alt buton satiri: Cizgi/Mum gecisi ve Yatay Tam Ekran
        val butonSatiri = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }

        val btnModDegistir = Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 8
            }
            text = if (detayGrafik.mumModu) "Çizgi Grafik" else "Mum Grafik"
            isAllCaps = false
            setOnClickListener {
                detayGrafik.mumModu = !detayGrafik.mumModu
                text = if (detayGrafik.mumModu) "Çizgi Grafik" else "Mum Grafik"
            }
        }

        val btnDetayTamEkran = Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 8
            }
            text = "Yatay Tam Ekran"
            isAllCaps = false
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1B5E7B"))
            setTextColor(Color.WHITE)
            setOnClickListener { tamEkranAc() }
        }

        butonSatiri.addView(btnModDegistir)
        butonSatiri.addView(btnDetayTamEkran)

        icerik.addView(tvBilgi)
        icerik.addView(grafikKarti)
        icerik.addView(butonSatiri)

        val p = veri.tarih.split("-")
        val guzelTarih = if (p.size == 3) "${p[2]}.${p[1]}.${p[0]}" else veri.tarih

        AlertDialog.Builder(this)
            .setTitle("${varlikAdi()} - $guzelTarih")
            .setView(icerik)
            .setPositiveButton("Kapat", null)
            .show()
    }

    // Hesapla sekmesindeki hesaplama islemi
    private fun hesaplaUygula() {
        val p = sonPiyasa
        if (p == null) {
            Toast.makeText(this, "Önce fiyatların yüklenmesini bekleyin.", Toast.LENGTH_SHORT).show()
            return
        }

        val miktar = etHesapMiktar.text.toString().replace(",", ".").toDoubleOrNull()
        if (miktar == null || miktar <= 0) {
            tvHesapSonuc.text = "Lütfen geçerli bir miktar girin."
            return
        }

        tvHesapSonuc.text = String.format(
            Locale.getDefault(),
            "%.2f gr Altın  =  %.2f TL\n" +
                "%.2f gr Gümüş  =  %.2f TL\n" +
                "%.2f Dolar ($)  =  %.2f TL\n" +
                "%.2f Euro (€)  =  %.2f TL",
            miktar, miktar * p.altin.satis,
            miktar, miktar * p.gumus.satis,
            miktar, miktar * p.dolar.satis,
            miktar, miktar * p.euro.satis
        )
    }

    private data class VeriPaketi(
        val canli: CanliPiyasa,
        val altin30: List<GunlukVeri>,
        val gumus30: List<GunlukVeri>,
        val dolar30: List<GunlukVeri>,
        val euro30: List<GunlukVeri>,
        val altin1S: List<GunlukVeri>,
        val gumus1S: List<GunlukVeri>,
        val dolar1S: List<GunlukVeri>,
        val euro1S: List<GunlukVeri>
    )
}
