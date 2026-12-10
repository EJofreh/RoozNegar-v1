package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class JalaliDate(val year: Int, val month: Int, val day: Int)

object JalaliCalendar {
    val JALALI_MONTHS = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    val JALALI_DAYS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    val HOLIDAYS_1405: Map<String, String> = mapOf(
        "1405-01-01" to "آغاز نوروز و عید سعید فطر",
        "1405-01-02" to "عید نوروز و تعطیل به مناسبت عید فطر",
        "1405-01-03" to "عید نوروز",
        "1405-01-04" to "عید نوروز",
        "1405-01-12" to "روز جمهوری اسلامی ایران",
        "1405-01-13" to "روز طبیعت",
        "1405-03-06" to "عید سعید قربان",
        "1405-03-14" to "عید غدیر خم و رحلت امام خمینی (ره)",
        "1405-03-15" to "قیام ۱۵ خرداد",
        "1405-04-03" to "تاسوعای حسینی",
        "1405-04-04" to "عاشورای حسینی",
        "1405-05-13" to "اربعین حسینی",
        "1405-05-21" to "رحلت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)",
        "1405-05-22" to "شهادت امام رضا (ع)",
        "1405-05-30" to "شهادت امام حسن عسکری (ع)",
        "1405-06-08" to "میلاد رسول اکرم (ص) و امام جعفر صادق (ع)",
        "1405-08-22" to "شهادت حضرت زهرا (س)",
        "1405-10-02" to "ولادت امام علی (ع) و روز پدر",
        "1405-10-16" to "مبعث حضرت رسول اکرم (ص)",
        "1405-11-04" to "ولادت حضرت قائم (عج) و جشن نیمه شعبان",
        "1405-11-22" to "پیروزی انقلاب اسلامی ایران",
        "1405-12-09" to "شهادت حضرت علی (ع)",
        "1405-12-19" to "عید سعید فطر",
        "1405-12-20" to "تعطیل به مناسبت عید سعید فطر",
        "1405-12-29" to "روز ملی شدن صنعت نفت ایران"
    )

    fun toJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gYear = gy
        var jy = if (gYear <= 1600) 0 else 979
        gYear -= if (gYear <= 1600) 621 else 1600
        val gy2 = if (gm > 2) gYear + 1 else gYear
        var days = (365 * gYear) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) - 80 + gd + gdm[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        jy += (days - 1) / 365
        if (days > 365) days = (days - 1) % 365
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        var jYear = jy
        var gy = if (jYear <= 979) 621 else 1600
        jYear -= if (jYear <= 979) 0 else 979
        var days = (365 * jYear) + ((jYear / 33) * 8) + (((jYear % 33) + 3) / 4) + 78 + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        gy += 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days -= 1
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        gy += (days - 1) / 365
        if (days > 365) days = (days - 1) % 365
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun isJalaliLeap(jy: Int): Boolean {
        val breaks = intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)
        return (jy % 33) in breaks
    }

    fun monthLength(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        isJalaliLeap(jy) -> 30
        else -> 29
    }

    fun isoFromCalendar(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun todayIso(): String = isoFromCalendar(Calendar.getInstance())

    fun addDaysIso(iso: String, days: Int): String {
        val parts = iso.split("-").mapNotNull { it.toIntOrNull() }
        if (parts.size != 3) return todayIso()
        val cal = Calendar.getInstance().apply {
            set(parts[0], parts[1] - 1, parts[2], 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return isoFromCalendar(cal)
    }

    fun toJalaliFromIso(iso: String): JalaliDate? {
        val parts = iso.split("-").mapNotNull { it.toIntOrNull() }
        if (parts.size != 3) return null
        return toJalali(parts[0], parts[1], parts[2])
    }

    fun firstWeekdayOfShamsiMonth(jy: Int, jm: Int): Int {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, 1)
        val cal = Calendar.getInstance().apply {
            set(gy, gm - 1, gd, 12, 0, 0)
        }
        // Calendar.SUNDAY=1 .. SATURDAY=7 -> Saturday=0, Sunday=1 ... Friday=6
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun toPersianDigits(input: String): String {
        val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(persian[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun Int.toFa(): String = toPersianDigits(this.toString())

    fun formatShamsiFromIso(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        val j = toJalaliFromIso(iso) ?: return iso
        val monthName = JALALI_MONTHS.getOrElse(j.month - 1) { "" }
        return "${toPersianDigits(j.day.toString())} $monthName ${toPersianDigits(j.year.toString())}"
    }

    fun formatGregorianFromIso(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date: Date = parser.parse(iso) ?: return iso
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatDisplayDate(iso: String?, calendarType: String): String {
        if (iso.isNullOrBlank()) return "—"
        return if (calendarType == "gregorian") formatGregorianFromIso(iso) else formatShamsiFromIso(iso)
    }

    fun getHolidayForIso(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        val j = toJalaliFromIso(iso) ?: return null
        val key = String.format(Locale.US, "%04d-%02d-%02d", j.year, j.month, j.day)
        return HOLIDAYS_1405[key]
    }
}
