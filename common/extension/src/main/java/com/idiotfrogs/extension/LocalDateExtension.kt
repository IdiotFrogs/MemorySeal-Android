package com.idiotfrogs.extension

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

fun LocalDate?.toYearMonthDay(): String =
    "${this?.year}. ${this?.month?.number.toString().padStart(2, '0')}. ${this?.day.toString().padStart(2, '0')}"

fun LocalDate?.toYearMonthDayWeek(): String =
    "${this?.year}. ${this?.month?.number.toString().padStart(2, '0')}. ${this?.day.toString().padStart(2, '0')}. ${this?.dayOfWeek?.toKoreanShort()}"

private fun DayOfWeek.toKoreanShort(): String = when (this) {
    DayOfWeek.MONDAY -> "(월)"
    DayOfWeek.TUESDAY -> "(화)"
    DayOfWeek.WEDNESDAY -> "(수)"
    DayOfWeek.THURSDAY -> "(목)"
    DayOfWeek.FRIDAY -> "(금)"
    DayOfWeek.SATURDAY -> "(토)"
    DayOfWeek.SUNDAY -> "(일)"
}

@OptIn(ExperimentalTime::class)
fun LocalDate?.toOpenRemainingText(todayEpochDay: Long? = null): String {
    if (this == null) return "묻기 전"

    val today = todayEpochDay ?: Clock.System.todayIn(TimeZone.of("Asia/Seoul")).toEpochDays()
    val diff = toEpochDays() - today

    return when {
        diff > 0L -> "오픈까지 ${diff}일 남음"
        diff == 0L -> "오픈 당일"
        else -> "오픈"
    }
}

@OptIn(ExperimentalTime::class)
fun LocalDate?.toDdayCount(todayEpochDay: Long? = null): String? {
    if (this == null) return null

    val today = todayEpochDay ?: Clock.System.todayIn(TimeZone.of("Asia/Seoul")).toEpochDays()
    val diff = toEpochDays() - today

    return when {
        diff > 0L -> "D-$diff"
        diff == 0L -> "D-Day"
        else -> null // 해당 케이스는 오류 상황이라 표시 x
    }
}
