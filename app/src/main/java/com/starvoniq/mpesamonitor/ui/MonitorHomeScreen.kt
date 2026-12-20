package com.starvoniq.mpesamonitor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.starvoniq.mpesamonitor.MonitorViewModel
import com.starvoniq.mpesamonitor.data.SmsIssueEntity
import com.starvoniq.mpesamonitor.data.TransactionEntity
import com.starvoniq.mpesamonitor.sms.MpesSmsParser
import com.starvoniq.mpesamonitor.sms.SmsParseResult
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonitorHomeScreen(vm:MonitorViewModel,onChooseSender:()->Unit,onRequestPermission:()->Unit) {
 val transactions by vm.transactions.collectAsStateWithLifecycle()
 val count by vm.count.collectAsStateWithLifecycle()
 val total by vm.totalMinor.collectAsStateWithLifecycle()
 val issues by vm.issues.collectAsStateWithLifecycle()
 val sender by vm.sender.collectAsStateWithLifecycle()
 val permission by vm.permission.collectAsStateWithLifecycle()
 var testOpen by rememberSaveable { mutableStateOf(false) }

 LazyColumn(
  modifier=Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=16.dp),
  verticalArrangement=Arrangement.spacedBy(12.dp)
 ) {
  item {
   Column(Modifier.fillMaxWidth().padding(top=22.dp,bottom=4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
    Text("M-Pesa Monitor",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
    Text("Payment activity at a glance",color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
  item {
   Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
    SummaryCard("Transactions",count.toString(),Modifier.weight(1f))
    SummaryCard("Amount received","KSh ${money(total)}",Modifier.weight(1f))
   }
  }
  item {
   Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
       Text("Monitoring source",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
       Text(sender?.let { "${it.name} · ${it.number}" } ?: "No contact selected",color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
      OutlinedButton(onClick=onChooseSender){Text(if(sender==null) "Choose" else "Change")}
     }
     if(sender==null) Text("Choose the contact saved as MPESA00. Monitoring uses its actual phone number.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     else if(!permission) {
      Text("SMS access is required to detect incoming confirmations.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Button(onClick=onRequestPermission){Text("Enable SMS access")}
     } else Text("SMS monitoring is enabled for this contact.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)
    }
   }
  }
  item {
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
    Text("Recent payments",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
    TextButton(onClick={testOpen=true}){Text("Test message")}
   }
  }
  if(transactions.isEmpty()) item { EmptyState("No payments yet","Confirmed payments from the selected contact will appear here.") }
  else items(transactions,key={it.reference}) { TransactionCard(it) }

  if(issues.isNotEmpty()) {
   item {
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
     Text("Messages needing review",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
     Text("${issues.size} message(s) could not be recognised as a valid payment.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
   }
   items(issues,key={"issue-${it.id}"}) { IssueCard(it) }
  }
  item { Spacer(Modifier.height(16.dp)) }
 }
 if(testOpen) ManualTestDialog { testOpen=false }
}

@Composable private fun SummaryCard(label:String,value:String,modifier:Modifier=Modifier) {
 Card(modifier,shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text(label,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Text(value,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
  }
 }
}

@Composable private fun TransactionCard(item:TransactionEntity) {
 var expanded by rememberSaveable(item.reference){mutableStateOf(false)}
 Card(Modifier.fillMaxWidth().clickable{expanded=!expanded},shape=RoundedCornerShape(16.dp)) {
  Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
     Text(item.senderName,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
     Text("${item.maskedPhone} · ${dateTime(item.transactionDateTimeMillis)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text("KSh ${money(item.amountMinor)}",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
   }
   if(expanded) {
    HorizontalDivider()
    Detail("Reference",item.reference)
    Detail("Payer",item.senderName)
    Detail("Phone",item.maskedPhone)
    Detail("Date and time",dateTime(item.transactionDateTimeMillis))
    Detail("SMS sender",item.originatingAddress)
    Text("Original message",fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.labelLarge)
    Text(item.originalSms,style=MaterialTheme.typography.bodySmall)
   } else Text("Tap to view details",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}

@Composable private fun IssueCard(item:SmsIssueEntity) {
 var expanded by rememberSaveable(item.id){mutableStateOf(false)}
 Card(Modifier.fillMaxWidth().clickable{expanded=!expanded},shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
   Text(item.reason,fontWeight=FontWeight.Medium)
   Text("${item.originatingAddress} · ${dateTime(item.receivedAtMillis)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   if(expanded){HorizontalDivider();Text(item.originalSms,style=MaterialTheme.typography.bodySmall)}
   else Text("Tap to inspect message",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}

@Composable private fun EmptyState(title:String,message:String) {
 Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
  Column(Modifier.fillMaxWidth().padding(26.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
   Text(message,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}

@Composable private fun Detail(label:String,value:String) {
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
  Text(label,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text(value,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Medium)
 }
}

@Composable private fun ManualTestDialog(onDismiss:()->Unit) {
 var message by rememberSaveable{mutableStateOf("")}
 var parsed by remember{mutableStateOf<SmsParseResult?>(null)}
 AlertDialog(
  onDismissRequest=onDismiss,
  title={Text("Test an M-Pesa message")},
  text={
   Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
    Text("Paste a confirmation SMS to test the same parser used for incoming messages. This preview is not saved or counted.",style=MaterialTheme.typography.bodySmall)
    OutlinedTextField(message,{message=it;parsed=null},modifier=Modifier.fillMaxWidth(),minLines=4,maxLines=7,label={Text("SMS message")})
    OutlinedButton(onClick={parsed=MpesSmsParser.parse(message)},enabled=message.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("Parse message")}
    when(val result=parsed) {
     is SmsParseResult.Success -> {
      val p=result.transaction
      Text("Parsed successfully",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold)
      Detail("Reference",p.reference);Detail("Payer",p.senderName);Detail("Phone",p.maskedPhone)
      Detail("Amount","KSh ${money(p.amountMinor)}");Detail("Date and time",dateTime(p.transactionDateTimeMillis))
     }
     is SmsParseResult.Failure -> Text("Could not parse: ${result.reason}",color=MaterialTheme.colorScheme.error)
     null -> Unit
    }
   }
  },
  confirmButton={TextButton(onClick=onDismiss){Text("Done")}}
 )
}

private fun money(minor:Long)=NumberFormat.getNumberInstance(Locale("en","KE")).apply{minimumFractionDigits=2;maximumFractionDigits=2}.format(minor/100.0)
private fun dateTime(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a",Locale.ENGLISH))
