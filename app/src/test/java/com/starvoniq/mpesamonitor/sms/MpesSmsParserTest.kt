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
 @Test fun parsesCommaSeparatedAmounts(){
  val result=MpesSmsParser.parse(sms.replace("Ksh990.00","Ksh12,990.50"))
  assertTrue(result is SmsParseResult.Success);assertEquals(1299050L,(result as SmsParseResult.Success).transaction.amountMinor)
 }
 @Test fun doesNotTreatM-PesaBalanceAsReceivedAmount(){\n  val noReceivedAmount=sms.replace("You have received Ksh990.00","You have received an amount")\n  assertTrue(MpesSmsParser.parse(noReceivedAmount) is SmsParseResult.Failure)\n }\n @Test fun rejectsIncompleteReference(){assertTrue(MpesSmsParser.parse(sms.replace("UL9A2B3C4D","UL123")) is SmsParseResult.Failure)}
 @Test fun rejectsUnconfirmedMessages(){assertTrue(MpesSmsParser.parse(sms.replace("Confirmed.","Pending.")) is SmsParseResult.Failure)}
}
