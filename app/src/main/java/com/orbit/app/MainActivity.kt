package com.orbit.app

import android.os.Bundle
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.orbit.app.data.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File

private val Bg = Color(0xFF080B12)
private val Panel = Color(0xFF111827)
private val Blue = Color(0xFF258CFF)
private val Muted = Color(0xFF9AA8BC)
private val White = Color(0xFFF4F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = OrbitDatabase(this)
        setContent { OrbitTheme { OrbitApp(database) } }
    }
}

@Composable
private fun OrbitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel, onPrimary = White, onBackground = White, onSurface = White), content = content)
}

@Composable
private fun OrbitApp(db: OrbitDatabase) {
    var user by remember { mutableStateOf<User?>(null) }
    var page by remember { mutableStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    if (user == null) {
        AuthScreen(db) { user = it }
    } else {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Color(0xFF0D1320), contentColor = White) {
                val entries = listOf("الرئيسية", "استكشف", "المجتمعات", "الأصدقاء", "حسابي")
                val icons = listOf(Icons.Default.Home, Icons.Default.Explore, Icons.Default.Groups, Icons.Default.Groups, Icons.Default.Person)
                entries.forEachIndexed { index, label ->
                    NavigationBarItem(selected = page == index, onClick = { page = index }, icon = { Icon(icons[index], contentDescription = label) }, label = { Text(label, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Blue.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            key(refresh) {
                when (page) {
                    0 -> HomeScreen(db, user!!, Modifier.padding(padding), onPost = { refresh++ })
                    1 -> ExploreScreen(db, Modifier.padding(padding))
                    2 -> CommunitiesScreen(db, user!!.id, Modifier.padding(padding))
                    3 -> FriendsScreen(db, user!!, Modifier.padding(padding))
                    else -> ProfileScreen(db, user!!, Modifier.padding(padding), onLogout = { user = null }, onSaved = { refresh++ })
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(db: OrbitDatabase, onAuthenticated: (User) -> Unit) {
    var register by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101C32), Bg, Bg))).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(82.dp).background(Brush.radialGradient(listOf(Color(0xFF163D70), Color(0xFF0D1B30))), RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) { Image(painter = painterResource(R.drawable.orbit_mark), contentDescription = "ORBIT", modifier = Modifier.size(58.dp)) }
            Text("ORBIT", color = White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
            Text("Your World. One Orbit.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Text(if (register) "إنشاء حساب جديد" else "مرحباً بعودتك", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (register) OrbitField(displayName, { displayName = it }, "الاسم الظاهر")
            if (register) OrbitField(username, { username = it }, "اسم المستخدم (username)")
            OrbitField(email, { email = it }, "البريد الإلكتروني", KeyboardType.Email)
            OrbitField(password, { password = it }, "كلمة المرور", secret = true)
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7474), fontSize = 12.sp)
            Button(onClick = {
                val result = if (register) db.register(displayName, username, email, password) else db.login(email, password)
                result.onSuccess(onAuthenticated).onFailure { error = it.message ?: "حدث خطأ غير متوقع" }
            }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                Text(if (register) "إنشاء الحساب" else "تسجيل الدخول", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { register = !register; error = "" }) { Text(if (register) "لديك حساب؟ تسجيل الدخول" else "ليس لديك حساب؟ أنشئ حساباً", color = Blue) }
            Text("مساحتك الرقمية. مجتمعك يبدأ هنا.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun OrbitField(value: String, onValue: (String) -> Unit, label: String, type: KeyboardType = KeyboardType.Text, secret: Boolean = false) {
    OutlinedTextField(value = value, onValueChange = onValue, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = type), visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Blue, unfocusedBorderColor = Color(0xFF29364A), focusedLabelColor = Blue, unfocusedLabelColor = Muted, cursorColor = Blue, focusedTextColor = White, unfocusedTextColor = White))
}

@Composable
private fun Header(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(title, color = White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitle != null) Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun HomeScreen(db: OrbitDatabase, user: User, modifier: Modifier, onPost: () -> Unit) {
    var showComposer by remember { mutableStateOf(false) }
    var body by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedImage by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val posts = remember(reload) { db.getPosts() }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) runCatching {
            val target = File(context.filesDir, "post_${System.currentTimeMillis()}.img")
            context.contentResolver.openInputStream(uri).use { input -> requireNotNull(input) { "تعذر فتح الصورة" }.copyTo(target.outputStream()) }
            selectedImage = target.absolutePath
        }.onFailure { message = it.message ?: "تعذر اختيار الصورة" }
    }
    Column(modifier.fillMaxSize()) {
        Header("ORBIT", "مساحتك الرقمية تبدأ من هنا")
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("أهلاً، ${user.displayName}", fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("شنو جديد اليوم؟", color = Muted, fontSize = 12.sp) }
            Button(onClick = { showComposer = true }, colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("منشور") }
        }
        Spacer(Modifier.height(14.dp))
        if (showComposer) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("خبر أو منشور جديد", fontWeight = FontWeight.Bold)
                    OutlinedTextField(body, { body = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("شارك خبراً أو فكرة...") }, minLines = 3, maxLines = 5)
                    selectedImage?.let { path ->
                        val bitmap = remember(path) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
                        bitmap?.let { Image(it, contentDescription = "الصورة المرفقة", modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) }
                        TextButton(onClick = { File(path).delete(); selectedImage = null }) { Text("إزالة الصورة", color = Color(0xFFFF8585)) }
                    }
                    TextButton(onClick = { imagePicker.launch("image/*") }) { Text("＋ إرفاق صورة", color = Blue) }
                    if (message.isNotBlank()) Text(message, color = Color(0xFFFF7474), fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { runCatching { db.createPost(user.id, body, selectedImage); body = ""; selectedImage = null; message = ""; showComposer = false; reload++; onPost() }.onFailure { message = it.message ?: "تعذر نشر المحتوى" } }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("نشر") }
                        TextButton(onClick = { showComposer = false; message = "" }) { Text("إلغاء", color = Muted) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (posts.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✦", color = Blue, fontSize = 42.sp)
                    Text("بداية مجتمعك", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("ماكو منشورات لحد الآن. شارك أول خبر أو صورة!", color = Muted, fontSize = 12.sp)
                    Button(onClick = { showComposer = true }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("أنشئ أول منشور") }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(posts, key = { it.id }) { post -> PostCard(post) }
            }
        }
    }
}

@Composable
private fun PostCard(post: Post) {
    val bitmap = remember(post.imagePath) { post.imagePath?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).background(Blue.copy(alpha = .18f), CircleShape), contentAlignment = Alignment.Center) { Text(post.username.take(1).uppercase(), color = Blue, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(10.dp))
                Column { Text(post.username, fontWeight = FontWeight.Bold); Text(SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale.getDefault()).format(Date(post.createdAt)), color = Muted, fontSize = 10.sp) }
            }
            if (post.body.isNotBlank()) Text(post.body, color = White, fontSize = 14.sp, lineHeight = 22.sp)
            bitmap?.let { Image(it, contentDescription = "صورة المنشور", modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) }
            Divider(color = Color(0xFF263246))
            Text("ORBIT COMMUNITY", color = Blue, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ExploreScreen(db: OrbitDatabase, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    val communities = remember { db.getCommunities() }
    Column(modifier.fillMaxSize()) {
        Header("استكشف", "اكتشف مجتمعات واهتمامات جديدة")
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), placeholder = { Text("ابحث عن مجتمع...") }, singleLine = true)
        Spacer(Modifier.height(14.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(communities.filter { it.name.contains(query, true) || it.description.contains(query, true) }) { CommunityCard(it) }
        }
    }
}

@Composable
private fun CommunitiesScreen(db: OrbitDatabase, userId: Long, modifier: Modifier) {
    var refresh by remember { mutableIntStateOf(0) }
    val communities = remember(refresh) { db.getCommunities(userId) }
    Column(modifier.fillMaxSize()) {
        Header("المجتمعات", "مساحات تجمع الناس حول اهتماماتهم")
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(communities) { community -> CommunityCard(community, onJoin = { db.joinCommunity(community.id, userId); refresh++ }) }
        }
    }
}

@Composable
private fun CommunityCard(community: Community, onJoin: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Blue.copy(alpha = .35f), Color(0xFF182B49))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Groups, null, tint = Blue, modifier = Modifier.size(25.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(community.name, fontWeight = FontWeight.Bold)
                Text(community.description, color = Muted, fontSize = 11.sp)
                Text("${community.memberCount} عضو", color = Blue, fontSize = 10.sp)
                if (onJoin != null) TextButton(onClick = onJoin, enabled = !community.isMember) { Text(if (community.isMember) "منضم" else "انضمام", color = Blue) }
            }
            Text("مجتمع", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProfileScreen(db: OrbitDatabase, user: User, modifier: Modifier, onLogout: () -> Unit, onSaved: () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }
    var currentUser by remember(user.id) { mutableStateOf(db.getUser(user.id) ?: user) }
    var refreshPosts by remember { mutableIntStateOf(0) }
    val myPosts = remember(user.id, refreshPosts) { db.getPosts(user.id) }
    if (showSettings) {
        SettingsScreen(db = db, user = currentUser, modifier = modifier, onBack = { currentUser = db.getUser(user.id) ?: currentUser; showSettings = false }, onLogout = onLogout, onProfileSaved = { currentUser = it; onSaved() })
        return
    }
    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showSettings = true }) { Text("الإعدادات", color = Blue, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text("حسابي", color = White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text("ملفك ومنشوراتك", color = Muted, fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(68.dp).background(Blue.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) { Text(currentUser.username.take(1).uppercase(), color = Blue, fontSize = 29.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text(currentUser.displayName, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("@${currentUser.username}", color = Blue, fontSize = 13.sp)
                    if (currentUser.bio.isNotBlank()) Text(currentUser.bio, color = Muted, fontSize = 12.sp)
                }
            }
            Text("منشوراتي  ·  ${myPosts.size}", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        if (myPosts.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Blue, modifier = Modifier.size(42.dp))
                    Text("ما نشرت أي شيء لحد الآن", color = White, fontWeight = FontWeight.Bold)
                    Text("لما تنشر خبر أو صورة، راح تظهر هنا.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(myPosts, key = { it.id }) { PostCard(it) }
            }
        }
    }
}

@Composable
private fun FriendsScreen(db: OrbitDatabase, user: User, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Friend?>(null) }
    val results = remember(query, refresh) { if (query.isBlank()) emptyList() else db.searchUsers(query, user.id) }
    val friends = remember(refresh) { db.getFriends(user.id) }
    val incoming = remember(refresh) { db.getIncomingRequests(user.id) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Header("الأصدقاء", "ابحث عن الأشخاص وتواصل مع أصدقائك")
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("ابحث بالاسم أو @username") })
        if (results.isNotEmpty()) {
            Text("نتائج البحث", color = Blue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            results.forEach { person ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(person.displayName); Text("@${person.username}", color = Muted, fontSize = 11.sp) }
                    TextButton(onClick = { db.sendFriendRequest(user.id, person.id).onSuccess { refresh++ } }) { Text("إضافة") }
                }
            }
        }
        if (incoming.isNotEmpty()) {
            Text("طلبات الصداقة", color = Blue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            incoming.forEach { person ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("@${person.username}", Modifier.weight(1f))
                    TextButton(onClick = { db.acceptFriend(user.id, person.id); refresh++ }) { Text("قبول") }
                }
            }
        }
        Text("أصدقائي (${friends.size})", color = Blue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        if (friends.isEmpty()) Text("ما عندك أصدقاء بعد. ابحث عن مستخدم لإرسال طلب صداقة.", color = Muted, fontSize = 12.sp)
        LazyColumn { items(friends, key = { it.id }) { person ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { selected = person }, colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(person.displayName, fontWeight = FontWeight.Bold); Text("@${person.username}", color = Muted, fontSize = 11.sp) }
                    Text("مراسلة", color = Blue)
                }
            }
        } }
    }
    selected?.let { person -> ChatDialog(db, user, person, onDismiss = { selected = null }) }
}

@Composable
private fun ChatDialog(db: OrbitDatabase, user: User, friend: Friend, onDismiss: () -> Unit) {
    var body by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    val messages = remember(refresh) { db.getMessages(user.id, friend.id) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("محادثة مع @${friend.username}") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyColumn(Modifier.heightIn(max = 280.dp)) { items(messages, key = { it.id }) { msg ->
                Text(if (msg.senderId == user.id) "أنت: ${msg.body}" else "${friend.displayName}: ${msg.body}", color = if (msg.senderId == user.id) Blue else White, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            } }
            OutlinedTextField(body, { body = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("اكتب رسالة...") })
        } }, confirmButton = { TextButton(onClick = { db.sendMessage(user.id, friend.id, body).onSuccess { body = ""; refresh++ } }) { Text("إرسال") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }, containerColor = Panel)
}

@Composable
private fun SettingsScreen(db: OrbitDatabase, user: User, modifier: Modifier, onBack: () -> Unit, onLogout: () -> Unit, onProfileSaved: (User) -> Unit) {
    val userId = user.id
    val context = LocalContext.current
    val prefs = remember(userId) { context.getSharedPreferences("orbit_settings_$userId", android.content.Context.MODE_PRIVATE) }
    var privateProfile by remember { mutableStateOf(prefs.getBoolean("private_profile", false)) }
    var showOnline by remember { mutableStateOf(prefs.getBoolean("show_online", false)) }
    var allowMessages by remember { mutableStateOf(prefs.getBoolean("allow_messages", true)) }
    var pushNotifications by remember { mutableStateOf(prefs.getBoolean("push_notifications", true)) }
    var communityNotifications by remember { mutableStateOf(prefs.getBoolean("community_notifications", true)) }
    var emailNotifications by remember { mutableStateOf(prefs.getBoolean("email_notifications", false)) }
    var confirmLogout by remember { mutableStateOf(false) }
    var displayName by remember(user.id) { mutableStateOf(user.displayName) }
    var username by remember(user.id) { mutableStateOf(user.username) }
    var bio by remember(user.id) { mutableStateOf(user.bio) }
    var profileMessage by remember { mutableStateOf("") }

    fun save(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع", color = Blue) }
            Column(Modifier.weight(1f)) {
                Text("الإعدادات", color = White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("تحكم بحسابك وتجربتك في ORBIT", color = Muted, fontSize = 11.sp)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SettingsSectionTitle("الملف الشخصي") }
            item { SettingsInfo("الاسم الظاهر", "يظهر للناس في ملفك الشخصي.") }
            item { OrbitField(displayName, { displayName = it }, "الاسم الظاهر") }
            item { OrbitField(username, { username = it }, "اسم المستخدم") }
            item { OutlinedTextField(value = bio, onValueChange = { bio = it }, modifier = Modifier.fillMaxWidth(), label = { Text("نبذة عني") }, minLines = 3, maxLines = 4) }
            item { Button(onClick = { db.updateProfile(user.id, displayName, username, bio).onSuccess { profileMessage = "تم حفظ الملف الشخصي"; onProfileSaved(it) }.onFailure { profileMessage = it.message ?: "تعذر الحفظ" } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("حفظ الملف الشخصي") } }
            if (profileMessage.isNotBlank()) item { Text(profileMessage, color = Blue, fontSize = 12.sp) }
            item { SettingsSectionTitle("الخصوصية") }
            item { SettingsSwitch("الحساب الخاص", "اجعل ملفك ومنشوراتك مرئية للمسموح لهم فقط (سيُطبق بالكامل عند تفعيل الخادم)", privateProfile) { privateProfile = it; save("private_profile", it) } }
            item { SettingsSwitch("إظهار حالة الاتصال", "إخفاء حالة نشاطك عن الآخرين افتراضياً", showOnline) { showOnline = it; save("show_online", it) } }
            item { SettingsSwitch("السماح بالرسائل", "إعداد محفوظ محلياً؛ تطبيقه على المراسلات بين الأجهزة يحتاج خادماً مشتركاً", allowMessages) { allowMessages = it; save("allow_messages", it) } }
            item { SettingsSectionTitle("الإشعارات") }
            item { SettingsSwitch("الإشعارات", "تشغيل أو إيقاف إشعارات التطبيق", pushNotifications) { pushNotifications = it; save("push_notifications", it) } }
            item { SettingsSwitch("نشاط المجتمعات", "إشعارات المجتمعات التي تتابعها", communityNotifications) { communityNotifications = it; save("community_notifications", it) } }
            item { SettingsSwitch("إشعارات البريد", "إشعارات عبر البريد الإلكتروني (غير مفعلة في النسخة المحلية)", emailNotifications) { emailNotifications = it; save("email_notifications", it) } }
            item { SettingsSectionTitle("الحساب والأمان") }
            item { SettingsInfo("البريد الإلكتروني", "${user.email} — خاص ولا يظهر في الملف الشخصي العام.") }
            item { SettingsInfo("كلمة المرور", "يتم حفظ تجزئة كلمة المرور محلياً. تغييرها واستعادة الحساب تحتاج خادماً آمناً.") }
            item {
                OutlinedButton(onClick = { confirmLogout = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("تسجيل الخروج", color = Color(0xFFFF8585))
                }
            }
            item { SettingsSectionTitle("حول ORBIT") }
            item { SettingsInfo("ORBIT", "منصة المجتمعات الرقمية — نسخة أولية محلية.") }
        }
    }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("تسجيل الخروج؟") },
            text = { Text("راح تحتاج تسجل الدخول مرة ثانية حتى تستخدم حسابك على هذا الجهاز.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; onLogout() }) { Text("تسجيل الخروج", color = Color(0xFFFF8585)) } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("إلغاء") } },
            containerColor = Panel,
            titleContentColor = White,
            textContentColor = Muted
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(title, color = Blue, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
}

@Composable
private fun SettingsSwitch(title: String, description: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = White, fontWeight = FontWeight.SemiBold)
                Text(description, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = White, checkedTrackColor = Blue))
        }
    }
}

@Composable
private fun SettingsInfo(title: String, description: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = White, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}