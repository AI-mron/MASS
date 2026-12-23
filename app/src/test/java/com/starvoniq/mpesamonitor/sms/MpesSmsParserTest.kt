package com.starvoniq.mpesamonitor.sms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class MpesSmsParserTest {
 private val sms="UL9A2B3C4D Confirmed.You have received Ksh990.00 from SAM NG 0721***371 on 17/12/26 at 12:48 PM New M-PESA balance is Ksh990.00. Invest & earn daily interest with ZIIDI on https://saf.cx/cF6ir"
 @Test fun parsesFieldsAndDoesNotUseBalanceAsAmount(){
  val result=MpesSmsParser.parse(sms);assertTrue(result is SmsParseResult.Success)
  val p=(result as SmsParseResult.Success).transaction
  assertEquals("UL9A2B3C4D",p.reference);assertEquals("SAM NG",p.senderName)
  assertEquals("0721***371",p.maskedPhone);assertEquals(99000L,p.amountMinor)
 }
 @Test fun parsesSafaricomSpamAlertPrefixedMessage(){
  val prefixed="Spam Alert:"+sms
  val result=MpesSmsParser.parse(prefixed);assertTrue(result is SmsParseResult.Success)
  val p=(result as SmsParseResult.Success).transaction
  assertEquals("UL9A2B3C4D",p.reference);assertEquals("SAM NG",p.senderName)
  assertEquals("0721***371",p.maskedPhone);assertEquals(99000L,p.amountMinor)
 }
 @Test fun parsesSpamAlertPrefixCaseInsensitivelyWithWhitespace(){
  val prefixed="  sPaM   aLeRt :   "+sms
  assertTrue(MpesSmsParser.parse(prefixed) is SmsParseResult.Success)
 }
 @Test fun parsesCommaSeparatedAmounts(){
  val result=MpesSmsParser.parse(sms.replace("Ksh990.00","Ksh12,990.50"))
  assertTrue(result is SmsParseResult.Success);assertEquals(1299050L,(result as SmsParseResult.Success).transaction.amountMinor)
 }
 @Test fun parsesTwentyFourHourTimeWithRedundantPmMarker(){
  val sample="Spam Alert:UL9A2B3C4D Confirmed.You have received Ksh100.00 from Jose K 0791***371 on 20/12/26 at 19:58 PM New M-PESA balance is Ksh100.00."
  val result=MpesSmsParser.parse(sample)
  assertTrue("Expected 19:58 PM to parse, got $result",result is SmsParseResult.Success)
 }
 @Test fun parsesTwentyFourHourTimeWithoutMarker(){
  val result=MpesSmsParser.parse(sms.replace("12:48 PM","19:58"))
  assertTrue(result is SmsParseResult.Success)
 }
 @Test fun rejectsContradictoryTwentyFourHourTimeMarker(){
  val result=MpesSmsParser.parse(sms.replace("12:48 PM","19:58 AM"))
  assertTrue(result is SmsParseResult.Failure)
 }
 @Test fun rejectsInvalidCalendarDate(){
  val result=MpesSmsParser.parse(sms.replace("17/12/26","32/12/26"))
  assertTrue(result is SmsParseResult.Failure)
 }
 @Test fun doesNotTreatMpesaBalanceAsReceivedAmount(){
  val noReceivedAmount=sms.replace("You have received Ksh990.00","You have received an amount")
  assertTrue(MpesSmsParser.parse(noReceivedAmount) is SmsParseResult.Failure)
 }
 @Test fun identifiesReceivedMoneyConfirmation(){
  assertTrue(MpesSmsParser.isReceivedMoneyMessage(sms))
  assertTrue(MpesSmsParser.isReceivedMoneyMessage("Spam Alert: "+sms))
 }
 @Test fun ignoresSentMoneyMessages(){
  val sent="QGH7K2L9P1 Confirmed. You have sent Ksh100.00 to JANE DOE 0712345678 on 21/12/26 at 10:30 AM."
  assertTrue(!MpesSmsParser.isReceivedMoneyMessage(sent))
 }
 @Test fun ignoresFulizaMessages(){
  val fuliza="QGH7K2L9P1 Confirmed. Fuliza M-PESA amount Ksh100.00 has been deducted."
  assertTrue(!MpesSmsParser.isReceivedMoneyMessage(fuliza))
 }
 @Test fun ignoresWithdrawalsAndOtherTransactions(){
  val withdrawal="QGH7K2L9P1 Confirmed. You have withdrawn Ksh500.00 from 123456."
  assertTrue(!MpesSmsParser.isReceivedMoneyMessage(withdrawal))
 }
 @Test fun incompleteReceivedReceiptIsStillClassifiedForReview(){
  val incomplete="QGH7K2L9P1 Confirmed. You have received Ksh100.00"
  assertTrue(MpesSmsParser.isReceivedMoneyMessage(incomplete))
  assertTrue(MpesSmsParser.parse(incomplete) is SmsParseResult.Failure)
 }
 @Test fun rejectsIncompleteReference(){assertTrue(MpesSmsParser.parse(sms.replace("UL9A2B3C4D","UL123")) is SmsParseResult.Failure)}
 @Test fun rejectsUnconfirmedMessages(){assertTrue(MpesSmsParser.parse(sms.replace("Confirmed.","Pending.")) is SmsParseResult.Failure)}
}
