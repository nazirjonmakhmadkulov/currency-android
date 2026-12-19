package com.developer.designsystem.icons

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.developer.designsystem.R

fun Context.getImageRes(img: String): Drawable? = ContextCompat.getDrawable(this, flagRes(img))

@DrawableRes
fun flagRes(img: String): Int =
    when (img) {
        "AUD" -> R.drawable.flag_aud
        "DZD" -> R.drawable.flag_dzd
        "AED" -> R.drawable.flag_aed
        "SAR" -> R.drawable.flag_sar
        "ARS" -> R.drawable.flag_ars
        "AMD" -> R.drawable.flag_amd
        "AFN" -> R.drawable.flag_afn
        "BYN" -> R.drawable.flag_byn
        "BGN" -> R.drawable.flag_bgn
        "VND" -> R.drawable.flag_vnd
        "GEL" -> R.drawable.flag_gel
        "DKK" -> R.drawable.flag_dkk
        "NZD" -> R.drawable.flag_nzd
        "USD" -> R.drawable.flag_usd
        "GBP" -> R.drawable.flag_gbp
        "IDR" -> R.drawable.flag_idr
        "IQD" -> R.drawable.flag_iqd
        "ISK" -> R.drawable.flag_isk
        "ILS" -> R.drawable.flag_ils
        "EUR" -> R.drawable.flag_eur
        "CAD" -> R.drawable.flag_cad
        "COP" -> R.drawable.flag_cop
        "KRW" -> R.drawable.flag_krw
        "KWD" -> R.drawable.flag_kwd
        "KZT" -> R.drawable.flag_kzt
        "QAR" -> R.drawable.flag_qar
        "KGS" -> R.drawable.flag_kgs
        "PLN" -> R.drawable.flag_pln
        "LBP" -> R.drawable.flag_lbp
        "MYR" -> R.drawable.flag_myr
        "HUF" -> R.drawable.flag_huf
        "MXN" -> R.drawable.flag_mxn
        "EGP" -> R.drawable.flag_egp
        "MDL" -> R.drawable.flag_mdl
        "MNT" -> R.drawable.flag_mnt
        "NPR" -> R.drawable.flag_npr
        "NGN" -> R.drawable.flag_ngn
        "NOK" -> R.drawable.flag_nok
        "AZN" -> R.drawable.flag_azn
        "PKR" -> R.drawable.flag_pkr
        "RON" -> R.drawable.flag_ron
        "RUB" -> R.drawable.flag_rub
        "RSD" -> R.drawable.flag_rsd
        "SGD" -> R.drawable.flag_sgd
        "SYP" -> R.drawable.flag_syp
        "THB" -> R.drawable.flag_thb
        "TWD" -> R.drawable.flag_twd
        "TND" -> R.drawable.flag_tnd
        "TRY" -> R.drawable.flag_try
        "TMT" -> R.drawable.flag_tmt
        "UZS" -> R.drawable.flag_uzs
        "UAH" -> R.drawable.flag_uah
        "OMR" -> R.drawable.flag_omr
        "JOD" -> R.drawable.flag_jod
        "PHP" -> R.drawable.flag_php
        "INR" -> R.drawable.flag_inr
        "HKD" -> R.drawable.flag_hkd
        "CZK" -> R.drawable.flag_czk
        "CLP" -> R.drawable.flag_clp
        "CNY" -> R.drawable.flag_cny
        "JPY" -> R.drawable.flag_jpy
        "ZAR" -> R.drawable.flag_zar
        "CHF" -> R.drawable.flag_chf
        "SEK" -> R.drawable.flag_sek
        "IRR" -> R.drawable.flag_irr
        "TJS" -> R.drawable.flag_tjs
        else -> R.drawable.flag_tjs
    }
