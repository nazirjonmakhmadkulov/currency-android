package com.developer.common

import android.annotation.SuppressLint
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@SuppressLint("SimpleDateFormat")
object Utils {
    private val parser = SimpleDateFormat("yyyy-MM-dd")

    fun getDate(): String {
        return parser.format(Calendar.getInstance().time)
    }

    fun getDateFormat(date: String): String {
        val formatter = SimpleDateFormat("dd.MM.yyyy")
        return formatter.format(parser.parse(date)!!)
    }

    fun getYearAge(): String {
        val cal = Calendar.getInstance()
        cal.time = Date()
        cal.add(Calendar.MONTH, -12)
        return parser.format(cal.time)
    }

    fun dateFormatDb(date: String): String {
        val formatter = SimpleDateFormat("dd.MM.yyyy")
        return parser.format(formatter.parse(date)!!)
    }

    fun dateFormatChart(date: String): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd")
        val parser = SimpleDateFormat("dd MMM")
        return parser.format(formatter.parse(date)!!)
    }
}

fun Double.format(): String {
    val dec = DecimalFormat("#.####")
    dec.roundingMode = RoundingMode.CEILING
    return dec.format(this)
}