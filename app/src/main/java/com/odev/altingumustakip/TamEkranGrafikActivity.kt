package com.odev.altingumustakip

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// Grafigi yatay (landscape) tam ekranda detayli incelemek icin kullanilan aktivite
class TamEkranGrafikActivity : AppCompatActivity() {

    // MainActivity ile verileri kolayca paylasmak icin ortak alan
    companion object {
        var varlikAdi: String = "Altın"
        var renk: Int = Color.parseColor("#D4A017")
        var gunlukListe: List<GunlukVeri> = emptyList()
        var saatlikListe: List<GunlukVeri> = emptyList()
        var baslangicZaman: String = "14G" // "1S", "7G", "14G", "30G"
        var baslangicMumModu: Boolean = false
        var baslangicMaGoster: Boolean = true
    }

    private lateinit var tvBaslik: TextView
    private lateinit var grafik: BasitGrafikView
    private lateinit var btn1S: Button
    private lateinit var btn7G: Button
    private lateinit var btn14G: Button
    private lateinit var btn30G: Button
    private lateinit var btnCizgi: Button
    private lateinit var btnMum: Button
    private lateinit var btnMa: Button

    private var seciliZaman = baslangicZaman
    private var mumModu = baslangicMumModu
    private var maGoster = baslangicMaGoster

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tam_ekran_grafik)

        tvBaslik = findViewById(R.id.tvTamEkranBaslik)
        grafik = findViewById(R.id.tamEkranGrafik)
        btn1S = findViewById(R.id.btnTe1S)
        btn7G = findViewById(R.id.btnTe7G)
        btn14G = findViewById(R.id.btnTe14G)
        btn30G = findViewById(R.id.btnTe30G)
        btnCizgi = findViewById(R.id.btnTeCizgi)
        btnMum = findViewById(R.id.btnTeMum)
        btnMa = findViewById(R.id.btnTeMa)

        btn1S.setOnClickListener { seciliZaman = "1S"; ekraniGuncelle() }
        btn7G.setOnClickListener { seciliZaman = "7G"; ekraniGuncelle() }
        btn14G.setOnClickListener { seciliZaman = "14G"; ekraniGuncelle() }
        btn30G.setOnClickListener { seciliZaman = "30G"; ekraniGuncelle() }

        btnCizgi.setOnClickListener { mumModu = false; ekraniGuncelle() }
        btnMum.setOnClickListener { mumModu = true; ekraniGuncelle() }
        btnMa.setOnClickListener { maGoster = !maGoster; ekraniGuncelle() }

        findViewById<Button>(R.id.btnTeZoomIn).setOnClickListener { grafik.yakinlastir() }
        findViewById<Button>(R.id.btnTeZoomOut).setOnClickListener { grafik.uzaklastir() }
        findViewById<Button>(R.id.btnTeSifirla).setOnClickListener { grafik.sifirla() }
        findViewById<Button>(R.id.btnTeKapat).setOnClickListener { finish() }

        ekraniGuncelle()
    }

    private fun ekraniGuncelle() {
        val pasifRenk = Color.parseColor("#2A2E39")
        val beyaz = Color.WHITE
        val acikGri = Color.parseColor("#B2B5BE")

        tvBaslik.text = "$varlikAdi ($seciliZaman)"

        butonAyarla(btn1S, seciliZaman == "1S", renk, pasifRenk, beyaz, acikGri)
        butonAyarla(btn7G, seciliZaman == "7G", renk, pasifRenk, beyaz, acikGri)
        butonAyarla(btn14G, seciliZaman == "14G", renk, pasifRenk, beyaz, acikGri)
        butonAyarla(btn30G, seciliZaman == "30G", renk, pasifRenk, beyaz, acikGri)

        butonAyarla(btnCizgi, !mumModu, renk, pasifRenk, beyaz, acikGri)
        butonAyarla(btnMum, mumModu, renk, pasifRenk, beyaz, acikGri)
        butonAyarla(btnMa, maGoster, Color.parseColor("#FFA726"), pasifRenk, Color.BLACK, acikGri)

        val liste = when (seciliZaman) {
            "1S" -> saatlikListe
            "7G" -> gunlukListe.take(7)
            "14G" -> gunlukListe.take(14)
            else -> gunlukListe.take(30)
        }

        grafik.mumModu = mumModu
        grafik.maGoster = maGoster
        grafik.verileriAyarla(liste, renk, "TL")
    }

    private fun butonAyarla(
        buton: Button,
        aktif: Boolean,
        aktifRenk: Int,
        pasifRenk: Int,
        aktifYazi: Int,
        pasifYazi: Int
    ) {
        buton.backgroundTintList = ColorStateList.valueOf(if (aktif) aktifRenk else pasifRenk)
        buton.setTextColor(if (aktif) aktifYazi else pasifYazi)
    }
}
