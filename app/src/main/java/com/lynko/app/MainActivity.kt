package com.lynko.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Locale

private const val OWNER_UID = "GI84VVZ4KrUQwrZadp1puLJedsG3"

private val Ink = Color(0xFF101010)
private val Paper = Color(0xFFF7F7F7)
private val Muted = Color(0xFF777777)
private val RoyalGold = Color(0xFFD4AF37)
private val RoyalBlack = Color(0xFF090909)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LynkoApp() }
    }
}

private enum class Screen { Splash, Welcome, Auth, Home }

private enum class Tab(val title: String) {
    Chats("المحادثات"),
    Friends("الأصدقاء"),
    Groups("المجموعات"),
    Profile("حسابي")
}

private data class UserProfile(val uid: String, val username: String)
private data class FriendRequest(
    val id: String,
    val senderId: String,
    val recipientId: String,
    val status: String
)
private data class ChatTarget(val friend: UserProfile, val conversationId: String)
private data class ConversationPreview(
    val id: String,
    val friend: UserProfile,
    val lastMessage: String,
    val lastMessageAt: Timestamp?
)
private data class ChatMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val createdAt: Timestamp?
)
private data class AdminUser(val uid: String, val username: String, val email: String)
private data class AdminLog(
    val id: String,
    val action: String,
    val targetUid: String,
    val details: String
)

@Composable
private fun LynkoApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    var screen by remember { mutableStateOf(Screen.Splash) }
    var selectedTab by remember { mutableStateOf(Tab.Chats) }
    var createAccount by remember { mutableStateOf(true) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink,
            onPrimary = Color.White,
            background = Paper,
            surface = Color.White
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Paper) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "lynko-screen"
            ) { target ->
                when (target) {
                    Screen.Splash -> {
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(1000)
                            screen = if (auth.currentUser != null) Screen.Home else Screen.Welcome
                        }
                        SplashScreen()
                    }
                    Screen.Welcome -> WelcomeScreen(
                        onContinue = {
                            createAccount = true
                            screen = Screen.Auth
                        },
                        onExisting = {
                            createAccount = false
                            screen = Screen.Auth
                        }
                    )
                    Screen.Auth -> AuthScreen(
                        initialCreate = createAccount,
                        onBack = { screen = Screen.Welcome },
                        onSuccess = { selectedTab = Tab.Chats; screen = Screen.Home }
                    )
                    Screen.Home -> HomeScreen(
                        selected = selectedTab,
                        onSelect = { selectedTab = it },
                        onLogout = {
                            auth.signOut()
                            selectedTab = Tab.Chats
                            screen = Screen.Welcome
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    Box(
        modifier.size(112.dp).background(Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.AllInclusive,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.fillMaxSize(0.6f)
        )
    }
}

@Composable
private fun SplashScreen() {
    Column(
        Modifier.fillMaxSize().background(Ink),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark()
        Spacer(Modifier.height(22.dp))
        Text("LYNKO", color = Color.White, fontSize = 30.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
        Spacer(Modifier.height(8.dp))
        Text("Connect Without Limits", color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun WelcomeScreen(onContinue: () -> Unit, onExisting: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Ink).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        Text("مرحباً بك في", color = Color.LightGray)
        Text("LYNKO", color = Color.White, fontSize = 36.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        Spacer(Modifier.height(40.dp))
        Text("اختر رحلتك", color = Color.White, fontSize = 23.sp)
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink),
            shape = RoundedCornerShape(16.dp)
        ) { Text("إنشاء حساب جديد") }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onExisting,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) { Text("لدي حساب بالفعل") }
    }
}

private fun ensurePublicProfile(db: FirebaseFirestore, uid: String, callback: (String?) -> Unit) {
    val publicRef = db.collection("publicProfiles").document(uid)
    publicRef.get().addOnSuccessListener { existing ->
        if (existing.exists()) {
            callback(null)
            return@addOnSuccessListener
        }
        db.collection("users").document(uid).get()
            .addOnSuccessListener { user ->
                val username = user.getString("username")
                if (username.isNullOrBlank()) {
                    callback("لم يتم العثور على اسم المستخدم.")
                    return@addOnSuccessListener
                }
                val profile = hashMapOf<String, Any>(
                    "uid" to uid,
                    "username" to username,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                publicRef.set(profile)
                    .addOnSuccessListener { callback(null) }
                    .addOnFailureListener { callback("تعذر إنشاء الملف العام: ${it.localizedMessage}") }
            }
            .addOnFailureListener { callback("تعذر قراءة ملف الحساب: ${it.localizedMessage}") }
    }.addOnFailureListener {
        callback("تعذر التحقق من الملف العام: ${it.localizedMessage}")
    }
}

@Composable
private fun AuthScreen(
    initialCreate: Boolean,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(initialCreate) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        TextButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, null)
            Spacer(Modifier.width(6.dp))
            Text("رجوع")
        }
        Text(if (create) "إنشاء حسابك" else "تسجيل الدخول",
            fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))

        if (create) {
            OutlinedTextField(
                value = username, onValueChange = { username = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("اسم المستخدم") },
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
        }
        OutlinedTextField(
            value = email, onValueChange = { email = it.trim() },
            modifier = Modifier.fillMaxWidth(), label = { Text("البريد الإلكتروني") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("كلمة المرور") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Spacer(Modifier.height(16.dp))
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {
                error = null
                if (email.isBlank() || password.isBlank()) {
                    error = "أدخل البريد الإلكتروني وكلمة المرور"
                    return@Button
                }
                if (create && username.trim().length !in 3..24) {
                    error = "اسم المستخدم يجب أن يكون بين 3 و24 حرفاً"
                    return@Button
                }
                if (create && password.length < 6) {
                    error = "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                    return@Button
                }
                loading = true
                if (create) {
                    auth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                loading = false
                                error = task.exception?.localizedMessage ?: "تعذر إنشاء الحساب"
                                return@addOnCompleteListener
                            }
                            val user = auth.currentUser
                            if (user == null) {
                                loading = false
                                error = "تعذر الحصول على بيانات الحساب"
                                return@addOnCompleteListener
                            }
                            val profile = hashMapOf<String, Any>(
                                "uid" to user.uid,
                                "email" to email.trim(),
                                "username" to username.trim(),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            db.collection("users").document(user.uid).set(profile)
                                .addOnSuccessListener {
                                    ensurePublicProfile(db, user.uid) { problem ->
                                        loading = false
                                        if (problem == null) onSuccess() else error = problem
                                    }
                                }
                                .addOnFailureListener {
                                    loading = false
                                    error = "تعذر حفظ الحساب: ${it.localizedMessage}"
                                }
                        }
                } else {
                    auth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                loading = false
                                error = task.exception?.localizedMessage ?: "بيانات الدخول غير صحيحة"
                                return@addOnCompleteListener
                            }
                            val userId = auth.currentUser?.uid
                            if (userId == null) {
                                loading = false
                                error = "تعذر تحديد الحساب"
                                return@addOnCompleteListener
                            }
                            ensurePublicProfile(db, userId) { problem ->
                                loading = false
                                if (problem == null) onSuccess() else error = problem
                            }
                        }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White)
            else Text(if (create) "إنشاء الحساب" else "دخول")
        }
        TextButton(
            onClick = { create = !create; error = null },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(if (create) "لديك حساب؟ سجل الدخول" else "مستخدم جديد؟ أنشئ حساباً")
        }
    }
}@Composable
private fun HomeScreen(selected: Tab, onSelect: (Tab) -> Unit, onLogout: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val isOwner = uid == OWNER_UID
    var activeChat by remember { mutableStateOf<ChatTarget?>(null) }
    var ownerPanel by remember { mutableStateOf(false) }
    var openingChat by remember { mutableStateOf(false) }
    var openError by remember { mutableStateOf<String?>(null) }

    fun openConversation(friend: UserProfile) {
        if (uid == null || uid == friend.uid || openingChat) return
        openingChat = true
        openError = null
        val participants = listOf(uid, friend.uid).sorted()
        val conversationId = participants.joinToString("_")
        val ref = db.collection("conversations").document(conversationId)
        ref.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                activeChat = ChatTarget(friend, conversationId)
                openingChat = false
            } else {
                val data = hashMapOf<String, Any>(
                    "participants" to participants,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastMessage" to "",
                    "lastMessageAt" to FieldValue.serverTimestamp()
                )
                ref.set(data).addOnSuccessListener {
                    activeChat = ChatTarget(friend, conversationId)
                    openingChat = false
                }.addOnFailureListener {
                    openingChat = false
                    openError = "تعذر إنشاء المحادثة: ${it.localizedMessage}"
                }
            }
        }.addOnFailureListener {
            openingChat = false
            openError = "تعذر فتح المحادثة: ${it.localizedMessage}"
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when {
                            ownerPanel -> "OWNER ELITE"
                            activeChat != null -> activeChat!!.friend.username
                            else -> "LYNKO"
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (activeChat == null && !ownerPanel) 3.sp else 0.sp,
                        color = if (ownerPanel) RoyalGold else Ink
                    )
                },
                navigationIcon = {
                    if (activeChat != null || ownerPanel) {
                        IconButton(onClick = { activeChat = null; ownerPanel = false }) {
                            Icon(Icons.Default.ArrowBack, "رجوع")
                        }
                    } else {
                        BrandMark(Modifier.padding(start = 12.dp).size(34.dp))
                    }
                },
                actions = {
                    if (isOwner && activeChat == null && !ownerPanel) {
                        IconButton(onClick = { ownerPanel = true }) {
                            Icon(Icons.Default.Star, "OWNER ELITE", tint = RoyalGold)
                        }
                    }
                    IconButton(onClick = {
                        activeChat = null
                        ownerPanel = false
                        onLogout()
                    }) { Icon(Icons.Default.Logout, "تسجيل الخروج") }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = if (ownerPanel) RoyalBlack else Paper,
                    titleContentColor = if (ownerPanel) RoyalGold else Ink,
                    navigationIconContentColor = if (ownerPanel) RoyalGold else Ink,
                    actionIconContentColor = if (ownerPanel) RoyalGold else Ink
                )
            )
        },
        bottomBar = {
            if (activeChat == null && !ownerPanel) {
                NavigationBar(containerColor = Color.White) {
                    Tab.values().forEach { tab ->
                        val icon = when (tab) {
                            Tab.Chats -> Icons.Default.Chat
                            Tab.Friends -> Icons.Default.People
                            Tab.Groups -> Icons.Default.Groups
                            Tab.Profile -> Icons.Default.Person
                        }
                        NavigationBarItem(
                            selected = selected == tab,
                            onClick = { onSelect(tab) },
                            icon = { Icon(icon, tab.title) },
                            label = { Text(tab.title) }
                        )
                    }
                }
            }
        },
        containerColor = if (ownerPanel) RoyalBlack else Paper
    ) { padding ->
        when {
            ownerPanel && isOwner -> OwnerPanel(Modifier.padding(padding))
            activeChat != null -> ChatScreen(activeChat!!, Modifier.padding(padding))
            else -> Column(Modifier.fillMaxSize()) {
                openError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp))
                }
                if (openingChat) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (selected) {
                    Tab.Friends -> FriendsScreen(Modifier.padding(padding), ::openConversation)
                    Tab.Chats -> ChatsScreen(Modifier.padding(padding), ::openConversation)
                    Tab.Groups -> EmptyState(
                        Modifier.padding(padding), Icons.Default.Groups,
                        "مجموعاتك", "تواصل مع أصدقائك في المجموعات."
                    )
                    Tab.Profile -> EmptyState(
                        Modifier.padding(padding), Icons.Default.AccountCircle,
                        "ملفك الشخصي", "إعدادات الحساب والصورة والحالة."
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsScreen(modifier: Modifier = Modifier, onOpenChat: (UserProfile) -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    var conversations by remember { mutableStateOf<List<ConversationPreview>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uid) {
        if (uid == null) {
            loading = false
            onDispose { }
        } else {
            val registration = db.collection("conversations")
                .whereArrayContains("participants", uid)
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = "تعذر تحميل المحادثات: ${exception.localizedMessage}"
                        loading = false
                    } else if (snapshot != null) {
                        val docs = snapshot.documents
                        if (docs.isEmpty()) {
                            conversations = emptyList()
                            loading = false
                        } else {
                            val loaded = mutableListOf<ConversationPreview>()
                            var remaining = docs.size
                            docs.forEach { doc ->
                                val participants = doc.get("participants") as? List<*>
                                val friendId = participants?.filterIsInstance<String>()
                                    ?.firstOrNull { it != uid }
                                if (friendId == null) {
                                    remaining--
                                    if (remaining == 0) {
                                        conversations = loaded.sortedByDescending {
                                            it.lastMessageAt?.toDate()?.time ?: 0L
                                        }
                                        loading = false
                                    }
                                } else {
                                    db.collection("publicProfiles").document(friendId).get()
                                        .addOnSuccessListener { profile ->
                                            loaded.add(
                                                ConversationPreview(
                                                    doc.id,
                                                    UserProfile(friendId,
                                                        profile.getString("username") ?: "مستخدم LYNKO"),
                                                    doc.getString("lastMessage") ?: "",
                                                    doc.getTimestamp("lastMessageAt")
                                                )
                                            )
                                            remaining--
                                            if (remaining == 0) {
                                                conversations = loaded.sortedByDescending {
                                                    it.lastMessageAt?.toDate()?.time ?: 0L
                                                }
                                                loading = false
                                                error = null
                                            }
                                        }.addOnFailureListener {
                                            remaining--
                                            if (remaining == 0) {
                                                conversations = loaded
                                                loading = false
                                            }
                                        }
                                }
                            }
                        }
                    }
                }
            onDispose { registration.remove() }
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("المحادثات", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(14.dp))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!loading && conversations.isEmpty()) {
            EmptyState(Modifier.fillMaxWidth(), Icons.Default.ChatBubbleOutline,
                "لا توجد محادثات بعد", "اذهب إلى الأصدقاء واضغط مراسلة لبدء محادثتك الأولى.")
        } else {
            LazyColumn {
                items(conversations, key = { it.id }) { conversation ->
                    Card(
                        onClick = { onOpenChat(conversation.friend) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Avatar()
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(conversation.friend.username, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(conversation.lastMessage.ifBlank { "ابدأ المحادثة الآن" },
                                    color = Muted, fontSize = 13.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatScreen(target: ChatTarget, modifier: Modifier = Modifier) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    DisposableEffect(target.conversationId) {
        val registration = db.collection("conversations").document(target.conversationId)
            .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = "تعذر تحميل الرسائل: ${exception.localizedMessage}"
                } else if (snapshot != null) {
                    messages = snapshot.documents.mapNotNull { doc ->
                        val sender = doc.getString("senderId") ?: return@mapNotNull null
                        val body = doc.getString("text") ?: return@mapNotNull null
                        ChatMessage(doc.id, sender, body, doc.getTimestamp("createdAt"))
                    }
                }
            }
        onDispose { registration.remove() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val body = text.trim()
        if (body.isEmpty() || sending || uid.isEmpty()) return
        sending = true
        error = null
        val conversation = db.collection("conversations").document(target.conversationId)
        val data = hashMapOf<String, Any>(
            "senderId" to uid,
            "text" to body,
            "createdAt" to FieldValue.serverTimestamp()
        )
        conversation.collection("messages").add(data)
            .addOnSuccessListener {
                text = ""
                conversation.update(
                    mapOf(
                        "lastMessage" to body,
                        "lastMessageAt" to FieldValue.serverTimestamp()
                    )
                ).addOnCompleteListener { task ->
                    sending = false
                    if (!task.isSuccessful) {
                        error = "أُرسلت الرسالة، لكن تعذر تحديث آخر رسالة."
                    }
                }
            }
            .addOnFailureListener {
                sending = false
                error = "تعذر إرسال الرسالة: ${it.localizedMessage}"
            }
    }

    Column(modifier.fillMaxSize().background(Paper)) {
        Row(Modifier.fillMaxWidth().background(Color.White).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Avatar(38.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(target.friend.username, fontWeight = FontWeight.Bold)
                Text("محادثة خاصة", color = Muted, fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = Color(0xFFEAEAEA))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(10.dp), fontSize = 12.sp) }
        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ChatBubbleOutline, null, tint = Muted,
                        modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("ابدأ المحادثة", fontWeight = FontWeight.SemiBold)
                    Text("أرسل أول رسالة إلى ${target.friend.username}",
                        color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val mine = message.senderId == uid
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                            Surface(
                                color = if (mine) Ink else Color.White,
                                shape = RoundedCornerShape(
                                    topStart = 16.dp, topEnd = 16.dp,
                                    bottomStart = if (mine) 16.dp else 4.dp,
                                    bottomEnd = if (mine) 4.dp else 16.dp
                                ),
                                shadowElevation = 1.dp
                            ) {
                                Text(message.text,
                                    color = if (mine) Color.White else Ink,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    fontSize = 15.sp)
                            }
                            message.createdAt?.let { timestamp ->
                                Text(SimpleDateFormat("hh:mm a", Locale.getDefault())
                                    .format(timestamp.toDate()),
                                    color = Muted, fontSize = 10.sp,
                                    modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp))
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Color(0xFFEAEAEA))
        Row(
            Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()
                .imePadding().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب رسالة...") },
                shape = RoundedCornerShape(24.dp), maxLines = 4, enabled = !sending
            )
            Spacer(Modifier.width(8.dp))            IconButton(
                onClick = { sendMessage() },
                enabled = text.isNotBlank() && !sending,
                modifier = Modifier.size(48.dp).background(
                    if (text.isNotBlank() && !sending) Ink else Muted, CircleShape
                )
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(21.dp),
                    color = Color.White, strokeWidth = 2.dp)
                else Icon(Icons.Default.Send, "إرسال", tint = Color.White)
            }
        }
    }
}

@Composable
private fun FriendsScreen(modifier: Modifier = Modifier, onOpenChat: (UserProfile) -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    var searchText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var incoming by remember { mutableStateOf<List<FriendRequest>>(emptyList()) }
    var outgoing by remember { mutableStateOf<List<FriendRequest>>(emptyList()) }
    var friends by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var section by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        if (uid == null) return
        loading = true
        db.collection("friendRequests").whereEqualTo("recipientId", uid).get()
            .addOnSuccessListener { received ->
                incoming = received.documents.mapNotNull { doc ->
                    val sender = doc.getString("senderId") ?: return@mapNotNull null
                    val recipient = doc.getString("recipientId") ?: return@mapNotNull null
                    FriendRequest(doc.id, sender, recipient, doc.getString("status") ?: "")
                }.filter { it.status == "pending" }
                db.collection("friendRequests").whereEqualTo("senderId", uid).get()
                    .addOnSuccessListener { sent ->
                        outgoing = sent.documents.mapNotNull { doc ->
                            val sender = doc.getString("senderId") ?: return@mapNotNull null
                            val recipient = doc.getString("recipientId") ?: return@mapNotNull null
                            FriendRequest(doc.id, sender, recipient, doc.getString("status") ?: "")
                        }.filter { it.status == "pending" }
                        val sentFriends = sent.documents.mapNotNull {
                            if (it.getString("status") == "accepted") it.getString("recipientId") else null
                        }
                        val receivedFriends = received.documents.mapNotNull {
                            if (it.getString("status") == "accepted") it.getString("senderId") else null
                        }
                        val ids = (sentFriends + receivedFriends).distinct()
                        if (ids.isEmpty()) {
                            friends = emptyList()
                            loading = false
                        } else {
                            val loaded = mutableListOf<UserProfile>()
                            var remaining = ids.size
                            ids.forEach { friendId ->
                                db.collection("publicProfiles").document(friendId).get()
                                    .addOnSuccessListener { profile ->
                                        loaded.add(UserProfile(friendId,
                                            profile.getString("username") ?: "مستخدم LYNKO"))
                                        remaining--
                                        if (remaining == 0) {
                                            friends = loaded.sortedBy { it.username.lowercase() }
                                            loading = false
                                        }
                                    }.addOnFailureListener {
                                        remaining--
                                        if (remaining == 0) {
                                            friends = loaded
                                            loading = false
                                        }
                                    }
                            }
                        }
                    }.addOnFailureListener {
                        loading = false
                        message = "تعذر تحميل الطلبات المرسلة: ${it.localizedMessage}"
                    }
            }.addOnFailureListener {
                loading = false
                message = "تعذر تحميل الطلبات: ${it.localizedMessage}"
            }
    }

    LaunchedEffect(uid) { refresh() }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("الأصدقاء", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("بحث", "الواردة", "المرسلة", "أصدقائي").forEachIndexed { index, label ->
                FilterChip(selected = section == index, onClick = { section = index },
                    label = { Text(label) })
            }
        }
        Spacer(Modifier.height(12.dp))
        message?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { message = null }) { Text("إغلاق") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        when (section) {
            0 -> {
                OutlinedTextField(
                    value = searchText, onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اسم المستخدم الكامل") }, singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            val term = searchText.trim()
                            if (term.length < 3) {
                                message = "أدخل 3 أحرف على الأقل."
                            } else {
                                loading = true
                                db.collection("publicProfiles").whereEqualTo("username", term)
                                    .limit(20).get()
                                    .addOnSuccessListener { snapshot ->
                                        results = snapshot.documents.mapNotNull { doc ->
                                            val name = doc.getString("username") ?: return@mapNotNull null
                                            if (doc.id == uid) null else UserProfile(doc.id, name)
                                        }
                                        loading = false
                                    }.addOnFailureListener {
                                        loading = false
                                        message = "فشل البحث: ${it.localizedMessage}"
                                    }
                            }
                        }) { Icon(Icons.Default.Search, "بحث") }
                    }
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn {
                    items(results, key = { it.uid }) { user ->
                        UserRow(user, "إضافة", Icons.Default.PersonAdd) {
                            if (uid != null) {
                                loading = true
                                db.collection("friendRequests").whereEqualTo("senderId", uid).get()
                                    .addOnSuccessListener { sent ->
                                        val exists = sent.documents.any {
                                            it.getString("recipientId") == user.uid &&
                                                it.getString("status") in listOf("pending", "accepted")
                                        }
                                        if (exists) {
                                            loading = false
                                            message = "سبق إرسال طلب لهذا المستخدم أو أنكما صديقان."
                                        } else {
                                            val request = hashMapOf<String, Any>(
                                                "senderId" to uid, "recipientId" to user.uid,
                                                "status" to "pending",
                                                "createdAt" to FieldValue.serverTimestamp()
                                            )
                                            db.collection("friendRequests").add(request)
                                                .addOnSuccessListener {
                                                    loading = false
                                                    message = "تم إرسال طلب الصداقة."
                                                    refresh()
                                                }.addOnFailureListener {
                                                    loading = false
                                                    message = "تعذر إرسال الطلب: ${it.localizedMessage}"
                                                }
                                        }
                                    }.addOnFailureListener {
                                        loading = false
                                        message = "تعذر التحقق من الطلبات السابقة."
                                    }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn {
                    items(incoming, key = { it.id }) { request ->
                        RequestRow(
                            userId = request.senderId,
                            positiveAction = "قبول",
                            negativeAction = "رفض",
                            onPositive = {
                                db.collection("friendRequests").document(request.id)
                                    .update("status", "accepted")
                                    .addOnSuccessListener { message = "تم قبول طلب الصداقة."; refresh() }
                                    .addOnFailureListener { message = "تعذر قبول الطلب: ${it.localizedMessage}" }
                            },
                            onNegative = {
                                db.collection("friendRequests").document(request.id)
                                    .update("status", "rejected")
                                    .addOnSuccessListener { message = "تم رفض الطلب."; refresh() }
                                    .addOnFailureListener { message = "تعذر رفض الطلب: ${it.localizedMessage}" }
                            }
                        )
                    }
                }
                if (incoming.isEmpty()) EmptyMessage("لا توجد طلبات واردة حالياً.")
            }
            2 -> {
                LazyColumn {
                    items(outgoing, key = { it.id }) { request ->
                        UserRow(
                            UserProfile(request.recipientId, "مستخدم ${request.recipientId.take(6)}"),
                            "قيد الانتظار", Icons.Default.Schedule, {}
                        )
                    }
                }
                if (outgoing.isEmpty()) EmptyMessage("لا توجد طلبات مرسلة.")
            }
            3 -> {
                LazyColumn {
                    items(friends, key = { it.uid }) { friend ->
                        UserRow(friend, "مراسلة", Icons.Default.Chat) { onOpenChat(friend) }
                    }
                }
                if (friends.isEmpty()) EmptyMessage("لم تضف أي أصدقاء بعد.")
            }
        }
        TextButton(onClick = { refresh() },
            modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Default.Refresh, null)
            Spacer(Modifier.width(6.dp))
            Text("تحديث البيانات")
        }
    }
}

@Composable
private fun UserRow(user: UserProfile, actionText: String, icon: ImageVector, onAction: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(user.username, fontWeight = FontWeight.SemiBold)
                Text(user.uid.take(8), fontSize = 11.sp, color = Muted)
            }
            TextButton(onClick = onAction) {
                Icon(icon, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(actionText)
            }
        }
    }
}

@Composable
private fun RequestRow(
    userId: String,
    positiveAction: String,
    negativeAction: String,
    onPositive: () -> Unit,
    onNegative: () -> Unit
) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null)
                Spacer(Modifier.width(8.dp))
                Text("مستخدم ${userId.take(8)}", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPositive) { Text(positiveAction) }
                OutlinedButton(onClick = onNegative) { Text(negativeAction) }
            }
        }
    }
}

@Composable
private fun Avatar(size: androidx.compose.ui.unit.Dp = 48.dp) {
    Surface(modifier = Modifier.size(size), shape = CircleShape, color = Ink) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Color.White)
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(modifier.fillMaxWidth().padding(top = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Muted, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = Muted, textAlign = TextAlign.Center)
    }
}

// ---------------- OWNER ELITE ----------------

private fun writeAdminLog(
    db: FirebaseFirestore,
    action: String,
    targetUid: String = "",
    details: String = ""
) {
    db.collection("adminLogs").add(
        hashMapOf(
            "action" to action,
            "targetUid" to targetUid,
            "details" to details,
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
}

@Composable
private fun OwnerPanel(modifier: Modifier = Modifier) {
    val db = remember { FirebaseFirestore.getInstance() }
    var targetUid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var announcementTitle by remember { mutableStateOf("") }
    var announcementMessage by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var maintenance by remember { mutableStateOf(false) }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var bannedUsers by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var mutedUsers by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var userSearch by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<AdminUser?>(null) }
    var logs by remember { mutableStateOf<List<AdminLog>>(emptyList()) }

    DisposableEffect(Unit) {
        val configListener = db.collection("appConfig").document("global")
            .addSnapshotListener { snapshot, _ ->
                maintenance = snapshot?.getBoolean("maintenance") ?: false
            }
        val usersListener = db.collection("users").limit(100)
            .addSnapshotListener { snapshot, _ ->
                users = snapshot?.documents?.map { doc ->
                    AdminUser(doc.id, doc.getString("username") ?: "بدون اسم",
                        doc.getString("email") ?: "")
                } ?: emptyList()
            }
        val bansListener = db.collection("bans").whereEqualTo("active", true)
            .addSnapshotListener { snapshot, _ ->
                bannedUsers = snapshot?.documents?.map { doc ->
                    doc.id to (doc.getString("reason") ?: "بدون سبب")
                } ?: emptyList()
            }
        val mutesListener = db.collection("mutes").whereEqualTo("active", true)
            .addSnapshotListener { snapshot, _ ->
                mutedUsers = snapshot?.documents?.map { doc ->
                    doc.id to (doc.getString("reason") ?: "بدون سبب")
                } ?: emptyList()
            }
        val logsListener = db.collection("adminLogs").limit(30)
            .addSnapshotListener { snapshot, _ ->
                logs = snapshot?.documents?.map { doc ->
                    AdminLog(doc.id, doc.getString("action") ?: "",
                        doc.getString("targetUid") ?: "", doc.getString("details") ?: "")
                } ?: emptyList()
            }
        onDispose {
            configListener.remove()
            usersListener.remove()
            bansListener.remove()
            mutesListener.remove()
            logsListener.remove()
        }
    }    fun updateUserStatus(collection: String, active: Boolean, action: String) {
        val id = targetUid.trim()
        if (id.isBlank()) {
            status = "أدخل UID المستخدم أولاً."
            return
        }
        if (id == OWNER_UID) {
            status = "لا يمكن تطبيق هذا الإجراء على حساب المالك."
            return
        }
        busy = true
        val data = hashMapOf<String, Any>(
            "active" to active,
            "reason" to reason.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(collection).document(id).set(data)
            .addOnSuccessListener {
                writeAdminLog(db, action, id, reason.trim())
                busy = false
                status = if (active) "تم تنفيذ الإجراء بنجاح." else "تم إلغاء الإجراء."
                targetUid = ""
                reason = ""
            }
            .addOnFailureListener {
                busy = false
                status = "فشل التنفيذ: ${it.localizedMessage}"
            }
    }

    Column(
        modifier.fillMaxSize().background(RoyalBlack).padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, null, tint = RoyalGold, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("OWNER ELITE", color = RoyalGold, fontWeight = FontWeight.Bold,
                    fontSize = 22.sp, letterSpacing = 2.sp)
                Text("لوحة تحكم مالك LYNKO", color = Color.LightGray, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        status?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF242424)),
                modifier = Modifier.fillMaxWidth()) {
                Text(it, color = Color.White, modifier = Modifier.padding(12.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = RoyalGold)
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OwnerSectionCard("إدارة المستخدمين") {
                    OutlinedTextField(
                        value = targetUid, onValueChange = { targetUid = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("UID المستخدم") },
                        singleLine = true, colors = ownerFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reason, onValueChange = { reason = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("السبب أو الملاحظة") },
                        colors = ownerFieldColors()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { updateUserStatus("bans", true, "BAN") },
                            enabled = !busy, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E3030))
                        ) { Icon(Icons.Default.Block, null); Spacer(Modifier.width(5.dp)); Text("حظر") }
                        OutlinedButton(
                            onClick = { updateUserStatus("bans", false, "UNBAN") },
                            enabled = !busy, modifier = Modifier.weight(1f),
                            colors = ownerOutlinedColors()
                        ) { Text("فك الحظر") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { updateUserStatus("mutes", true, "MUTE") },
                            enabled = !busy, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8A681A))
                        ) { Icon(Icons.Default.VolumeOff, null); Spacer(Modifier.width(5.dp)); Text("كتم") }
                        OutlinedButton(
                            onClick = { updateUserStatus("mutes", false, "UNMUTE") },
                            enabled = !busy, modifier = Modifier.weight(1f),
                            colors = ownerOutlinedColors()
                        ) { Text("إلغاء الكتم") }
                    }
                }
            }

            item {
                OwnerSectionCard("إرسال إعلان") {
                    OutlinedTextField(
                        value = announcementTitle, onValueChange = { announcementTitle = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("عنوان الإعلان") },
                        singleLine = true, colors = ownerFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = announcementMessage, onValueChange = { announcementMessage = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("نص الإعلان") },
                        minLines = 3, colors = ownerFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (announcementTitle.isBlank() || announcementMessage.isBlank()) {
                                status = "اكتب عنوان الإعلان ونصه."
                            } else {
                                busy = true
                                db.collection("announcements").add(
                                    hashMapOf(
                                        "title" to announcementTitle.trim(),
                                        "message" to announcementMessage.trim(),
                                        "active" to true,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                ).addOnSuccessListener {
                                    writeAdminLog(db, "ANNOUNCEMENT",
                                        details = announcementTitle.trim())
                                    announcementTitle = ""
                                    announcementMessage = ""
                                    busy = false
                                    status = "تم نشر الإعلان."
                                }.addOnFailureListener {
                                    busy = false
                                    status = "فشل نشر الإعلان: ${it.localizedMessage}"
                                }
                            }
                        },
                        enabled = !busy, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold, contentColor = RoyalBlack
                        )
                    ) {
                        Icon(Icons.Default.Campaign, null)
                        Spacer(Modifier.width(8.dp))
                        Text("نشر الإعلان")
                    }
                }
            }

            item {
                OwnerSectionCard("وضع الصيانة") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (maintenance) "الصيانة مفعّلة" else "الصيانة متوقفة",
                                color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("حفظ الحالة في appConfig/global",
                                color = Color.LightGray, fontSize = 11.sp)
                        }
                        Switch(
                            checked = maintenance,
                            onCheckedChange = { enabled ->
                                busy = true
                                db.collection("appConfig").document("global")
                                    .set(
                                        hashMapOf(
                                            "maintenance" to enabled,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ), SetOptions.merge()
                                    )
                                    .addOnSuccessListener {
                                        writeAdminLog(db,
                                            if (enabled) "MAINTENANCE_ON" else "MAINTENANCE_OFF")
                                        maintenance = enabled
                                        busy = false
                                        status = "تم تحديث إعداد الصيانة."
                                    }.addOnFailureListener {
                                        busy = false
                                        status = "تعذر تحديث الصيانة: ${it.localizedMessage}"
                                    }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RoyalGold,
                                checkedTrackColor = Color(0xFF80651D)
                            )
                        )
                    }
                }
            }

            item {
                OwnerSectionCard("المستخدمون — أول 100 حساب") {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ابحث بالاسم أو البريد أو UID") },
                        singleLine = true,
                        colors = ownerFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    val filteredUsers = users.filter { user ->
                        user.username.contains(userSearch, ignoreCase = true) ||
                            user.email.contains(userSearch, ignoreCase = true) ||
                            user.uid.contains(userSearch, ignoreCase = true)
                    }
                    Text("النتائج: ${filteredUsers.size} من ${users.size}",
                        color = RoyalGold, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    if (filteredUsers.isEmpty()) {
                        Text("لا توجد نتائج مطابقة أو تعذر تحميل الحسابات.",
                            color = Color.LightGray)
                    }
                    filteredUsers.forEach { user ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(user.username, color = Color.White, fontWeight = FontWeight.SemiBold)
                            if (user.email.isNotBlank()) {
                                Text(user.email, color = Color.LightGray, fontSize = 12.sp)
                            }
                            Text(user.uid, color = RoyalGold, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = {
                                        targetUid = user.uid
                                        selectedUser = user
                                        status = "تم اختيار المستخدم."
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text("اختيار للإدارة", color = RoyalGold) }
                                TextButton(
                                    onClick = { selectedUser = user },
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text("التفاصيل", color = Color.LightGray) }
                            }
                            HorizontalDivider(color = Color(0xFF3A3A3A))
                        }
                    }
                    selectedUser?.let { user ->
                        Spacer(Modifier.height(8.dp))
                        Text("تفاصيل الحساب المحدد", color = RoyalGold,
                            fontWeight = FontWeight.Bold)
                        Text("الاسم: ${user.username}", color = Color.White)
                        Text("البريد: ${user.email.ifBlank { "غير متوفر" }}",
                            color = Color.LightGray)
                        Text("UID: ${user.uid}", color = Color.LightGray, fontSize = 11.sp)
                        TextButton(onClick = { selectedUser = null }) {
                            Text("إغلاق التفاصيل", color = RoyalGold)
                        }
                    }
                }
            }

            item {
                OwnerSectionCard("قوائم الحظر والكتم") {
                    Text("المحظورون: ${bannedUsers.size}",
                        color = Color(0xFFFF7777), fontWeight = FontWeight.SemiBold)
                    if (bannedUsers.isEmpty()) {
                        Text("لا يوجد مستخدمون محظورون حالياً.",
                            color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        bannedUsers.forEach { (uid, why) ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Text(uid, color = Color.White, fontSize = 11.sp)
                                Text("السبب: $why", color = Color.LightGray, fontSize = 11.sp)
                                TextButton(onClick = {
                                    targetUid = uid
                                    status = "تم وضع UID المحظور في حقل الإدارة."
                                }, contentPadding = PaddingValues(0.dp)) {
                                    Text("اختيار لفك الحظر", color = RoyalGold)
                                }
                                HorizontalDivider(color = Color(0xFF3A3A3A))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("المكتومون: ${mutedUsers.size}",
                        color = RoyalGold, fontWeight = FontWeight.SemiBold)
                    if (mutedUsers.isEmpty()) {
                        Text("لا يوجد مستخدمون مكتومون حالياً.",
                            color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        mutedUsers.forEach { (uid, why) ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Text(uid, color = Color.White, fontSize = 11.sp)
                                Text("السبب: $why", color = Color.LightGray, fontSize = 11.sp)
                                TextButton(onClick = {
                                    targetUid = uid
                                    status = "تم وضع UID المكتوم في حقل الإدارة."
                                }, contentPadding = PaddingValues(0.dp)) {
                                    Text("اختيار لإلغاء الكتم", color = RoyalGold)
                                }
                                HorizontalDivider(color = Color(0xFF3A3A3A))
                            }
                        }
                    }
                }
            }

            item {
                OwnerSectionCard("سجل الإدارة — آخر 30 عملية") {
                    if (logs.isEmpty()) Text("لا توجد عمليات مسجلة حتى الآن.",
                        color = Color.LightGray)
                    logs.forEach { log ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(log.action, color = RoyalGold, fontWeight = FontWeight.Bold)
                            if (log.targetUid.isNotBlank()) Text("UID: ${log.targetUid}",
                                color = Color.White, fontSize = 11.sp)
                            if (log.details.isNotBlank()) Text(log.details,
                                color = Color.LightGray, fontSize = 12.sp)
                            HorizontalDivider(color = Color(0xFF3A3A3A))
                        }
                    }
                }
            }

            item {
                Text("LYNKO OWNER ELITE", color = RoyalGold,
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    textAlign = TextAlign.Center, letterSpacing = 2.sp)
            }
        }
    }
}

@Composable
private fun OwnerSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF191919)),
        border = BorderStroke(1.dp, Color(0xFF66521D))
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ownerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = RoyalGold,
    unfocusedBorderColor = Color.Gray,
    focusedLabelColor = RoyalGold,
    unfocusedLabelColor = Color.LightGray,
    cursorColor = RoyalGold
)

@Composable
private fun ownerOutlinedColors() = ButtonDefaults.outlinedButtonColors(
    contentColor = RoyalGold
)
