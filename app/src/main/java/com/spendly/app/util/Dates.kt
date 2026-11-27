package com.spendly.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

val zone: ZoneId get() = ZoneId.systemDefault()

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
fun Long.toLocalDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()
fun LocalDate.startMillis(): Long = atStartOfDay(zone).toInstant().toEpochMilli()
fun LocalDate.endMillis(): Long = plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
fun LocalDateTime.millis(): Long = atZone(zone).toInstant().toEpochMilli()
fun YearMonth.startMillis(): Long = atDay(1).startMillis()
fun YearMonth.endMillis(): Long = atEndOfMonth().endMillis()

fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val shortDate = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val fullDate = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
private val dayHeader = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val monthShort = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH)
private val inputDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)

fun Long.fmtTime(): String = toLocalDateTime().format(timeFmt)
fun Long.fmtShort(): String = toLocalDate().format(shortDate)
fun Long.fmtFull(): String = toLocalDate().format(fullDate)
fun LocalDate.fmtDayHeader(): String = format(dayHeader)
fun LocalDate.fmtFull(): String = format(fullDate)
fun LocalDate.fmtInput(): String = format(inputDate)
fun LocalTime.fmt(): String = format(timeFmt)
fun YearMonth.fmt(): String = format(monthYear)
fun YearMonth.fmtShort(): String = format(monthShort)

fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}
