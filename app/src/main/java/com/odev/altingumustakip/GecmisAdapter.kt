package com.odev.altingumustakip

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import kotlin.math.abs

// Gun gun gecmis verileri RecyclerView icinde listelemek icin kullanilan adapter
class GecmisAdapter(
    private val onSatirTiklandi: (GunlukVeri) -> Unit
) : RecyclerView.Adapter<GecmisAdapter.GunViewHolder>() {

    private var liste: List<GunlukVeri> = emptyList()
    private var cubukRengi: Int = 0
    private var metalMi: Boolean = true
    private var enDusukFiyat: Double = 0.0
    private var enYuksekFiyat: Double = 0.0

    class GunViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTarih: TextView = view.findViewById(R.id.tvTarih)
        val tvGunFiyat: TextView = view.findViewById(R.id.tvGunFiyat)
        val tvGunDegisim: TextView = view.findViewById(R.id.tvGunDegisim)
        val tvGunDetay: TextView = view.findViewById(R.id.tvGunDetay)
        val pbDagilim: ProgressBar = view.findViewById(R.id.pbDagilim)
    }

    fun verileriGuncelle(yeniListe: List<GunlukVeri>, renk: Int, metalSeciliMi: Boolean) {
        liste = yeniListe
        cubukRengi = renk
        metalMi = metalSeciliMi
        enDusukFiyat = yeniListe.minOfOrNull { it.ortalamaGramTl } ?: 0.0
        enYuksekFiyat = yeniListe.maxOfOrNull { it.ortalamaGramTl } ?: 0.0
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GunViewHolder {
        val gorunum = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gunluk, parent, false)
        return GunViewHolder(gorunum)
    }

    override fun getItemCount(): Int = liste.size

    override fun onBindViewHolder(holder: GunViewHolder, position: Int) {
        val veri = liste[position]
        val context = holder.itemView.context

        holder.tvTarih.text = tarihiDuzenle(veri.tarih)
        holder.tvGunFiyat.text = String.format(Locale.getDefault(), "%.2f TL", veri.ortalamaGramTl)

        val degisim = veri.degisimYuzdesi
        if (degisim == null) {
            holder.tvGunDegisim.text = "-"
            holder.tvGunDegisim.setTextColor(ContextCompat.getColor(context, R.color.yazi_ikincil))
        } else if (degisim >= 0) {
            holder.tvGunDegisim.text = String.format(Locale.getDefault(), "+%%%.2f", degisim)
            holder.tvGunDegisim.setTextColor(ContextCompat.getColor(context, R.color.artis_yesil))
        } else {
            holder.tvGunDegisim.text = String.format(Locale.getDefault(), "-%%%.2f", abs(degisim))
            holder.tvGunDegisim.setTextColor(ContextCompat.getColor(context, R.color.dusus_kirmizi))
        }

        if (metalMi) {
            holder.tvGunDetay.text = String.format(
                Locale.getDefault(),
                "Min: %.2f  |  Max: %.2f  |  Ons: %.2f $  •  Grafik için dokun",
                veri.enDusukGramTl,
                veri.enYuksekGramTl,
                veri.ortalamaOnsUsd
            )
        } else {
            holder.tvGunDetay.text = "Günlük kapanış kuru  •  Detay grafik için dokun"
        }

        val aralik = enYuksekFiyat - enDusukFiyat
        val oran = if (aralik > 0) {
            15 + (((veri.ortalamaGramTl - enDusukFiyat) / aralik) * 85).toInt()
        } else {
            50
        }
        holder.pbDagilim.progress = oran.coerceIn(10, 100)
        holder.pbDagilim.progressTintList = ColorStateList.valueOf(cubukRengi)

        // Satira tiklaninca o gunun detay grafigini ac
        holder.itemView.setOnClickListener {
            onSatirTiklandi(veri)
        }
    }

    private fun tarihiDuzenle(tarih: String): String {
        val parcalar = tarih.split("-")
        return if (parcalar.size == 3) {
            "${parcalar[2]}.${parcalar[1]}.${parcalar[0]}"
        } else {
            tarih
        }
    }
}
