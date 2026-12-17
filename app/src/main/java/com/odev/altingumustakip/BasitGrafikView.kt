package com.odev.altingumustakip

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// TradingView tarzinda buyutulup kucultulebilen (zoom), kaydirilabilen (pan),
// Cizgi/Mum (gercek OHLC) ve Hareketli Ortalama (MA5) destekli grafik
class BasitGrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // Soldan saga eskiden yeniye sirali veriler
    private var veriler: List<GunlukVeri> = emptyList()
    private var anaRenk: Int = Color.parseColor("#F0B90B")
    private var birim: String = "TL"

    var mumModu: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    // 5 periyotluk hareketli ortalama (MA5) cizgisi acik/kapali
    var maGoster: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private var olcek = 1f
    private var kaydirmaX = 0f
    private var seciliIndeks = -1

    private var sonDokunmaX = 0f
    private var baslangicX = 0f
    private var surukleniyorMu = false

    var onGunSecildi: ((GunlukVeri) -> Unit)? = null

    private val olcekAlgilayici = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val yeniOlcek = (olcek * detector.scaleFactor).coerceIn(1f, 6f)
                if (yeniOlcek != olcek) {
                    olcek = yeniOlcek
                    kaydirmayiSinirla()
                    invalidate()
                }
                return true
            }
        }
    )

    private val arkaPlanRengi = Color.parseColor("#131722")
    private val yesilMumRengi = Color.parseColor("#26A69A")
    private val kirmiziMumRengi = Color.parseColor("#EF5350")

    private val izgaraBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#232734")
        strokeWidth = 1.5f
    }

    private val eksenYaziBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9598A1")
        textSize = 23f
    }

    private val cizgiBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = anaRenk
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val maBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFA726")
        strokeWidth = 3f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val alanBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val noktaBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = anaRenk
        style = Paint.Style.FILL
    }

    private val mumGovdeBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val mumFitilBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    private val seciliHalkaBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val imlecBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B2B5BE")
        strokeWidth = 2f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }

    private val sonFiyatCizgiBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    }

    private val kutuArkaPlanBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EB1E222D")
        style = Paint.Style.FILL
    }

    private val kutuKenarBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#363A45")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val kutuYaziBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 23f
        isFakeBoldText = true
    }

    private val etiketKutuBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val etiketYaziBoyasi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        isFakeBoldText = true
    }

    private val solBosluk = 16f
    private val ustBosluk = 58f
    private val altBosluk = 40f

    // Dar pencerede (or. gecmis gun detay dialogu) sag ekseni ve yazilari orantili kucult
    private fun sagEksenGenisligi(): Float = if (width in 1..850) 114f else 140f

    private fun grafikGenisligi(): Float = (width - solBosluk - sagEksenGenisligi()).coerceAtLeast(1f)

    fun verileriAyarla(yeniListe: List<GunlukVeri>, renk: Int, birimMetni: String = "TL") {
        veriler = yeniListe.reversed()
        anaRenk = renk
        birim = birimMetni
        cizgiBoyasi.color = renk
        noktaBoyasi.color = renk
        sonFiyatCizgiBoyasi.color = renk
        olcek = 1f
        kaydirmaX = 0f
        seciliIndeks = -1
        invalidate()
    }

    fun yakinlastir() {
        olcek = (olcek * 1.4f).coerceAtMost(6f)
        kaydirmayiSinirla()
        invalidate()
    }

    fun uzaklastir() {
        olcek = (olcek / 1.4f).coerceAtLeast(1f)
        kaydirmayiSinirla()
        invalidate()
    }

    fun sifirla() {
        olcek = 1f
        kaydirmaX = 0f
        seciliIndeks = -1
        invalidate()
    }

    fun tarihSec(tarih: String) {
        val indeks = veriler.indexOfFirst { it.tarih == tarih }
        if (indeks != -1) {
            seciliIndeks = indeks
            val g = grafikGenisligi()
            if (olcek > 1f && veriler.size > 1 && g > 0) {
                val toplamGenislik = g * olcek
                val noktaX = (indeks.toFloat() / (veriler.size - 1)) * toplamGenislik
                kaydirmaX = -(noktaX - g / 2f)
                kaydirmayiSinirla()
            }
            invalidate()
        }
    }

    private fun kaydirmayiSinirla() {
        val g = grafikGenisligi()
        val enFazlaKaydirma = (g * olcek) - g
        kaydirmaX = kaydirmaX.coerceIn(-enFazlaKaydirma.coerceAtLeast(0f), 0f)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (veriler.size < 2) return false
        parent?.requestDisallowInterceptTouchEvent(true)
        olcekAlgilayici.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                baslangicX = event.x
                sonDokunmaX = event.x
                surukleniyorMu = false
            }

            MotionEvent.ACTION_MOVE -> {
                if (!olcekAlgilayici.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - sonDokunmaX
                    if (olcek > 1f) {
                        if (abs(event.x - baslangicX) > 12f) {
                            surukleniyorMu = true
                        }
                        if (surukleniyorMu) {
                            kaydirmaX += dx
                            kaydirmayiSinirla()
                            invalidate()
                        }
                    } else {
                        noktaSec(event.x)
                    }
                    sonDokunmaX = event.x
                }
            }

            MotionEvent.ACTION_UP -> {
                if (!surukleniyorMu && !olcekAlgilayici.isInProgress) {
                    noktaSec(event.x)
                    if (seciliIndeks in veriler.indices) {
                        onGunSecildi?.invoke(veriler[seciliIndeks])
                    }
                }
                parent?.requestDisallowInterceptTouchEvent(false)
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    private fun noktaSec(dokunmaX: Float) {
        val g = grafikGenisligi()
        val toplamGenislik = g * olcek
        val icX = (dokunmaX - solBosluk - kaydirmaX).coerceIn(0f, toplamGenislik)
        val oran = icX / toplamGenislik
        val yeniIndeks = (oran * (veriler.size - 1)).roundToInt().coerceIn(0, veriler.size - 1)
        if (yeniIndeks != seciliIndeks) {
            seciliIndeks = yeniIndeks
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(arkaPlanRengi)

        if (veriler.size < 2) {
            canvas.drawText("Grafik yükleniyor...", 32f, height / 2f, eksenYaziBoyasi)
            return
        }

        val darPencere = width in 1..850
        eksenYaziBoyasi.textSize = if (darPencere) 19f else 23f
        kutuYaziBoyasi.textSize = if (darPencere) 19f else 23f
        etiketYaziBoyasi.textSize = if (darPencere) 18f else 22f

        val g = grafikGenisligi()
        val sagSinir = solBosluk + g
        val grafikYukseklik = (height - ustBosluk - altBosluk).coerceAtLeast(1f)
        val altSinir = ustBosluk + grafikYukseklik

        val enDusuk = veriler.minOf { min(it.enDusukGramTl, min(it.acilisGramTl, it.ortalamaGramTl)) }
        val enYuksek = veriler.maxOf { max(it.enYuksekGramTl, max(it.acilisGramTl, it.ortalamaGramTl)) }
        val hamFark = enYuksek - enDusuk
        val pay = if (hamFark == 0.0) enYuksek * 0.01 + 1.0 else hamFark * 0.12
        val minY = enDusuk - pay
        val maxY = enYuksek + pay
        val aralikY = maxY - minY

        fun fiyatToY(fiyat: Double): Float {
            val oran = ((fiyat - minY) / aralikY).toFloat()
            return altSinir - (oran * grafikYukseklik)
        }

        // 1) Yatay ve dikey izgara cizgileri + sag fiyat ekseni
        val yatayKademe = 4
        for (i in 0..yatayKademe) {
            val oran = i.toFloat() / yatayKademe
            val y = ustBosluk + oran * grafikYukseklik
            val fiyat = maxY - (oran * aralikY)

            canvas.drawLine(solBosluk, y, sagSinir, y, izgaraBoyasi)
            canvas.drawText(
                String.format(Locale.getDefault(), "%.2f", fiyat),
                sagSinir + 10f,
                y + 8f,
                eksenYaziBoyasi
            )
        }

        for (i in 1..3) {
            val x = solBosluk + (g * i / 4f)
            canvas.drawLine(x, ustBosluk, x, altSinir, izgaraBoyasi)
        }
        canvas.drawLine(sagSinir, ustBosluk, sagSinir, altSinir, izgaraBoyasi)

        // 2) Grafik alani (zoom ve pan kirpma)
        val kenarPay = if (mumModu) 22f else 0f
        val toplamGenislik = (g * olcek - kenarPay * 2).coerceAtLeast(1f)
        val adimX = toplamGenislik / (veriler.size - 1)

        canvas.save()
        canvas.clipRect(solBosluk, ustBosluk - 10f, sagSinir, altSinir + 10f)

        if (mumModu) {
            // GERCEK OHLC MUM GRAFIGI (Candlestick)
            val mumGenislik = (adimX * 0.6f).coerceIn(6f, 34f)
            for (i in veriler.indices) {
                val veri = veriler[i]
                val x = solBosluk + kenarPay + kaydirmaX + i * adimX
                if (x < solBosluk - 40f || x > sagSinir + 40f) continue

                val acilis = veri.acilisGramTl
                val kapanis = veri.ortalamaGramTl
                val yuksek = max(veri.enYuksekGramTl, max(acilis, kapanis))
                val dusuk = min(veri.enDusukGramTl, min(acilis, kapanis))

                val artisMi = kapanis >= acilis
                val mumRenk = if (artisMi) yesilMumRengi else kirmiziMumRengi
                mumGovdeBoyasi.color = mumRenk
                mumFitilBoyasi.color = mumRenk

                // Fitil (High - Low)
                canvas.drawLine(x, fiyatToY(yuksek), x, fiyatToY(dusuk), mumFitilBoyasi)

                // Govde (Open - Close)
                val yAcilis = fiyatToY(acilis)
                val yKapanis = fiyatToY(kapanis)
                var ust = min(yAcilis, yKapanis)
                var alt = max(yAcilis, yKapanis)
                if (alt - ust < 4f) {
                    ust -= 2f
                    alt += 2f
                }
                val govde = RectF(x - mumGenislik / 2f, ust, x + mumGenislik / 2f, alt)
                canvas.drawRoundRect(govde, 3f, 3f, mumGovdeBoyasi)
            }
        } else {
            // CIZGI GRAFIGI (Area Chart)
            val cizgiYolu = Path()
            val alanYolu = Path()

            for (i in veriler.indices) {
                val x = solBosluk + kaydirmaX + i * adimX
                val y = fiyatToY(veriler[i].ortalamaGramTl)

                if (i == 0) {
                    cizgiYolu.moveTo(x, y)
                    alanYolu.moveTo(x, altSinir)
                    alanYolu.lineTo(x, y)
                } else {
                    cizgiYolu.lineTo(x, y)
                    alanYolu.lineTo(x, y)
                }
                if (i == veriler.lastIndex) {
                    alanYolu.lineTo(x, altSinir)
                    alanYolu.close()
                }
            }

            val ustRenk = Color.argb(95, Color.red(anaRenk), Color.green(anaRenk), Color.blue(anaRenk))
            val altRenk = Color.argb(5, Color.red(anaRenk), Color.green(anaRenk), Color.blue(anaRenk))
            alanBoyasi.shader = LinearGradient(
                0f, ustBosluk, 0f, altSinir,
                ustRenk, altRenk,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(alanYolu, alanBoyasi)
            canvas.drawPath(cizgiYolu, cizgiBoyasi)

            val noktaYaricap = if (veriler.size > 20 && olcek < 1.5f) 3.5f else 5.5f
            for (i in veriler.indices) {
                val x = solBosluk + kaydirmaX + i * adimX
                if (x < solBosluk - 20f || x > sagSinir + 20f) continue
                canvas.drawCircle(x, fiyatToY(veriler[i].ortalamaGramTl), noktaYaricap, noktaBoyasi)
            }
        }

        // Hareketli Ortalama (MA5) trend cizgisi
        if (maGoster && veriler.size >= 5) {
            val maYolu = Path()
            var basladi = false
            for (i in 4 until veriler.size) {
                val ort = (0..4).sumOf { veriler[i - it].ortalamaGramTl } / 5.0
                val x = solBosluk + kenarPay + kaydirmaX + i * adimX
                val y = fiyatToY(ort)
                if (!basladi) {
                    maYolu.moveTo(x, y)
                    basladi = true
                } else {
                    maYolu.lineTo(x, y)
                }
            }
            canvas.drawPath(maYolu, maBoyasi)
        }

        // Son fiyat kesikli cizgisi
        val sonFiyatY = fiyatToY(veriler.last().ortalamaGramTl)
        canvas.drawLine(solBosluk, sonFiyatY, sagSinir, sonFiyatY, sonFiyatCizgiBoyasi)

        // 3) Secili nokta Crosshair (arti imleci)
        if (seciliIndeks in veriler.indices) {
            val secili = veriler[seciliIndeks]
            val sx = solBosluk + kenarPay + kaydirmaX + seciliIndeks * adimX
            val sy = fiyatToY(secili.ortalamaGramTl)

            canvas.drawLine(sx, ustBosluk, sx, altSinir, imlecBoyasi)
            canvas.drawLine(solBosluk, sy, sagSinir, sy, imlecBoyasi)
            if (!mumModu) {
                canvas.drawCircle(sx, sy, 9f, noktaBoyasi)
                canvas.drawCircle(sx, sy, 9f, seciliHalkaBoyasi)
            }
        }

        canvas.restore()

        // Sag eksende son/secili fiyat renkli etiketi
        val etiketFiyat = if (seciliIndeks in veriler.indices) {
            veriler[seciliIndeks].ortalamaGramTl
        } else {
            veriler.last().ortalamaGramTl
        }
        val etiketY = fiyatToY(etiketFiyat).coerceIn(ustBosluk + 16f, altSinir - 16f)
        etiketKutuBoyasi.color = anaRenk
        val etiketKutu = RectF(sagSinir + 4f, etiketY - 15f, width - 6f, etiketY + 15f)
        canvas.drawRoundRect(etiketKutu, 6f, 6f, etiketKutuBoyasi)
        canvas.drawText(
            String.format(Locale.getDefault(), "%.2f", etiketFiyat),
            sagSinir + 10f,
            etiketY + 7f,
            etiketYaziBoyasi
        )

        // 4) Alt zaman/tarih etiketleri
        val gorunurBas = ((-kaydirmaX) / adimX).roundToInt().coerceIn(0, veriler.lastIndex)
        val gorunurBit = ((g - kaydirmaX) / adimX).roundToInt().coerceIn(0, veriler.lastIndex)
        val gorunurOrta = (gorunurBas + gorunurBit) / 2

        canvas.drawText(kisaTarih(veriler[gorunurBas].tarih), solBosluk, height - 11f, eksenYaziBoyasi)
        val ortaYazi = kisaTarih(veriler[gorunurOrta].tarih)
        canvas.drawText(
            ortaYazi,
            solBosluk + g / 2f - eksenYaziBoyasi.measureText(ortaYazi) / 2f,
            height - 11f,
            eksenYaziBoyasi
        )
        val sonYazi = kisaTarih(veriler[gorunurBit].tarih)
        canvas.drawText(sonYazi, sagSinir - eksenYaziBoyasi.measureText(sonYazi), height - 11f, eksenYaziBoyasi)

        // 5) Ust bilgi kutusu (dar pencerede tasmamasi icin kisa format)
        val ustMetin = if (seciliIndeks in veriler.indices) {
            val s = veriler[seciliIndeks]
            val degisimStr = when {
                s.degisimYuzdesi == null -> ""
                s.degisimYuzdesi >= 0 -> String.format(Locale.getDefault(), " +%%%.2f", s.degisimYuzdesi)
                else -> String.format(Locale.getDefault(), " -%%%.2f", abs(s.degisimYuzdesi))
            }
            if (mumModu && !darPencere) {
                String.format(
                    Locale.getDefault(),
                    "%s | A:%.2f Y:%.2f D:%.2f K:%.2f%s",
                    kisaTarih(s.tarih), s.acilisGramTl, s.enYuksekGramTl,
                    s.enDusukGramTl, s.ortalamaGramTl, degisimStr
                )
            } else {
                String.format(
                    Locale.getDefault(),
                    "%s | %.2f %s%s",
                    tamTarih(s.tarih), s.ortalamaGramTl, birim, degisimStr
                )
            }
        } else {
            val modAdi = if (mumModu) "Mum" else "Çizgi"
            val maAdi = if (maGoster) " • MA5" else ""
            if (darPencere) {
                String.format(Locale.getDefault(), "%s%s • %.1fx", modAdi, maAdi, olcek)
            } else {
                String.format(Locale.getDefault(), "%s%s • %.1fx • Dokun / Büyüt", modAdi, maAdi, olcek)
            }
        }

        val maxKutuGenislik = (width - solBosluk - 12f).coerceAtLeast(60f)
        val kutuGenislik = (kutuYaziBoyasi.measureText(ustMetin) + 22f).coerceAtMost(maxKutuGenislik)
        val kutu = RectF(solBosluk, 10f, solBosluk + kutuGenislik, 46f)
        canvas.drawRoundRect(kutu, 9f, 9f, kutuArkaPlanBoyasi)
        canvas.drawRoundRect(kutu, 9f, 9f, kutuKenarBoyasi)
        canvas.save()
        canvas.clipRect(kutu)
        canvas.drawText(ustMetin, solBosluk + 11f, 34f, kutuYaziBoyasi)
        canvas.restore()
    }

    private fun kisaTarih(tarih: String): String {
        if (tarih.contains(":")) return tarih // Saatlik veri ("10.12 14:00")
        val p = tarih.split("-")
        return if (p.size == 3) "${p[2]}.${p[1]}" else tarih
    }

    private fun tamTarih(tarih: String): String {
        if (tarih.contains(":")) return tarih
        val p = tarih.split("-")
        return if (p.size == 3) "${p[2]}.${p[1]}.${p[0]}" else tarih
    }
}
