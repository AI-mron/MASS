package com.starvoniq.mpesamonitor.sms

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale

data class ParsedMpesaMessage(val reference:String,val senderName:String,val maskedPhone:String,val amountMinor:Long,val transactionDateTimeMillis:Long)
sealed interface SmsParseResult {
 data class Success(val transaction:ParsedMpesaMessage):SmsParseResult
 data class Failure(val reason:String):SmsParseResult
}
object MpesSmsParser {
 private val spamAlertPrefixRegex=Regex("^\\s*Spam\\s+Alert\\s*:\\s*",RegexOption.IGNORE_CASE)
 private val referenceRegex=Regex("^\\s*([A-Z0-9]{8,12})\\s+Confirmed\\b",RegexOption.IGNORE_CASE)
 private val amountRegex=Regex("\\bYou have received\\s+Ksh\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",RegexOption.IGNORE_CASE)
 private val receivedMoneyMessageRegex=Regex("^\\s*(?:Spam\\s+Alert\\s*:\\s*)?[A-Z0-9]{8,12}\\s+Confirmed\\b.*?\\bYou have received\\s+Ksh\\s*[0-9]",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
 // Accept both 12-hour (7:58 PM) and 24-hour (19:58) clocks. Some test
 // messages contain a redundant but consistent marker (19:58 PM).
 private val detailsRegex=Regex("\\bfrom\\s+(.+?)\\s+(0\\d{3}\\*{3}\\d{3}|254\\d{3}\\*{3}\\d{3})\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+at\\s+(\\d{1,2}:\\d{2}(?:\\s*[AP]M)?)\\b",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
 private val shortDate=DateTimeFormatterBuilder().appendPattern("d/M/").appendValueReduced(ChronoField.YEAR,2,2,2000).toFormatter(Locale.ENGLISH)
 private val fullDate=DateTimeFormatter.ofPattern("d/M/uuuu",Locale.ENGLISH)
 private val twelveHourTime=DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("h:mm a").toFormatter(Locale.ENGLISH)
 private val twentyFourHourTime=DateTimeFormatter.ofPattern("H:mm",Locale.ENGLISH)

 private fun parseTransactionTime(value:String):LocalTime {
  val normalized=value.trim().uppercase(Locale.ENGLISH).replace(Regex("\\s+")," ")
  val marker=Regex("([AP])M$").find(normalized)?.groupValues?.get(1)
  val clock=normalized.replace(Regex("\\s*[AP]M$"),"").trim()
  val hour=clock.substringBefore(':').toInt()
  if(marker==null) return LocalTime.parse(clock,twentyFourHourTime)

  // Conventional 1-12 hour values use normal AM/PM conversion.
  if(hour in 1..12) return LocalTime.parse(normalized,twelveHourTime)

  // For 00 or 13-23, accept only a matching redundant AM/PM marker.
  val isConsistent = when {
   hour == 0 -> marker == "A"
   hour in 13..23 -> marker == "P"
   else -> false
  }
  require(isConsistent) { "The AM/PM marker conflicts with the 24-hour time." }
  return LocalTime.parse(clock,twentyFourHourTime)
 }

 fun isReceivedMoneyMessage(message:String):Boolean {
  return receivedMoneyMessageRegex.containsMatchIn(message.replace(160.toChar(), ' ').trim())
 }

 fun parse(message:String):SmsParseResult {
  // Safaricom may prepend this warning to otherwise valid M-Pesa confirmations.
  // Strip it only at the beginning; keep the original SMS untouched in storage.
  val text=message.replace(160.toChar(), ' ').replace(spamAlertPrefixRegex, "").trim()
  if(text.isBlank()) return SmsParseResult.Failure("The message is empty.")
  val reference=referenceRegex.find(text)?.groupValues?.get(1) ?: return SmsParseResult.Failure("A complete M-Pesa transaction reference was not found.")
  val amountText=amountRegex.find(text)?.groupValues?.get(1) ?: return SmsParseResult.Failure("The received amount could not be found.")
  val amount=try { BigDecimal(amountText.replace(",","")).movePointRight(2).setScale(0,RoundingMode.UNNECESSARY).longValueExact() }
   catch(_:Exception){return SmsParseResult.Failure("The received amount is invalid.")}
  val details=detailsRegex.find(text) ?: return SmsParseResult.Failure("The payer name, masked phone, date, or time is missing or not recognised.")
  val name=details.groupValues[1].replace(Regex("\\s+")," ").trim()
  val phone=details.groupValues[2]
  val dateText=details.groupValues[3]
  val timeText=details.groupValues[4]
  if(name.isBlank()) return SmsParseResult.Failure("The payer name is missing.")
  val timestamp=try {
   val date=if(dateText.substringAfterLast('/').length==2) LocalDate.parse(dateText,shortDate) else LocalDate.parse(dateText,fullDate)
   LocalDateTime.of(date,parseTransactionTime(timeText)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
  } catch(_:Exception){return SmsParseResult.Failure("The transaction date or time is invalid.")}
  return SmsParseResult.Success(ParsedMpesaMessage(reference.uppercase(Locale.ENGLISH),name,phone,amount,timestamp))
 }
}
