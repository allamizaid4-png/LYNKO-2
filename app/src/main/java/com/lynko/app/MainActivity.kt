
package com.lynko.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

private const val OWNER_UID = "GI84VVZ4KrUQwrZadp1puLJedsG3"

private val Ink = Color(0xFF101010)
private val Paper = Color(0xFFF7F7F7)
private val Muted = Color(0xFF777777)
private val RoyalGold = Color(0xFFD4AF37)
private val RoyalBlack = Color(0xFF090909)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Ink,
                    background = Paper,
                    surface = Color.White
                )
            ) {
                LynkoApp()
            }
        }
    }
}

private enum class AppScreen {
    Splash, Welcome, Auth, Home
}

private enum class AppTab(val title: String) {
    Chats("المحادثات"),
    Friends("الأصدقاء"),
    Groups("المجموعات"),
    Profile("حسابي")
}

private data class LynkoUser(
    val uid: String,
    val username: String,
    val email: String = ""
)

private data class LynkoMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val createdAt: Timestamp?
)

private data class LynkoConversation(
    val id: String,
    val friendId: String,
    val friendName: String,
    val lastMessage: String
)

private data class FriendRequestData(
    val id: String,
    val senderId: String,
    val recipientId: String,
    val status: String
)

private data class OwnerUser(
    val uid: String,
    val username: String,
    val email: String
)

private fun ensurePublicProfile(
    db: FirebaseFirestore,
    uid: String,
    callback: (String?) -> Unit
) {
    db.collection("publicProfiles").document(uid).get()
        .addOnSuccessListener { existing ->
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

                    val data = hashMapOf<String, Any>(
                        "uid" to uid,
                        "username" to username,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    db.collection("publicProfiles").document(uid)
                        .set(data)
                        .addOnSuccessListener { callback(null) }
                        .addOnFailureListener {
                            callback(it.localizedMessage ?: "تعذر إنشاء الملف العام.")
                        }
                }
                .addOnFailureListener {
                    callback(it.localizedMessage ?: "تعذر قراءة الحساب.")
                }
        }
        .addOnFailureListener {
            callback(it.localizedMessage ?: "تعذر التحقق من الحساب.")
        }
}

@Composable
private fun LynkoApp() {
    val auth = remember { FirebaseAuth.getInstance() }

    var screen by remember { mutableStateOf(AppScreen.Splash) }
    var selectedTab by remember { mutableStateOf(AppTab.Chats) }
    var createAccount by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Paper
    ) {
        when (screen) {
            AppScreen.Splash -> {
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1000)
                    screen = if (auth.currentUser != null) {
                        AppScreen.Home
                    } else {
                        AppScreen.Welcome
                    }
                }
                SplashScreen()
            }

            AppScreen.Welcome -> WelcomeScreen(
                onCreate = {
                    createAccount = true
                    screen = AppScreen.Auth
                },
                onLogin = {
                    createAccount = false
                    screen = AppScreen.Auth
                }
            )

            AppScreen.Auth -> AuthScreen(
                initialCreate = createAccount,
                onBack = { screen = AppScreen.Welcome },
                onSuccess = {
                    selectedTab = AppTab.Chats
                    screen = AppScreen.Home
                }
            )

            AppScreen.Home -> HomeScreen(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                onLogout = {
                    auth.signOut()
                    selectedTab = AppTab.Chats
                    screen = AppScreen.Welcome
                }
            )
        }
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(76.dp)
            .background(Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.AllInclusive,
            contentDescription = "LYNKO",
            tint = RoyalGold,
            modifier = Modifier.size(44.dp)
        )
    }
}

@Composable
private fun SplashScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark(Modifier.size(112.dp))
        Spacer(Modifier.height(24.dp))
        Text(
            "LYNKO",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 5.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Connect Without Limits",
            color = Color.LightGray,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun WelcomeScreen(
    onCreate: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark(Modifier.size(112.dp))
        Spacer(Modifier.height(25.dp))

        Text("مرحباً بك في", color = Color.LightGray)
        Text(
            "LYNKO",
            color = Color.White,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )

        Spacer(Modifier.height(42.dp))

        Text(
            "اختر رحلتك",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onCreate,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RoyalGold,
                contentColor = RoyalBlack
            )
        ) {
            Text("إنشاء حساب جديد", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            )
        ) {
            Text("لدي حساب بالفعل")
        }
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

    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(initialCreate) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        TextButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, null)
            Spacer(Modifier.width(6.dp))
            Text("رجوع")
        }

        Text(
            if (create) "إنشاء حسابك" else "تسجيل الدخول",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(22.dp))

        if (create) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("اسم المستخدم") },
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("البريد الإلكتروني") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            )
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("كلمة المرور") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            )
        )

        Spacer(Modifier.height(14.dp))

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = {
                error = null

                if (email.isBlank() || password.isBlank()) {
                    error = "أدخل البريد الإلكتروني وكلمة المرور."
                    return@Button
                }

                if (create && username.trim().length !in 3..24) {
                    error = "اسم المستخدم يجب أن يكون بين 3 و24 حرفاً."
                    return@Button
                }

                if (create && password.length < 6) {
                    error = "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
                    return@Button
                }

                loading = true

                if (create) {
                    auth.createUserWithEmailAndPassword(
                        email.trim(),
                        password
                    ).addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            loading = false
                            error = task.exception?.localizedMessage
                                ?: "تعذر إنشاء الحساب."
                            return@addOnCompleteListener
                        }

                        val user = auth.currentUser

                        if (user == null) {
                            loading = false
                            error = "تعذر تحديد الحساب."
                            return@addOnCompleteListener
                        }

                        val profile = hashMapOf<String, Any>(
                            "uid" to user.uid,
                            "email" to email.trim(),
                            "username" to username.trim(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        db.collection("users").document(user.uid)
                            .set(profile)
                            .addOnSuccessListener {
                                ensurePublicProfile(db, user.uid) { problem ->
                                    loading = false
                                    if (problem == null) {
                                        onSuccess()
                                    } else {
                                        error = problem
                                    }
                                }
                            }
                            .addOnFailureListener {
                                loading = false
                                error = it.localizedMessage
                                    ?: "تعذر حفظ بيانات الحساب."
                            }
                    }
                } else {
                    auth.signInWithEmailAndPassword(
                        email.trim(),
                        password
                    ).addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            loading = false
                            error = task.exception?.localizedMessage
                                ?: "بيانات الدخول غير صحيحة."
                            return@addOnCompleteListener
                        }

                        val uid = auth.currentUser?.uid

                        if (uid == null) {
                            loading = false
                            error = "تعذر تحديد الحساب."
                            return@addOnCompleteListener
                        }

                        ensurePublicProfile(db, uid) { problem ->
                            loading = false
                            if (problem == null) {
                                onSuccess()
                            } else {
                                error = problem
                            }
                        }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White
                )
            } else {
                Text(if (create) "إنشاء الحساب" else "دخول")
            }
        }

        TextButton(
            onClick = {
                create = !create
                error = null
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                if (create) "لديك حساب؟ سجل الدخول"
                else "مستخدم جديد؟ أنشئ حساباً"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    onLogout: () -> Unit
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val isOwner = uid == OWNER_UID

    var activeFriend by remember { mutableStateOf<LynkoUser?>(null) }
    var activeConversation by remember { mutableStateOf<String?>(null) }
    var showOwner by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when {
                            showOwner -> "OWNER ELITE"
                            activeFriend != null -> activeFriend!!.username
                            else -> "LYNKO"
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = if (showOwner) RoyalGold else Ink
                    )
                },
                navigationIcon = {
                    if (showOwner || activeFriend != null) {
                        IconButton(onClick = {
                            showOwner = false
                            activeFriend = null
                            activeConversation = null
                        }) {
                            Icon(Icons.Default.ArrowBack, "رجوع")
                        }
                    } else {
                        BrandMark(
                            Modifier
                                .padding(start = 12.dp)
                                .size(34.dp)
                        )
                    }
                },
                actions = {
                    if (isOwner && !showOwner && activeFriend == null) {
                        IconButton(onClick = { showOwner = true }) {
                            Icon(
                                Icons.Default.Star,
                                "OWNER ELITE",
                                tint = RoyalGold
                            )
                        }
                    }

                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, "تسجيل الخروج")
                    }
                }
            )
        },
        bottomBar = {
            if (!showOwner && activeFriend == null) {
                NavigationBar(containerColor = Color.White) {
                    AppTab.values().forEach { tab ->
                        val icon = when (tab) {
                            AppTab.Chats -> Icons.Default.Chat
                            AppTab.Friends -> Icons.Default.People
                            AppTab.Groups -> Icons.Default.Groups
                            AppTab.Profile -> Icons.Default.Person
                        }

                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(icon, null) },
                            label = { Text(tab.title) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                showOwner -> OwnerPanel()

                activeFriend != null && activeConversation != null -> {
                    ChatScreen(
                        friend = activeFriend!!,
                        conversationId = activeConversation!!
                    )
                }

                selectedTab == AppTab.Chats -> {
                    ChatsScreen(
                        onOpenChat = { friend, conversationId ->
                            activeFriend = friend
                            activeConversation = conversationId
                        }
                    )
                }

                selectedTab == AppTab.Friends -> {
                    FriendsScreen(
                        onOpenChat = { friend ->
                            val myId = uid ?: return@FriendsScreen
                            val participants = listOf(myId, friend.uid).sorted()
                            val conversationId = participants.joinToString("_")
                            val ref = FirebaseFirestore.getInstance()
                                .collection("conversations")
                                .document(conversationId)

                            ref.get().addOnSuccessListener { document ->
                                if (document.exists()) {
                                    activeFriend = friend
                                    activeConversation = conversationId
                                } else {
                                    val data = hashMapOf<String, Any>(
                                        "participants" to participants,
                                        "lastMessage" to "",
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "lastMessageAt" to FieldValue.serverTimestamp()
                                    )

                                    ref.set(data).addOnSuccessListener {
                                        activeFriend = friend
                                        activeConversation = conversationId
                                    }
                                }
                            }
                        }
                    )
                }

                selectedTab == AppTab.Groups -> {
                    EmptyState(
                        Icons.Default.Groups,
                        "المجموعات",
                        "ستتوفر المجموعات في المرحلة القادمة."
                    )
                }

                else -> {
                    ProfileScreen(onLogout = onLogout)
                }
            }
        }
    }
}


@Composable
private fun ChatScreen(
    friend: LynkoUser,
    conversationId: String
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val myId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    var messages by remember {
        mutableStateOf<List<LynkoMessage>>(emptyList())
    }
    var messageText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    DisposableEffect(conversationId) {
        val listener = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt")
            .addSnapshotListener { snapshot, exception ->

                if (exception != null) {
                    error = exception.localizedMessage
                    return@addSnapshotListener
                }

                messages = snapshot?.documents?.map { doc ->
                    LynkoMessage(
                        id = doc.id,
                        senderId = doc.getString("senderId") ?: "",
                        text = doc.getString("text") ?: "",
                        createdAt = doc.getTimestamp("createdAt")
                    )
                } ?: emptyList()
            }

        onDispose {
            listener.remove()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0D))
    ) {

        // منطقة الرسائل
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 100.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Chat,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "ابدأ محادثتك مع ${friend.username}",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "أرسل أول رسالة عبر LYNKO",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { message ->

                val mine = message.senderId == myId

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) {
                        Arrangement.End
                    } else {
                        Arrangement.Start
                    },
                    verticalAlignment = Alignment.Bottom
                ) {

                    if (!mine) {
                        Avatar(30.dp)
                        Spacer(Modifier.width(7.dp))
                    }

                    Column(
                        modifier = Modifier.widthIn(max = 290.dp),
                        horizontalAlignment = if (mine) {
                            Alignment.End
                        } else {
                            Alignment.Start
                        }
                    ) {

                        Card(
                            shape = RoundedCornerShape(
                                topStart = 19.dp,
                                topEnd = 19.dp,
                                bottomStart = if (mine) 19.dp else 5.dp,
                                bottomEnd = if (mine) 5.dp else 19.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (mine) {
                                    Color(0xFF302817)
                                } else {
                                    Color(0xFF252529)
                                }
                            ),
                            border = if (mine) {
                                androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Color(0xFF80651D)
                                )
                            } else {
                                null
                            }
                        ) {
                            Text(
                                text = message.text,
                                modifier = Modifier.padding(
                                    horizontal = 15.dp,
                                    vertical = 11.dp
                                ),
                                color = Color.White,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )
                        }

                        Spacer(Modifier.height(3.dp))

                        val time = message.createdAt?.toDate()?.let {
                            android.text.format.DateFormat.format(
                                "hh:mm a",
                                it
                            ).toString()
                        } ?: "..."

                        Text(
                            text = time,
                            color = Color.Gray,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(
                                horizontal = 5.dp
                            )
                        )
                    }
                }
            }
        }

        // رسائل الخطأ
        error?.let {
            Text(
                text = it,
                color = Color(0xFFFF7777),
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 5.dp
                )
            )
        }

        // شريط كتابة الرسائل
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151518))
                .padding(
                    horizontal = 10.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            OutlinedTextField(
                value = messageText,
                onValueChange = {
                    messageText = it
                },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "اكتب رسالتك...",
                        color = Color.Gray
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = RoyalGold,
                    unfocusedBorderColor = Color(0xFF555555),
                    cursorColor = RoyalGold,
                    focusedContainerColor = Color(0xFF202024),
                    unfocusedContainerColor = Color(0xFF202024)
                )
            )

            Spacer(Modifier.width(9.dp))

            FilledIconButton(
                onClick = {
                    val text = messageText.trim()

                    if (
                        text.isBlank() ||
                        myId.isBlank() ||
                        sending
                    ) return@FilledIconButton

                    sending = true
                    error = null

                    val data = hashMapOf<String, Any>(
                        "senderId" to myId,
                        "text" to text,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    db.collection("conversations")
                        .document(conversationId)
                        .collection("messages")
                        .add(data)
                        .addOnSuccessListener {

                            db.collection("conversations")
                                .document(conversationId)
                                .update(
                                    mapOf(
                                        "lastMessage" to text,
                                        "lastMessageAt" to
                                            FieldValue.serverTimestamp()
                                    )
                                )

                            messageText = ""
                            sending = false
                        }
                        .addOnFailureListener {
                            sending = false
                            error = it.localizedMessage
                                ?: "تعذر إرسال الرسالة."
                        }
                },
                enabled = messageText.isNotBlank() && !sending,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = RoyalGold,
                    contentColor = RoyalBlack,
                    disabledContainerColor = Color(0xFF393939),
                    disabledContentColor = Color.Gray
                )
            ) {
                if (sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(21.dp),
                        color = RoyalBlack,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "إرسال"
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendsScreen(
    onOpenChat: (LynkoUser) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    var section by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LynkoUser>>(emptyList()) }
    var incoming by remember { mutableStateOf<List<FriendRequestData>>(emptyList()) }
    var outgoing by remember { mutableStateOf<List<FriendRequestData>>(emptyList()) }
    var friends by remember { mutableStateOf<List<LynkoUser>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        if (uid == null) return

        loading = true

        db.collection("friendRequests")
            .whereEqualTo("recipientId", uid)
            .get()
            .addOnSuccessListener { received ->
                incoming = received.documents.mapNotNull { doc ->
                    FriendRequestData(
                        doc.id,
                        doc.getString("senderId") ?: return@mapNotNull null,
                        doc.getString("recipientId") ?: return@mapNotNull null,
                        doc.getString("status") ?: ""
                    )
                }.filter { it.status == "pending" }

                db.collection("friendRequests")
                    .whereEqualTo("senderId", uid)
                    .get()
                    .addOnSuccessListener { sent ->
                        outgoing = sent.documents.mapNotNull { doc ->
                            FriendRequestData(
                                doc.id,
                                doc.getString("senderId") ?: return@mapNotNull null,
                                doc.getString("recipientId") ?: return@mapNotNull null,
                                doc.getString("status") ?: ""
                            )
                        }.filter { it.status == "pending" }

                        val ids = (
                            sent.documents.mapNotNull {
                                if (it.getString("status") == "accepted") {
                                    it.getString("recipientId")
                                } else null
                            } +
                            received.documents.mapNotNull {
                                if (it.getString("status") == "accepted") {
                                    it.getString("senderId")
                                } else null
                            }
                        ).distinct()

                        if (ids.isEmpty()) {
                            friends = emptyList()
                            loading = false
                        } else {
                            val loaded = mutableListOf<LynkoUser>()
                            var remaining = ids.size

                            ids.forEach { friendId ->
                                db.collection("publicProfiles")
                                    .document(friendId)
                                    .get()
                                    .addOnSuccessListener { profile ->
                                        loaded.add(
                                            LynkoUser(
                                                friendId,
                                                profile.getString("username")
                                                    ?: "مستخدم LYNKO"
                                            )
                                        )
                                        remaining--
                                        if (remaining == 0) {
                                            friends = loaded
                                            loading = false
                                        }
                                    }
                                    .addOnFailureListener {
                                        remaining--
                                        if (remaining == 0) {
                                            friends = loaded
                                            loading = false
                                        }
                                    }
                            }
                        }
                    }
                    .addOnFailureListener {
                        loading = false
                        message = it.localizedMessage
                    }
            }
            .addOnFailureListener {
                loading = false
                message = it.localizedMessage
            }
    }

    LaunchedEffect(uid) { refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text(
            "الأصدقاء",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("بحث", "الواردة", "المرسلة", "أصدقائي")
                .forEachIndexed { index, title ->
                    FilterChip(
                        selected = section == index,
                        onClick = { section = index },
                        label = { Text(title) }
                    )
                }
        }

        message?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        when (section) {
            0 -> {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اسم المستخدم") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val term = searchText.trim()

                                if (term.length < 3) {
                                    message = "أدخل 3 أحرف على الأقل."
                                } else {
                                    loading = true
                                    db.collection("publicProfiles")
                                        .whereEqualTo("username", term)
                                        .limit(20)
                                        .get()
                                        .addOnSuccessListener { snapshot ->
                                            results = snapshot.documents.mapNotNull { doc ->
                                                if (doc.id == uid) {
                                                    null
                                                } else {
                                                    LynkoUser(
                                                        doc.id,
                                                        doc.getString("username")
                                                            ?: "مستخدم"
                                                    )
                                                }
                                            }
                                            loading = false
                                        }
                                        .addOnFailureListener {
                                            loading = false
                                            message = it.localizedMessage
                                        }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Search, "بحث")
                        }
                    }
                )

                LazyColumn {
                    items(results, key = { it.uid }) { user ->
                        UserRow(user, "إضافة", Icons.Default.PersonAdd) {
                            if (uid != null) {
                                loading = true

                                db.collection("friendRequests")
                                    .whereEqualTo("senderId", uid)
                                    .get()
                                    .addOnSuccessListener { sent ->
                                        val exists = sent.documents.any {
                                            it.getString("recipientId") == user.uid &&
                                                it.getString("status") in
                                                listOf("pending", "accepted")
                                        }

                                        if (exists) {
                                            loading = false
                                            message = "سبق إرسال طلب أو أنكما صديقان."
                                        } else {
                                            val request = hashMapOf<String, Any>(
                                                "senderId" to uid,
                                                "recipientId" to user.uid,
                                                "status" to "pending",
                                                "createdAt" to FieldValue.serverTimestamp()
                                            )

                                            db.collection("friendRequests")
                                                .add(request)
                                                .addOnSuccessListener {
                                                    loading = false
                                                    message = "تم إرسال طلب الصداقة."
                                                    refresh()
                                                }
                                                .addOnFailureListener {
                                                    loading = false
                                                    message = it.localizedMessage
                                                }
                                        }
                                    }
                                    .addOnFailureListener {
                                        loading = false
                                        message = it.localizedMessage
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
                            request.senderId,
                            onAccept = {
                                db.collection("friendRequests")
                                    .document(request.id)
                                    .update("status", "accepted")
                                    .addOnSuccessListener {
                                        message = "تم قبول الطلب."
                                        refresh()
                                    }
                                    .addOnFailureListener {
                                        message = it.localizedMessage
                                    }
                            },
                            onReject = {
                                db.collection("friendRequests")
                                    .document(request.id)
                                    .update("status", "rejected")
                                    .addOnSuccessListener {
                                        message = "تم رفض الطلب."
                                        refresh()
                                    }
                                    .addOnFailureListener {
                                        message = it.localizedMessage
                                    }
                            }
                        )
                    }
                }

                if (incoming.isEmpty()) {
                    EmptyMessage("لا توجد طلبات واردة.")
                }
            }

            2 -> {
                LazyColumn {
                    items(outgoing, key = { it.id }) { request ->
                        UserRow(
                            LynkoUser(
                                request.recipientId,
                                "مستخدم ${request.recipientId.take(6)}"
                            ),
                            "قيد الانتظار",
                            Icons.Default.Schedule
                        ) {}
                    }
                }

                if (outgoing.isEmpty()) {
                    EmptyMessage("لا توجد طلبات مرسلة.")
                }
            }

            3 -> {
                LazyColumn {
                    items(friends, key = { it.uid }) { friend ->
                        UserRow(
                            friend,
                            "مراسلة",
                            Icons.Default.Chat
                        ) {
                            onOpenChat(friend)
                        }
                    }
                }

                if (friends.isEmpty()) {
                    EmptyMessage("لم تضف أي أصدقاء بعد.")
                }
            }
        }

        TextButton(
            onClick = { refresh() },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Icon(Icons.Default.Refresh, null)
            Spacer(Modifier.width(5.dp))
            Text("تحديث")
        }
    }
}

@Composable
private fun UserRow(
    user: LynkoUser,
    actionText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(42.dp)
            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f)) {
                Text(user.username, fontWeight = FontWeight.SemiBold)
                Text(
                    user.uid.take(8),
                    color = Muted,
                    fontSize = 11.sp
                )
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
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "مستخدم ${userId.take(8)}",
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAccept) {
                    Text("قبول")
                }

                OutlinedButton(onClick = onReject) {
                    Text("رفض")
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(onLogout: () -> Unit) {
    val user = FirebaseAuth.getInstance().currentUser
    val db = remember { FirebaseFirestore.getInstance() }

    var username by remember { mutableStateOf("مستخدم LYNKO") }

    LaunchedEffect(user?.uid) {
        user?.uid?.let { uid ->
            db.collection("users").document(uid).get()
                .addOnSuccessListener {
                    username = it.getString("username") ?: username
                }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(30.dp))
        Avatar(90.dp)
        Spacer(Modifier.height(16.dp))

        Text(
            username,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            user?.email ?: "",
            color = Muted
        )

        if (user?.uid == OWNER_UID) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = RoyalGold,
                shape = RoundedCornerShape(30.dp)
            ) {
                Text(
                    "OWNER",
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 8.dp
                    ),
                    color = RoyalBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Logout, null)
            Spacer(Modifier.width(8.dp))
            Text("تسجيل الخروج")
        }
    }
}

@Composable
private fun Avatar(size: androidx.compose.ui.unit.Dp = 48.dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = Ink
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.Person,
                null,
                tint = RoyalGold,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            null,
            tint = Muted,
            modifier = Modifier.size(58.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            color = Muted,
            textAlign = TextAlign.Center
        )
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
private fun OwnerPanel() {
    val db = remember { FirebaseFirestore.getInstance() }

    var targetUid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var announcementTitle by remember { mutableStateOf("") }
    var announcementMessage by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var maintenance by remember { mutableStateOf(false) }
    var users by remember { mutableStateOf<List<OwnerUser>>(emptyList()) }
    var banned by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var muted by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var search by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val configListener = db.collection("appConfig")
            .document("global")
            .addSnapshotListener { snapshot, _ ->
                maintenance = snapshot?.getBoolean("maintenance") ?: false
            }

        val usersListener = db.collection("users")
            .limit(100)
            .addSnapshotListener { snapshot, _ ->
                users = snapshot?.documents?.map { doc ->
                    OwnerUser(
                        doc.id,
                        doc.getString("username") ?: "بدون اسم",
                        doc.getString("email") ?: ""
                    )
                } ?: emptyList()
            }

        val bansListener = db.collection("bans")
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, _ ->
                banned = snapshot?.documents?.map { doc ->
                    doc.id to (doc.getString("reason") ?: "بدون سبب")
                } ?: emptyList()
            }

        val mutesListener = db.collection("mutes")
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, _ ->
                muted = snapshot?.documents?.map { doc ->
                    doc.id to (doc.getString("reason") ?: "بدون سبب")
                } ?: emptyList()
            }

        onDispose {
            configListener.remove()
            usersListener.remove()
            bansListener.remove()
            mutesListener.remove()
        }
    }

    fun updateUserStatus(
        collection: String,
        active: Boolean,
        action: String
    ) {
        val id = targetUid.trim()

        if (id.isBlank()) {
            status = "أدخل UID المستخدم أولاً."
            return
        }

        if (id == OWNER_UID) {
            status = "لا يمكن تطبيق الإجراء على حساب المالك."
            return
        }

        busy = true

        val data = hashMapOf<String, Any>(
            "active" to active,
            "reason" to reason.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection(collection)
            .document(id)
            .set(data)
            .addOnSuccessListener {
                writeAdminLog(db, action, id, reason.trim())
                busy = false
                status = "تم تنفيذ العملية."
                targetUid = ""
                reason = ""
            }
            .addOnFailureListener {
                busy = false
                status = "فشل التنفيذ: ${it.localizedMessage}"
            }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(RoyalBlack)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Star,
                null,
                tint = RoyalGold,
                modifier = Modifier.size(32.dp)
            )

            Spacer(Modifier.width(10.dp))

            Column {
                Text(
                    "OWNER ELITE",
                    color = RoyalGold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    "لوحة تحكم مالك LYNKO",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        status?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF242424)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    it,
                    color = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (busy) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = RoyalGold
            )
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OwnerCard("إدارة المستخدمين") {
                    OutlinedTextField(
                        value = targetUid,
                        onValueChange = { targetUid = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("UID المستخدم") },
                        singleLine = true,
                        colors = ownerFieldColors()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("السبب أو الملاحظة") },
                        colors = ownerFieldColors()
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                updateUserStatus("bans", true, "BAN")
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF9E3030)
                            )
                        ) {
                            Icon(Icons.Default.Block, null)
                            Spacer(Modifier.width(5.dp))
                            Text("حظر")
                        }

                        OutlinedButton(
                            onClick = {
                                updateUserStatus("bans", false, "UNBAN")
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ownerOutlinedColors()
                        ) {
                            Text("فك الحظر")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                updateUserStatus("mutes", true, "MUTE")
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF8A681A)
                            )
                        ) {
                            Icon(Icons.Default.VolumeOff, null)
                            Spacer(Modifier.width(5.dp))
                            Text("كتم")
                        }

                        OutlinedButton(
                            onClick = {
                                updateUserStatus("mutes", false, "UNMUTE")
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ownerOutlinedColors()
                        ) {
                            Text("إلغاء الكتم")
                        }
                    }
                }
            }

            item {
                OwnerCard("إرسال إعلان") {
                    OutlinedTextField(
                        value = announcementTitle,
                        onValueChange = { announcementTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("عنوان الإعلان") },
                        singleLine = true,
                        colors = ownerFieldColors()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = announcementMessage,
                        onValueChange = { announcementMessage = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("نص الإعلان") },
                        minLines = 3,
                        colors = ownerFieldColors()
                    )

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (
                                announcementTitle.isBlank() ||
                                announcementMessage.isBlank()
                            ) {
                                status = "اكتب عنوان الإعلان ونصه."
                            } else {
                                busy = true

                                db.collection("announcements")
                                    .add(
                                        hashMapOf(
                                            "title" to announcementTitle.trim(),
                                            "message" to announcementMessage.trim(),
                                            "active" to true,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    .addOnSuccessListener {
                                        writeAdminLog(
                                            db,
                                            "ANNOUNCEMENT",
                                            details = announcementTitle.trim()
                                        )
                                        announcementTitle = ""
                                        announcementMessage = ""
                                        busy = false
                                        status = "تم نشر الإعلان."
                                    }
                                    .addOnFailureListener {
                                        busy = false
                                        status = it.localizedMessage
                                    }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = RoyalBlack
                        )
                    ) {
                        Icon(Icons.Default.Campaign, null)
                        Spacer(Modifier.width(8.dp))
                        Text("نشر الإعلان")
                    }
                }
            }

            item {
                OwnerCard("وضع الصيانة") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (maintenance) "الصيانة مفعّلة"
                                else "الصيانة متوقفة",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "إعداد appConfig/global",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }

                        Switch(
                            checked = maintenance,
                            onCheckedChange = { enabled ->
                                busy = true

                                db.collection("appConfig")
                                    .document("global")
                                    .set(
                                        hashMapOf(
                                            "maintenance" to enabled,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    )
                                    .addOnSuccessListener {
                                        maintenance = enabled
                                        writeAdminLog(
                                            db,
                                            if (enabled) {
                                                "MAINTENANCE_ON"
                                            } else {
                                                "MAINTENANCE_OFF"
                                            }
                                        )
                                        busy = false
                                        status = "تم تحديث وضع الصيانة."
                                    }
                                    .addOnFailureListener {
                                        busy = false
                                        status = it.localizedMessage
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
                OwnerCard("المستخدمون — أول 100 حساب") {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("بحث بالاسم أو البريد أو UID") },
                        singleLine = true,
                        colors = ownerFieldColors()
                    )

                    Spacer(Modifier.height(8.dp))

                    val filtered = users.filter {
                        it.username.contains(search, true) ||
                            it.email.contains(search, true) ||
                            it.uid.contains(search, true)
                    }

                    Text(
                        "عدد النتائج: ${filtered.size}",
                        color = RoyalGold
                    )

                    filtered.forEach { user ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp)
                        ) {
                            Text(
                                user.username,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                user.email,
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                            Text(
                                user.uid,
                                color = RoyalGold,
                                fontSize = 10.sp
                            )

                            TextButton(
                                onClick = {
                                    targetUid = user.uid
                                    status = "تم اختيار المستخدم."
                                }
                            ) {
                                Text(
                                    "اختيار للإدارة",
                                    color = RoyalGold
                                )
                            }

                            HorizontalDivider(
                                color = Color(0xFF3A3A3A)
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        Text(
                            "لا توجد نتائج.",
                            color = Color.LightGray
                        )
                    }
                }
            }

            item {
                OwnerCard("قوائم الحظر والكتم") {
                    Text(
                        "المحظورون: ${banned.size}",
                        color = Color(0xFFFF7777),
                        fontWeight = FontWeight.Bold
                    )

                    banned.forEach { item ->
                        Text(
                            item.first,
                            color = Color.White,
                            fontSize = 11.sp
                        )
                        Text(
                            "السبب: ${item.second}",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                        TextButton(
                            onClick = { targetUid = item.first }
                        ) {
                            Text(
                                "اختيار لفك الحظر",
                                color = RoyalGold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "المكتومون: ${muted.size}",
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )

                    muted.forEach { item ->
                        Text(
                            item.first,
                            color = Color.White,
                            fontSize = 11.sp
                        )
                        Text(
                            "السبب: ${item.second}",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                        TextButton(
                            onClick = { targetUid = item.first }
                        ) {
                            Text(
                                "اختيار لإلغاء الكتم",
                                color = RoyalGold
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "LYNKO OWNER ELITE",
                    color = RoyalGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    textAlign = TextAlign.Center,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
private fun OwnerCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF191919)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFF66521D)
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                title,
                color = RoyalGold,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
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

@Composable
private fun ChatsScreen(
    onOpenChat: (LynkoUser, String) -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    var conversations by remember {
        mutableStateOf<List<LynkoConversation>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    DisposableEffect(uid) {
        if (uid == null) {
            loading = false
            error = "يرجى تسجيل الدخول أولاً."
            onDispose { }
        } else {
            val listener = db.collection("conversations")
                .whereArrayContains("participants", uid)
                .addSnapshotListener { snapshot, exception ->

                    if (exception != null) {
                        loading = false
                        error = exception.localizedMessage
                            ?: "تعذر تحميل المحادثات."
                        return@addSnapshotListener
                    }

                    val documents = snapshot?.documents.orEmpty()

                    if (documents.isEmpty()) {
                        conversations = emptyList()
                        loading = false
                        error = null
                        return@addSnapshotListener
                    }

                    loading = true
                    error = null

                    val loaded = mutableListOf<LynkoConversation>()
                    var remaining = documents.size

                    documents.forEach { doc ->
                        val participants =
                            doc.get("participants") as? List<*>

                        val friendId = participants
                            ?.filterIsInstance<String>()
                            ?.firstOrNull { it != uid }

                        if (friendId == null) {
                            remaining--

                            if (remaining == 0) {
                                conversations = loaded.toList()
                                loading = false
                            }
                        } else {
                            db.collection("publicProfiles")
                                .document(friendId)
                                .get()
                                .addOnCompleteListener { task ->

                                    val name = if (task.isSuccessful) {
                                        task.result
                                            ?.getString("username")
                                            ?: "مستخدم LYNKO"
                                    } else {
                                        "مستخدم LYNKO"
                                    }

                                    loaded.add(
                                        LynkoConversation(
                                            id = doc.id,
                                            friendId = friendId,
                                            friendName = name,
                                            lastMessage = doc.getString(
                                                "lastMessage"
                                            ) ?: ""
                                        )
                                    )

                                    remaining--

                                    if (remaining == 0) {
                                        conversations = loaded.toList()
                                        loading = false
                                    }
                                }
                        }
                    }
                }

            onDispose {
                listener.remove()
            }
        }
    }

    val filtered = conversations.filter {
        it.friendName.contains(search, ignoreCase = true) ||
            it.lastMessage.contains(search, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(14.dp)
    ) {
        Text(
            text = "المحادثات",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text("ابحث في المحادثات")
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "بحث")
            },
            shape = RoundedCornerShape(15.dp)
        )

        Spacer(Modifier.height(12.dp))

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        if (!loading && filtered.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Chat,
                title = "لا توجد محادثات",
                subtitle = "ابدأ محادثة مع أحد أصدقائك."
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(
                items = filtered,
                key = { it.id }
            ) { chat ->

                Card(
                    onClick = {
                        onOpenChat(
                            LynkoUser(
                                uid = chat.friendId,
                                username = chat.friendName
                            ),
                            chat.id
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(48.dp)

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = chat.friendName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Ink
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = chat.lastMessage.ifBlank {
                                    "ابدأ المحادثة الآن"
                                },
                                color = Muted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }

                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Muted
                        )
                    }
                }
            }
        }
    }
}
