package com.starvoniq.mpesamonitor.sms
object PhoneNumberMatcher {
 fun normalize(number:String):String {
  val digits=number.filter(Char::isDigit)
  return when {
   digits.startsWith("0") && digits.length==10 -> "254"+digits.drop(1)
   digits.startsWith("254") -> digits
   else -> digits
  }
 }
 fun matches(selected:String,incoming:String):Boolean {
  val a=normalize(selected); val b=normalize(incoming)
  return a.isNotBlank() && a==b
 }
}
