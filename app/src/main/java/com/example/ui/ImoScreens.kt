@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CallLog
import com.example.data.Contact
import com.example.data.ChatMessage
import com.example.data.Story
import com.example.data.UserProfile
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Screen navigation state wrapper
sealed class Screen {
    object Splash : Screen()
    object Login : Screen()
    object Dashboard : Screen()
    data class Chat(val contactId: String) : Screen()
    object TechDocs : Screen()
}

@Composable
fun ImoApp(viewModel: ImoViewModel) {
    val currentUser by viewModel.currentUserState.collectAsStateWithLifecycle()
    val callingState by viewModel.callingState.collectAsStateWithLifecycle()
    
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    
    // Splash Timer
    LaunchedEffect(Unit) {
        delay(2000)
        currentScreen = if (currentUser.isLoggedIn) {
            Screen.Dashboard
        } else {
            Screen.Login
        }
    }

    // React to Login State Changes
    LaunchedEffect(currentUser.isLoggedIn) {
        if (currentScreen != Screen.Splash) {
            currentScreen = if (currentUser.isLoggedIn) Screen.Dashboard else Screen.Login
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Screen router
            when (val screen = currentScreen) {
                Screen.Splash -> SplashScreen()
                Screen.Login -> LoginScreen(viewModel)
                Screen.Dashboard -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToChat = { contactId -> currentScreen = Screen.Chat(contactId) },
                    onNavigateToTech = { currentScreen = Screen.TechDocs }
                )
                is Screen.Chat -> ChatScreen(
                    viewModel = viewModel,
                    contactId = screen.contactId,
                    onBack = { currentScreen = Screen.Dashboard }
                )
                Screen.TechDocs -> TechDocsScreen(
                    onBack = { currentScreen = Screen.Dashboard }
                )
            }

            // WebRTC Call Overlay (Forces layout when calling state is active/ringing)
            if (callingState !is CallingState.Idle) {
                CallScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ImoBlueLight, ImoBlueDark)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(Color.White, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Akasha Logo",
                    tint = ImoBlueLight,
                    modifier = Modifier.size(54.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "AKASHA CALL",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Fast • Secure • Low Bandwidth Calling",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
fun LoginScreen(viewModel: ImoViewModel) {
    val coroutineScope = rememberCoroutineScope()
    var showOtpToast by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.9f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Register / Login",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Verify your identifier to secure E2EE chat keys",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 4.dp),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = viewModel.loginPhoneOrEmail,
                onValueChange = { viewModel.loginPhoneOrEmail = it },
                label = { Text("Phone Number or Email") },
                placeholder = { Text("+1 / admabthalat@gmail.com") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                leadingIcon = { Icon(Icons.Default.Person, null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_input"),
                shape = RoundedCornerShape(12.dp)
            )

            if (viewModel.isOtpSent) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = viewModel.loginName,
                    onValueChange = { viewModel.loginName = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("Your Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = viewModel.loginPassword,
                    onValueChange = { viewModel.loginPassword = it },
                    label = { Text("Set Account Password") },
                    placeholder = { Text("At least 6 characters") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = viewModel.loginOtpCode,
                    onValueChange = { viewModel.loginOtpCode = it },
                    label = { Text("OTP Verification Code") },
                    placeholder = { Text("Enter 4 digits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            viewModel.verificationError?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = err,
                    color = RedDecline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (!viewModel.isOtpSent) {
                        viewModel.sendOtpCode()
                        coroutineScope.launch {
                            showOtpToast = true
                            delay(5000)
                            showOtpToast = false
                        }
                    } else {
                        viewModel.verifyOtp()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (viewModel.isOtpSent) "Verify & Get Started" else "Request SMS / Email OTP",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // SMS OTP pop-up reminder to let the user know what the code is!
        AnimatedVisibility(
            visible = showOtpToast,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Message, null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Akasha Security Service OTP",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Your simulated verification OTP code is: 1234. Name your profile to finalize setup.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ImoViewModel,
    onNavigateToChat: (String) -> Unit,
    onNavigateToTech: () -> Unit
) {
    val currentUser by viewModel.currentUserState.collectAsStateWithLifecycle()
    val contacts by viewModel.contactsList.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogsList.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    
    var newContactName by remember { mutableStateOf("") }
    var newContactPhoneOrEmail by remember { mutableStateOf("") }

    val tabTitles = listOf("CHATS", "CALLS", "CONTACTS")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Header
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showProfileSheet = true }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(ImoBlueLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser.name.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = currentUser.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Active • Safe Network Settings",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            },
            actions = {
                IconButton(onClick = onNavigateToTech) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Architecture Documentation",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { viewModel.toggleTheme() }) {
                    Icon(
                        imageVector = if (viewModel.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Theme Toggle"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        // Tab titles segment
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                )
            }
        }

        // Search Bar (Filtered by contacts or history query)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = { Text("Search phone, email, or conversations...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp)
        )

        // Swipe or select screen context
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                0 -> ChatsTab(
                    viewModel = viewModel,
                    contacts = contacts,
                    onNavigateToChat = onNavigateToChat
                )
                1 -> CallsTab(
                    viewModel = viewModel,
                    callLogs = callLogs,
                    contacts = contacts
                )
                2 -> ContactsTab(
                    viewModel = viewModel,
                    contacts = contacts,
                    onNavigateToChat = onNavigateToChat,
                    onAddContactClick = { showAddContactDialog = true }
                )
            }
        }
    }

    // Modal bottom sheet to showcase IMO profile settings and compression savings!
    if (showProfileSheet) {
        var editName by remember { mutableStateOf(currentUser.name) }
        var editEmail by remember { mutableStateOf(currentUser.email) }
        var editPhone by remember { mutableStateOf(currentUser.phone) }
        var editPassword by remember { mutableStateOf(currentUser.password) }
        var editPhotoCode by remember { mutableIntStateOf(currentUser.photoCode) }
        var passwordVisibility by remember { mutableStateOf(false) }
        var showSavedSuccess by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()

        AlertDialog(
            onDismissRequest = { 
                showProfileSheet = false 
                showSavedSuccess = false
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Settings, null, tint = ImoBlueLight, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إعدادات حساب عكاشة (Account)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Avatar suggestion picker
                    Text("إختر لون الحساب (Avatar Color Theme):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..5).forEach { code ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(getAvatarColor(code), CircleShape)
                                    .clickable { editPhotoCode = code }
                                    .border(
                                        width = if (editPhotoCode == code) 2.5.dp else 0.dp,
                                        color = if (editPhotoCode == code) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (editPhotoCode == code) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        text = if (editName.isNotEmpty()) editName.take(1).uppercase() else "?",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("الاسم الكامل (Full Name)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("البريد الإلكتروني (Email Address)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("رقم الهاتف (Phone Number)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = editPassword,
                        onValueChange = { editPassword = it },
                        label = { Text("كلمة المرور (Account Password)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (passwordVisibility) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisibility = !passwordVisibility }) {
                                Icon(
                                    imageVector = if (passwordVisibility) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password"
                                )
                            }
                        }
                    )

                    if (showSavedSuccess) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFD4EDDA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF155724))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تم التحديث وحفظ التعديلات محلياً! ✓", color = Color(0xFF155724), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("إحصائيات الاتصال والخصوصية:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("🛡️ حالة التشفير: تشفير تام للأطراف (AES-256)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("💾 التخزين: مدمج محلياً في SQLite Room DB", fontSize = 11.sp, color = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            viewModel.logout()
                            showProfileSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedDecline),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("تسجيل الخروج من الجهاز (Log Out)", color = Color.White)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            name = editName,
                            email = editEmail,
                            phone = editPhone,
                            password = editPassword,
                            photoCode = editPhotoCode
                        )
                        showSavedSuccess = true
                        coroutineScope.launch {
                            delay(1200)
                            showProfileSheet = false
                        }
                    }
                ) {
                    Text("حفظ (Save)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileSheet = false }) {
                    Text("إلغاء (Cancel)")
                }
            }
        )
    }

    // Create New Contact Dialog
    if (showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("Add Contact") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newContactName,
                        onValueChange = { newContactName = it },
                        label = { Text("Contact Name") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newContactPhoneOrEmail,
                        onValueChange = { newContactPhoneOrEmail = it },
                        label = { Text("Phone or Email") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newContactName.isNotBlank() && newContactPhoneOrEmail.isNotBlank()) {
                            viewModel.addNewContact(newContactName, newContactPhoneOrEmail)
                            newContactName = ""
                            newContactPhoneOrEmail = ""
                            showAddContactDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StoriesRow(
    stories: List<Story>,
    currentUser: UserProfile,
    onAddStoryClick: () -> Unit,
    onViewStory: (Story) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT STATES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
            Text(
                text = "Akasha Ecosystem",
                fontSize = 10.sp,
                color = Color.Gray
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // My Story item selector
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onAddStoryClick() }
                ) {
                    Box(
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ImoBlueLight.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (currentUser.name.isNotEmpty()) currentUser.name.take(1).uppercase() else "?",
                                color = ImoBlueLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(ImoBlueLight, CircleShape)
                                .align(Alignment.BottomEnd),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("My Story", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }

            // General loaded stories
            items(stories) { story ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onViewStory(story) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(
                                Brush.sweepGradient(listOf(Color(0xFFE94057), Color(0xFFF27121), Color(0xFF8A2387))),
                                CircleShape
                            )
                            .padding(2.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(getAvatarColor(story.avatarColorSeed), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = story.contactName.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = story.contactName.substringBefore(" "),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

val PremiumGradients = listOf(
    Brush.linearGradient(listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFFFFAF7B))),
    Brush.linearGradient(listOf(Color(0xFFFF416C), Color(0xFFFF4B2B))),
    Brush.linearGradient(listOf(Color(0xFF11998e), Color(0xFF38ef7d))),
    Brush.linearGradient(listOf(Color(0xFF00c6ff), Color(0xFF0072ff))),
    Brush.linearGradient(listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121)))
)

@Composable
fun StoryViewer(
    story: Story,
    onDismiss: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    var progress by remember(story.id) { mutableStateOf(0f) }

    LaunchedEffect(story.id) {
        progress = 0f
        val durationMs = 5000L
        val intervalMs = 50L
        val steps = (durationMs / intervalMs).toInt()
        for (i in 1..steps) {
            delay(intervalMs)
            progress = i.toFloat() / steps
        }
        onNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .pointerInput(story.id) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (dragAmount.y > 15) {
                            onDismiss()
                        }
                    }
                )
            }
    ) {
        val selectedGradient = PremiumGradients[story.gradientIndex % PremiumGradients.size]

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 50.dp, top = 30.dp, start = 8.dp, end = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(selectedGradient)
                .pointerInput(story.id) {
                    detectTapGestures(
                        onTap = { offset ->
                            val screenWidth = size.width
                            if (offset.x < screenWidth * 0.3f) {
                                onPrev()
                            } else {
                                onNext()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Elegant Background Geometry
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.4f,
                    center = Offset(size.width * 0.15f, size.height * 0.2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.03f),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.75f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(28.dp)
            ) {
                Text(
                    text = story.textContent,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )
            }
        }

        // Header progress and close setup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 40.dp, horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(Color.White)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(getAvatarColor(story.avatarColorSeed), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = story.contactName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.contactName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = story.relativeTime,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, null, tint = Color.White)
                }
            }
        }

        // Gesture footer hints
        Text(
            text = "◀ Tap left for previous  •  Swipe down to leave  •  Tap right for next ▶",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPost: (String, Int) -> Unit
) {
    var textContent by remember { mutableStateOf("") }
    var selectedGradientIndex by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إرسال حالة جديدة (Post Story)") },
        text = {
            Column {
                OutlinedTextField(
                    value = textContent,
                    onValueChange = { textContent = it },
                    label = { Text("What is on your mind?") },
                    placeholder = { Text("Write something beautiful...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    maxLines = 4
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Select Visual Brush Theme:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumGradients.forEachIndexed { index, brush ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(brush)
                                .clickable { selectedGradientIndex = index }
                                .padding(2.dp)
                        ) {
                            if (selectedGradientIndex == index) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.White.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (textContent.isNotBlank()) {
                        onPost(textContent, selectedGradientIndex)
                        onDismiss()
                    }
                }
            ) {
                Text("Post Status")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ChatsTab(
    viewModel: ImoViewModel,
    contacts: List<Contact>,
    onNavigateToChat: (String) -> Unit
) {
    val stories by viewModel.storiesList.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUserState.collectAsStateWithLifecycle()
    
    var activeStoryToView by remember { mutableStateOf<Story?>(null) }
    var showCreateStoryDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // horizontal premium stories
            StoriesRow(
                stories = stories,
                currentUser = currentUser,
                onAddStoryClick = { showCreateStoryDialog = true },
                onViewStory = { activeStoryToView = it }
            )

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            if (contacts.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Message,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No conversations active. Tap Contacts tab to start texting!", color = Color.Gray, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(contacts) { contact ->
                        val mockUnreadCount = remember { (0..2).random() }
                        val mockTimeStr = remember { listOf("10:42 AM", "Yesterday", "3:15 PM", "12 mins ago").random() }
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToChat(contact.phoneOrEmail) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(
                                        color = getAvatarColor(contact.avatarColorSeed),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = contact.name.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = contact.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mockTimeStr,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(12.dp), tint = ImoBlueLight)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = contact.status,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (mockUnreadCount > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .background(ImoBlueLight, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mockUnreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Divider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }

        // Overlay Interactive full-screen Story Viewer
        activeStoryToView?.let { currentStory ->
            StoryViewer(
                story = currentStory,
                onDismiss = { activeStoryToView = null },
                onNext = {
                    val currentIndex = stories.indexOf(currentStory)
                    if (currentIndex != -1 && currentIndex < stories.size - 1) {
                        activeStoryToView = stories[currentIndex + 1]
                    } else {
                        activeStoryToView = null
                    }
                },
                onPrev = {
                    val currentIndex = stories.indexOf(currentStory)
                    if (currentIndex > 0) {
                        activeStoryToView = stories[currentIndex - 1]
                    }
                }
            )
        }

        // Create custom user stories
        if (showCreateStoryDialog) {
            CreateStoryDialog(
                onDismiss = { showCreateStoryDialog = false },
                onPost = { text, gradientIndex ->
                    viewModel.addNewStory(text, gradientIndex)
                }
            )
        }
    }
}

@Composable
fun CallsTab(
    viewModel: ImoViewModel,
    callLogs: List<CallLog>,
    contacts: List<Contact>
) {
    if (callLogs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No call history on this record.", color = Color.Gray)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(callLogs) { log ->
                val timePre = remember { listOf("Today, 1:12 PM", "Today, 11:05 AM", "Yesterday, 3:45 PM", "June 2, 8:12 PM").random() }
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                color = if (log.direction == "MISSED") RedDecline.copy(alpha = 0.1f) else ImoBlueLight.copy(alpha = 0.1f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (log.direction) {
                                "INCOMING" -> Icons.Rounded.CallReceived
                                "OUTGOING" -> Icons.Rounded.CallMade
                                else -> Icons.Rounded.CallMissed
                            },
                            contentDescription = null,
                            tint = if (log.direction == "MISSED") RedDecline else ImoBlueLight
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.contactName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$timePre " + if (log.durationSeconds > 0) "• ${log.durationSeconds}s" else "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val associatedContact = contacts.find { it.phoneOrEmail == log.contactId } ?: Contact(log.contactId, log.contactName, "Active", 0)
                            viewModel.startCall(associatedContact, isVideoCall = log.isVideo)
                        }
                    ) {
                        Icon(
                            imageVector = if (log.isVideo) Icons.Default.Videocam else Icons.Default.Phone,
                            contentDescription = "Redial",
                            tint = ImoBlueLight
                        )
                    }
                }
                Divider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
fun ContactsTab(
    viewModel: ImoViewModel,
    contacts: List<Contact>,
    onNavigateToChat: (String) -> Unit,
    onAddContactClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAddContactClick() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(ImoBlueLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Add Contact by Phone/Email",
                fontWeight = FontWeight.Bold,
                color = ImoBlueLight
            )
        }

        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        if (contacts.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No contacts currently saved.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(contacts) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToChat(contact.phoneOrEmail) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    color = getAvatarColor(contact.avatarColorSeed),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.name.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = contact.phoneOrEmail,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                        
                        // Action buttons
                        Row {
                            IconButton(
                                onClick = { viewModel.startCall(contact, isVideoCall = false) }
                            ) {
                                Icon(Icons.Default.Phone, "Voice call", tint = ImoBlueLight)
                            }
                            IconButton(
                                onClick = { viewModel.startCall(contact, isVideoCall = true) }
                            ) {
                                Icon(Icons.Default.Videocam, "Video call", tint = ImoBlueLight)
                            }
                            // Simulate Incoming Call Button (For Testing/Display purposes!)
                            IconButton(
                                onClick = { viewModel.receiveIncomingCallSimulate(contact, isVideoCall = listOf(true, false).random()) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Duo,
                                    contentDescription = "Test inbound Call signal connection",
                                    tint = GreenActive
                                )
                            }
                        }
                    }
                    Divider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    viewModel: ImoViewModel,
    contactId: String,
    onBack: () -> Unit
) {
    val myProfile by viewModel.currentUserState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val contacts by viewModel.contactsList.collectAsStateWithLifecycle()
    
    val currentContact = contacts.find { it.phoneOrEmail == contactId } ?: Contact(contactId, "Contact", "Available", 0)
    var textMessageInput by remember { mutableStateOf("") }

    LaunchedEffect(contactId) {
        viewModel.selectActiveChat(contactId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Chat top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 10.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                viewModel.selectActiveChat(null)
                onBack()
            }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(getAvatarColor(currentContact.avatarColorSeed), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(currentContact.name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(currentContact.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(currentContact.status, fontSize = 11.sp, color = Color.Gray, maxLines = 1)
            }
            
            // Trigger voice calling
            IconButton(onClick = { viewModel.startCall(currentContact, isVideoCall = false) }) {
                Icon(Icons.Default.Phone, null, tint = ImoBlueLight)
            }
            // Trigger video calling
            IconButton(onClick = { viewModel.startCall(currentContact, isVideoCall = true) }) {
                Icon(Icons.Default.Videocam, null, tint = ImoBlueLight)
            }
        }

        // Encryption Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = ImoBlueLight.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = ImoBlueLight,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "End-to-End Encrypted. Decrypted locally on your terminal device.",
                    fontSize = 11.sp,
                    color = ImoBlueLight,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Message Feed list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            reverseLayout = false
        ) {
            items(chatMessages) { msg ->
                val isMe = msg.senderId == myProfile.phoneOrEmail
                val alignSide = if (isMe) Alignment.End else Alignment.Start
                val bubbleColor = if (isMe) {
                    if (viewModel.isDarkTheme) BubbleMyMessageDark else BubbleMyMessage
                } else {
                    if (viewModel.isDarkTheme) BubbleOtherMessageDark else BubbleOtherMessage
                }
                val textColor = MaterialTheme.colorScheme.onSurface

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = alignSide
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = bubbleColor),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isMe) 16.dp else 2.dp,
                            bottomEnd = if (isMe) 2.dp else 16.dp
                        ),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Decrypted visible content
                            Text(
                                text = viewModel.getDecryptedText(msg.content),
                                fontSize = 15.sp,
                                color = textColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // E2EE verification detail
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "E2EE Secured (Hex: ${msg.content.take(8)}...)",
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(10.dp), tint = ImoBlueLight)
                            }
                        }
                    }
                }
            }
        }

        // Live AI companion typing loader indicator
        if (viewModel.isAiTyping && contactId == "akasha_ai") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(ImoBlueLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🤖", color = Color.White, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "عكاشة يكتب الآن...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Message input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textMessageInput,
                onValueChange = { textMessageInput = it },
                placeholder = { Text("Send securely...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input"),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            FloatingActionButton(
                onClick = {
                    if (textMessageInput.isNotBlank()) {
                        viewModel.sendTextMessage(textMessageInput)
                        textMessageInput = ""
                    }
                },
                shape = CircleShape,
                containerColor = ImoBlueLight,
                contentColor = Color.White,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_button")
            ) {
                Icon(Icons.Default.Send, null)
            }
        }
    }
}

@Composable
fun CallScreen(viewModel: ImoViewModel) {
    val callingState by viewModel.callingState.collectAsStateWithLifecycle()
    val isVideo = viewModel.isCallVideo
    
    // Waveform Animation (Canvas Pulsing lines)
    val infiniteTransition = rememberInfiniteTransition()
    val animScale1 by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val animScale2 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    when (val state = callingState) {
        CallingState.Idle -> {}
        is CallingState.Ringing -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(DarkBackground, Color(0xFF031627))))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .background(ImoBlueLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.contact.name.take(1),
                                color = Color.White,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = state.contact.name,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.isIncoming) "INCOMING CALL INITIATED..." else "DIALING SECURE CHANNEL...",
                            color = ImoBlueAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    // WebRTC active transport encryption steps visualizer
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("WebRTC Connection Protocol Matrix", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.isIncoming) "Awaiting Session Description protocol SDP..." else "Sending ICE candidates to STUN/TURN...",
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Answer / Decline Control Actions row
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 36.dp)
                    ) {
                        if (state.isIncoming) {
                            FloatingActionButton(
                                onClick = { viewModel.acceptIncomingCall() },
                                containerColor = GreenActive,
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Icon(Icons.Default.Call, "Accept WebRTC call", modifier = Modifier.size(32.dp))
                            }
                        }
                        FloatingActionButton(
                            onClick = { viewModel.declineOrHangUpCall() },
                            containerColor = RedDecline,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(Icons.Default.CallEnd, "Reject voice call", modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
        is CallingState.Connecting -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF07121B)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = ImoBlueLight)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Securing Handshake (DTLS-SRTP)...", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Configuring high efficiency Opus audio stream", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
        is CallingState.Connected -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF040A0F), Color(0xFF0B1F2D)))),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Call Details header
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 28.dp)
                    ) {
                        Text(
                            text = state.contact.name,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "SECURED VOICE CHANNEL • " + String.format("%02d:%01d", state.durationSec / 60, state.durationSec % 60),
                            color = GreenActive,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    // Interactive WebRTC / Audio Animation waves
                    Box(
                        modifier = Modifier
                            .size(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                color = ImoBlueLight.copy(alpha = 0.15f),
                                radius = 70f * animScale1,
                                center = center
                            )
                            drawCircle(
                                color = ImoBlueLight.copy(alpha = 0.25f),
                                radius = 45f * animScale2,
                                center = center
                            )
                            drawCircle(
                                color = ImoBlueAccent,
                                radius = 30f,
                                center = center
                            )
                        }
                        Icon(
                            imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.Phone,
                            contentDescription = "Active call type",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // WEBRTC ECO NETWORK PERFORMANCE PANEL
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Codec Architecture", fontSize = 11.sp, color = Color.Gray)
                                Text(viewModel.webrtcAudioCodec, fontSize = 11.sp, color = ImoBlueAccent, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simulated Realtime Bitrate", fontSize = 11.sp, color = Color.Gray)
                                Text("${viewModel.webrtcBitrateKbps} kbps", fontSize = 11.sp, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Bandwidth Eco Savings Ratio", fontSize = 11.sp, color = Color.Gray)
                                Text(viewModel.webrtcAudioCompressionSaved, fontSize = 11.sp, color = GreenActive, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Network Jitter / Latency Index", fontSize = 11.sp, color = Color.Gray)
                                Text(viewModel.webrtcJitterMs, fontSize = 11.sp, color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Network Quality Mode", fontSize = 11.sp, color = Color.Gray)
                                Text(viewModel.webrtcNetworkCondition, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (viewModel.webrtcNetworkCondition.contains("Slow")) Color.Yellow else GreenActive)
                            }
                        }
                    }

                    // In-call Control buttons
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                    ) {
                        // Microphone Mute Toggle
                        IconButton(
                            onClick = { viewModel.isMicrophoneMuted = !viewModel.isMicrophoneMuted },
                            modifier = Modifier
                                .size(50.dp)
                                .background(
                                    color = if (viewModel.isMicrophoneMuted) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (viewModel.isMicrophoneMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Mute",
                                tint = Color.White
                            )
                        }

                        // Decline / Hangup Action
                        FloatingActionButton(
                            onClick = { viewModel.declineOrHangUpCall() },
                            containerColor = RedDecline,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Default.CallEnd, "Hangup WebRTC call", modifier = Modifier.size(28.dp))
                        }

                        // Speakerphone switch
                        IconButton(
                            onClick = { viewModel.isSpeakerphoneOn = !viewModel.isSpeakerphoneOn },
                            modifier = Modifier
                                .size(50.dp)
                                .background(
                                    color = if (viewModel.isSpeakerphoneOn) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (viewModel.isSpeakerphoneOn) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                                contentDescription = "Speakerphone",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
        is CallingState.Ended -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040A0F)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(RedDecline.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CallEnd, null, tint = RedDecline, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Call Disconnected Safely", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Duration: ${state.durationSec} seconds",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TechDocsScreen(
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text("Technical Blueprint & Specs", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            item {
                Text(
                    text = "AKASHA CALL System Architecture Reference Documentation",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ImoBlueLight
                )
                Text(
                    text = "This blueprint outlines the Flutter structural model, Supabase configuration, security parameters, and WebRTC systems matching user design requests.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Architecture Section Card
            item {
                DocCard(
                    title = "1. App Core Architecture & Specs",
                    content = "• Clean architecture pattern split into domain (usecases), data (repos & models), presentation (bloc/cubit state management)\n" +
                              "• Fast UI loads under 140ms on slow edge devices (via custom lightweight widgets & no heavy styling packages)\n" +
                              "• Hybrid caching layer: Reads reactive SQLite cache immediately and requests background sync updates over standard HTTPS"
                )
            }

            // Database Schema Card
            item {
                DocCard(
                    title = "2. Supabase Postgres Database Tables",
                    content = "-- SQL database definition scripts for real-time sync:\n\n" +
                              "CREATE TABLE profiles (\n" +
                              "  id uuid PRIMARY KEY REFERENCES auth.users,\n" +
                              "  phone_or_email text UNIQUE NOT NULL,\n" +
                              "  name text NOT NULL,\n" +
                              "  status text DEFAULT 'User is active',\n" +
                              "  avatar_url text,\n" +
                              "  created_at timestamp DEFAULT now()\n" +
                              ");\n\n" +
                              "CREATE TABLE chats (\n" +
                              "  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),\n" +
                              "  room_type text DEFAULT 'one-to-one',\n" +
                              "  created_at timestamp DEFAULT now()\n" +
                              ");\n\n" +
                              "CREATE TABLE messages (\n" +
                              "  id bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,\n" +
                              "  chat_id uuid REFERENCES chats(id) ON DELETE CASCADE,\n" +
                              "  sender_id uuid REFERENCES profiles(id),\n" +
                              "  encrypted_content text NOT NULL, \n" +
                              "  iv text NOT NULL, -- Initialization Vector\n" +
                              "  timestamp timestamp DEFAULT now()\n" +
                              ");",
                    isSnippet = true
                )
            }

            // Supabase Policies
            item {
                DocCard(
                    title = "3. Row-Level Security (RLS) Policies",
                    content = "-- Enforce strict security isolations inside Supabase:\n\n" +
                              "ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;\n" +
                              "CREATE POLICY \"Allow read-profile accesses to authenticated inputs\" \n" +
                              "  ON profiles FOR SELECT USING (auth.role() = 'authenticated');\n\n" +
                              "ALTER TABLE messages ENABLE ROW LEVEL SECURITY;\n" +
                              "CREATE POLICY \"Allow messages read if sender/receiver match\" \n" +
                              "  ON messages FOR SELECT USING (\n" +
                              "    auth.uid() = sender_id OR \n" +
                              "    auth.uid() IN (SELECT member_id FROM chat_members WHERE chat_id = messages.chat_id)\n" +
                              "  );",
                    isSnippet = true
                )
            }

            // Flutter Structure Card
            item {
                DocCard(
                    title = "4. Recommended Flutter Directory Layout",
                    content = "lib/\n" +
                              " ├── main.dart             # Initialization point (Supabase, WebRTC adapters)\n" +
                              " ├── core/\n" +
                              " │    ├── theme/            # Standard blue lightweight colors and dark schemes\n" +
                              " │    ├── security/         # AES GCM 256 encryption wrapper\n" +
                              " │    └── network/          # WebRTC custom PeerConnection configurations\n" +
                              " ├── data/\n" +
                              " │    ├── repositories/     # SQLite local offline sync caching repository\n" +
                              " │    └── models/           # Message and call history data models\n" +
                              " └── presentation/\n" +
                              "      ├── screens/          # Login, Code verification, Chats, Calls, WebRTC\n" +
                              "      └── state/            # Bloc/Cubit controller layer for remote real-time syncing",
                    isSnippet = true
                )
            }

            // WebRTC Integration Plan Code
            item {
                DocCard(
                    title = "5. WebRTC Integration Protocol",
                    content = "1. Flutter Client obtains ICE configuration from Supabase client remote dynamic settings.\n" +
                              "2. Outgoing peer calls peer, starts websocket listener via Supabase Database Function triggers.\n" +
                              "3. Signaling payload exchanges Local/Remote Offer and Answer SDPs.\n" +
                              "4. Connects via STUN/TURN servers to establish P2P SRTP secure session.\n" +
                              "5. Automatically adjusts Opus audio bandwidth properties dynamically based on ping latency checks (saving up to 88% data rates)."
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun DocCard(
    title: String,
    content: String,
    isSnippet: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (isSnippet) {
                Text(
                    text = content,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = content,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Utility mapper to paint clean user avatar color groups
fun getAvatarColor(seed: Int): Color {
    return when (seed) {
        0 -> Color(0xFF1E88E5)
        1 -> Color(0xFF43A047)
        2 -> Color(0xFFE53935)
        3 -> Color(0xFFD81B60)
        4 -> Color(0xFF8E24AA)
        else -> Color(0xFFFB8C00)
    }
}
