package com.alaseel.communications

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class SupportUiSettings(val enabled:Boolean=true,val autoOpen:Boolean=true,val position:String="أسفل اليمين",val sizeDp:Float=62f,val widthDp:Float=330f,val heightDp:Float=430f,val iconUrl:String="")
internal data class SupportMessage(val id:Long,val sender:String,val body:String)
internal data class SupportConversation(val id:String,val status:String,val deviceId:String,val customerNumber:Long,val customerName:String,val blocked:Boolean,val lastMessage:String)

internal object SupportChatApi {
    private const val ENDPOINT="https://dthlgsygegtuisnnfhpa.supabase.co/functions/v1/support-chat"
    private const val KEY="sb_publishable_MJfXGdXyx4cM_qOUX2sCcA__mR8VFiZ"
    fun deviceId(context:Context):String {
        val p=context.getSharedPreferences("alaseel_support",Context.MODE_PRIVATE)
        p.getString("device_id",null)?.let{return it}
        return UUID.randomUUID().toString().also{p.edit().putString("device_id",it).apply()}
    }
    fun call(action:String,data:JSONObject=JSONObject(),token:String?=null):JSONObject {
        val payload=JSONObject(data.toString()).put("action",action)
        val c=(URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod="POST";connectTimeout=12000;readTimeout=12000;doOutput=true
            setRequestProperty("apikey",KEY);setRequestProperty("Authorization","Bearer ${token ?: KEY}")
            setRequestProperty("Content-Type","application/json");setRequestProperty("Accept","application/json")
        }
        try {
            c.outputStream.use{it.write(payload.toString().toByteArray(Charsets.UTF_8))}
            val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
            val result=JSONObject(stream?.bufferedReader(Charsets.UTF_8)?.use{it.readText()} ?: "{}")
            if(c.responseCode !in 200..299) throw IllegalStateException(result.optString("error").ifBlank{"HTTP ${c.responseCode}"})
            return result
        } finally {c.disconnect()}
    }
    fun messages(j:JSONObject):List<SupportMessage>{
        val a=j.optJSONArray("messages")?:JSONArray()
        return (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{SupportMessage(it.optLong("id"),it.optString("sender"),it.optString("body"))}}
    }
}

@Composable
internal fun CustomerSupportOverlay(context:Context,settings:SupportUiSettings,bottomBarHeight:Float=78f) {
    if(!settings.enabled)return
    val scope= rememberCoroutineScope()
    val device= remember{SupportChatApi.deviceId(context)}
    val prefs= remember{context.getSharedPreferences("alaseel_support",Context.MODE_PRIVATE)}
    var opened by remember(settings.autoOpen){mutableStateOf(settings.autoOpen)}
    var name by remember{mutableStateOf(prefs.getString("customer_name","")?: "")}
    var customerNo by remember{mutableLongStateOf(0L)}
    var blocked by remember{mutableStateOf(false)}
    var hasUnread by remember{mutableStateOf(false)}
    var messages by remember{mutableStateOf(listOf<SupportMessage>())}
    var draft by remember{mutableStateOf("")}
    var error by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var buttonOffsetX by remember { mutableFloatStateOf(prefs.getFloat("support_button_offset_x", 0f)) }
    var buttonOffsetY by remember { mutableFloatStateOf(prefs.getFloat("support_button_offset_y", 0f)) }
    fun refresh(){scope.launch{try{
        val j=withContext(Dispatchers.IO){SupportChatApi.call("customer_state",JSONObject().put("device_id",device))}
        j.optJSONObject("customer")?.let{customerNo=it.optLong("customer_number");name=it.optString("customer_name");blocked=it.optBoolean("is_blocked")}
        messages=SupportChatApi.messages(j).also{if(!opened && it.lastOrNull()?.sender=="admin")hasUnread=true}
    }catch(e:Exception){error=e.message?: "تعذر الاتصال"}}}
    LaunchedEffect(Unit){if(name.isNotBlank())refresh();while(true){delay(5000);if(name.isNotBlank())refresh()}}
    val left=settings.position.contains("اليسار");val top=settings.position.contains("أعلى")
    Box(Modifier.fillMaxSize().padding(top=if(top) 12.dp else 0.dp,bottom=if(top) 0.dp else (bottomBarHeight.dp + 12.dp)),contentAlignment=when{top&&left->Alignment.TopStart;top->Alignment.TopEnd;left->Alignment.BottomStart;else->Alignment.BottomEnd}){
        if(opened){
            // Tap on the dimmed area outside the chat panel dismisses it.
            Box(Modifier.fillMaxSize().clickable { opened = false })
            Card(Modifier.padding(12.dp).width(settings.widthDp.dp.coerceIn(260.dp,380.dp)).height(settings.heightDp.dp.coerceIn(300.dp,600.dp)),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=Color.White),elevation=CardDefaults.cardElevation(12.dp)){
                Column(Modifier.fillMaxSize()){
                    Row(Modifier.fillMaxWidth().background(Color(0xFF0B3B36)).padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){Text("الدعم الفني",color=Color.White,fontWeight=FontWeight.Bold);Text(if(customerNo>0)"رقم الزبون #$customerNo" else "نحن هنا لمساعدتك",color=Color(0xFFD8BD7A),fontSize=11.sp)}
                        Text("×",Modifier.clickable{opened=false}.padding(horizontal=8.dp),color=Color.White,fontSize=25.sp)
                    }
                    if(customerNo==0L){
                        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Text("أهلاً بك، أدخل اسمك لبدء المحادثة",color=Color(0xFF0B3B36))
                            OutlinedTextField(name,{name=it.take(80)},label={Text("اسمك")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            Button(enabled=!busy,onClick={if(name.isNotBlank()){busy=true;scope.launch{try{
                                val j=withContext(Dispatchers.IO){SupportChatApi.call("register",JSONObject().put("device_id",device).put("name",name.trim()))}
                                customerNo=j.optJSONObject("customer")?.optLong("customer_number")?:0L
                                blocked=j.optJSONObject("customer")?.optBoolean("is_blocked")?:false
                                prefs.edit().putString("customer_name",name.trim()).apply();refresh()
                            }catch(e:Exception){error=e.message?: "تعذر التسجيل"};busy=false}}},modifier=Modifier.fillMaxWidth()){Text("بدء المحادثة")}
                        }
                    }else{
                        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            if(messages.isEmpty())item{Text("اكتب رسالتك وسيقوم فريقنا بالرد عليك.",color=Color.Gray)}
                            items(messages){m->Row(Modifier.fillMaxWidth(),horizontalArrangement=if(m.sender=="customer")Arrangement.Start else Arrangement.End){
                                Surface(color=if(m.sender=="customer")Color(0xFFF0F1ED) else Color(0xFFD8BD7A),shape=RoundedCornerShape(13.dp)){Text(m.body,Modifier.padding(10.dp),color=Color(0xFF0B3B36),fontSize=13.sp)}
                            }}
                        }
                        if(blocked)Text("تم إيقاف مراسلة الدعم الفني لهذا الجهاز",Modifier.padding(12.dp),color=Color.Red)
                        else Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                            OutlinedTextField(draft,{draft=it.take(2000)},modifier=Modifier.weight(1f),placeholder={Text("اكتب رسالتك...")},maxLines=3)
                            Button(enabled=!busy,onClick={val msg=draft.trim();if(msg.isNotEmpty()){busy=true;scope.launch{try{
                                withContext(Dispatchers.IO){SupportChatApi.call("send",JSONObject().put("device_id",device).put("message",msg))}
                                draft="";refresh()
                            }catch(e:Exception){error=e.message?: "تعذر الإرسال"};busy=false}}}){Text("إرسال")}
                        }
                    }
                    if(error.isNotBlank())Text(error,Modifier.padding(8.dp),color=Color.Red,fontSize=11.sp)
                }
            }
        }else{
            Surface(Modifier.padding(14.dp).graphicsLayer { translationX = buttonOffsetX; translationY = buttonOffsetY }.size(settings.sizeDp.dp.coerceIn(40.dp,100.dp)).pointerInput(Unit) { detectDragGesturesAfterLongPress(onDragEnd = { prefs.edit().putFloat("support_button_offset_x", buttonOffsetX).putFloat("support_button_offset_y", buttonOffsetY).apply() }) { change, dragAmount -> change.consume(); buttonOffsetX += dragAmount.x; buttonOffsetY += dragAmount.y } }.clickable{opened=true},shape=RoundedCornerShape(50),color=Color(0xFF0B3B36),shadowElevation=8.dp){
                Box(contentAlignment=Alignment.Center){if(settings.iconUrl.startsWith("https://")) AsyncImage(model=settings.iconUrl,contentDescription="الدعم الفني",modifier=Modifier.fillMaxSize().padding(4.dp)) else Text("؟",color=Color(0xFFD8BD7A),fontSize=28.sp,fontWeight=FontWeight.Bold); if(hasUnread) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(11.dp).background(Color.Red,RoundedCornerShape(50)))}
            }
        }
    }
}

@Composable
internal fun SupportAdminPage(token:String?) {
    val scope= rememberCoroutineScope()
    var rows by remember{mutableStateOf(listOf<SupportConversation>())}
    var selected by remember{mutableStateOf<SupportConversation?>(null)}
    var messages by remember{mutableStateOf(listOf<SupportMessage>())}
    var draft by remember{mutableStateOf("")};var search by remember{mutableStateOf("")};var error by remember{mutableStateOf("")};var confirmClose by remember{mutableStateOf(false)}
    fun loadList(){scope.launch{try{
        val j=withContext(Dispatchers.IO){SupportChatApi.call("admin_list",token=token)}
        val a=j.optJSONArray("conversations")?:JSONArray()
        rows=(0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{v->
            val c=v.optJSONObject("support_customers")?:JSONObject();val ma=v.optJSONArray("support_messages")?:JSONArray()
            val last=if(ma.length()>0)ma.optJSONObject(ma.length()-1)?.optString("body").orEmpty() else ""
            SupportConversation(v.optString("id"),v.optString("status"),v.optString("device_id"),c.optLong("customer_number"),c.optString("customer_name"),c.optBoolean("is_blocked"),last)
        }}
    }catch(e:Exception){error=e.message?: "تعذر تحميل المحادثات"}}}
    fun loadMessages(item:SupportConversation){scope.launch{try{
        val j=withContext(Dispatchers.IO){SupportChatApi.call("admin_messages",JSONObject().put("conversation_id",item.id),token)}
        messages=SupportChatApi.messages(j);selected=item
    }catch(e:Exception){error=e.message?: "تعذر تحميل الرسائل"}}}
    LaunchedEffect(token){loadList();while(true){delay(6000);loadList();selected?.let{loadMessages(it)}}}
    Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){Text("محادثات الدعم الفني",fontSize=20.sp,fontWeight=FontWeight.Bold,color=Color(0xFF0B3B36));Spacer(Modifier.weight(1f));TextButton(onClick={loadList()}){Text("تحديث")}}
        OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),label={Text("بحث برقم الزبون أو الاسم")},singleLine=true)
        if(selected==null){
            LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)){items(rows.filter{it.customerName.contains(search,true)||it.customerNumber.toString().contains(search)}){
                Card(Modifier.fillMaxWidth().clickable{loadMessages(it)},colors=CardDefaults.cardColors(containerColor=Color.White)){
                    Column(Modifier.padding(12.dp)){Text("#${it.customerNumber} — ${it.customerName}",fontWeight=FontWeight.Bold,color=Color(0xFF0B3B36));Text(if(it.status=="open")"مفتوحة" else "منتهية",color=Color.Gray,fontSize=11.sp);Text(it.lastMessage,color=Color.DarkGray,maxLines=1)}
                }
            }}
        }else{
            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={selected=null}){Text("رجوع")};Text("#${selected!!.customerNumber} — ${selected!!.customerName}",fontWeight=FontWeight.Bold,color=Color(0xFF0B3B36))}
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){items(messages){Text((if(it.sender=="admin")"الإدارة: " else "الزبون: ")+it.body,Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(10.dp)).padding(10.dp),color=Color(0xFF0B3B36))}}
            if(selected!!.status=="open"){
                OutlinedTextField(draft,{draft=it},modifier=Modifier.fillMaxWidth(),label={Text("اكتب الرد")})
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Button(onClick={val msg=draft.trim();if(msg.isNotEmpty())scope.launch{try{withContext(Dispatchers.IO){SupportChatApi.call("admin_reply",JSONObject().put("conversation_id",selected!!.id).put("message",msg),token)};draft="";loadMessages(selected!!)}catch(e:Exception){error=e.message?: "تعذر الرد"}}}){Text("إرسال الرد")}
                    OutlinedButton(onClick={confirmClose=true}){Text("إنهاء المحادثة")}
                }
            }
            OutlinedButton(onClick={scope.launch{try{withContext(Dispatchers.IO){SupportChatApi.call("admin_block",JSONObject().put("target_device_id",selected!!.deviceId).put("blocked",!selected!!.blocked),token)};loadList();selected=selected!!.copy(blocked=!selected!!.blocked)}catch(e:Exception){error=e.message?: "تعذر الحظر"}}}){Text(if(selected!!.blocked)"إلغاء الحظر" else "حظر الزبون")}
        }
        if(error.isNotBlank())Text(error,color=Color.Red,fontSize=12.sp)
    }
    if(confirmClose){
        AlertDialog(
            onDismissRequest={confirmClose=false},
            title={Text("إنهاء المحادثة؟")},
            text={Text("هل أنت متأكد من إنهاء المحادثة مع هذا الزبون؟ لن يتمكن من متابعة المحادثة الحالية، وستبقى الرسائل محفوظة.")},
            confirmButton={
                TextButton(onClick={
                    val conversationId=selected?.id
                    confirmClose=false
                    if(conversationId!=null)scope.launch{try{
                        withContext(Dispatchers.IO){SupportChatApi.call("admin_close",JSONObject().put("conversation_id",conversationId),token)}
                        selected=null
                        loadList()
                    }catch(e:Exception){error=e.message?: "تعذر الإنهاء"}}
                }){Text("نعم، إنهاء المحادثة",color=Color(0xFFB3261E))}
            },
            dismissButton={TextButton(onClick={confirmClose=false}){Text("إلغاء")}}
        )
    }
}