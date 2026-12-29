package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FamilyMember
import com.example.data.Gender
import com.example.data.RelationType
import com.example.data.ShajaraRepository
import com.example.data.needsEmailVerification
import com.example.data.saveLastEmail
import com.example.data.signOutUser
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.JoinTreeDialog
import com.example.ui.components.ShajaraTab
import com.example.ui.components.ShareInviteSheet
import com.example.ui.components.TreePosterExporter
import com.example.ui.components.shareText
import com.example.ui.screens.AddEditMemberSheet
import com.example.ui.screens.AddNewsSheet
import com.example.ui.screens.AssignWifeChildrenSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.VerifyEmailScreen
import com.example.ui.screens.BulkAddChildrenSheet
import com.example.ui.screens.CreateTreeDialog
import com.example.ui.screens.EditProfileDialog
import com.example.ui.screens.EditTreeDetailsDialog
import com.example.ui.screens.FirstStepsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InviteFamilyScreen
import com.example.ui.screens.MemberDetailSheet
import com.example.ui.screens.MyTreesScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PendingActionsSheet
import com.example.ui.screens.PendingReviewScreen
import com.example.ui.screens.QuickAddRelativeSheet
import com.example.ui.screens.ReassignChildMotherSheet
import com.example.ui.screens.RecentChangesScreen
import com.example.ui.screens.RelationshipFinderScreen
import com.example.ui.screens.SearchMembersSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SiblingsSheet
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TreeMembersScreen
import com.example.ui.screens.TreeOptionsSheet
import com.example.ui.screens.TreeSearchOverlayScreen
import com.example.ui.screens.TreeViewerScreen
import com.example.ui.screens.YourRoleSheet
import com.example.ui.state.BirthOrderSorter
import com.example.ui.state.ShajaraViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.ShajaraTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShajaraRoot()
        }
    }
}

@Composable
private fun ShajaraRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    if (!firebaseReady) {
        ShajaraTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "إعداد السحابة غير مكتمل",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "تم بناء هذه النسخة دون ملف إعدادات السحابة (google-services.json)، لذلك لا يمكن تشغيل تسجيل الدخول أو المزامنة حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "أضف السر GOOGLE_SERVICES_JSON في إعدادات GitHub ثم أعد بناء التطبيق ليعمل بالكامل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        return
    }

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var emailVerifiedTick by remember { mutableStateOf(0) }
    val requiresVerification = remember(user?.uid, user?.isEmailVerified, emailVerifiedTick) {
        needsEmailVerification(user)
    }

    LaunchedEffect(user?.email) {
        val mail = user?.email.orEmpty()
        if (mail.isNotBlank()) saveLastEmail(context, mail)
    }

    if (user == null) {
        ShajaraTheme {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    emailVerifiedTick++
                },
            )
        }
    } else if (requiresVerification) {
        ShajaraTheme {
            VerifyEmailScreen(
                email = user.email.orEmpty(),
                onVerified = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    emailVerifiedTick++
                },
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    } else {
        key(user.uid) {
            ShajaraAuthenticatedApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
            )
        }
    }
}

@Composable
private fun ShajaraAuthenticatedApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: ShajaraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShajaraViewModel(
                    repository = ShajaraRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    initialEmail = userEmail,
                )
            }
        },
    )

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val treesState by vm.treesState.collectAsStateWithLifecycle()
    val activeTree by vm.activeTree.collectAsStateWithLifecycle()
    val membersState by vm.membersState.collectAsStateWithLifecycle()
    val newsState by vm.newsState.collectAsStateWithLifecycle()
    val invites by vm.myInvites.collectAsStateWithLifecycle()
    val treeLayout by vm.treeLayout.collectAsStateWithLifecycle()
    val treeStats by vm.treeStats.collectAsStateWithLifecycle()
    val immediateFamily by vm.immediateFamily.collectAsStateWithLifecycle()
    val layoutMode by vm.layoutMode.collectAsStateWithLifecycle()
    val focusMemberId by vm.focusMemberId.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val currentRole by vm.currentRole.collectAsStateWithLifecycle()
    val collaborators by vm.collaboratorsState.collectAsStateWithLifecycle()
    val changes by vm.changesState.collectAsStateWithLifecycle()
    val mySelfMemberId by vm.mySelfMemberId.collectAsStateWithLifecycle()

    LaunchedEffect(activeTree?.id, mySelfMemberId) {
        if (activeTree != null) {
            vm.ensureCurrentCollaboratorSynced()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Navigation & Modal State
    var selectedTab by remember { mutableStateOf(ShajaraTab.HOME) }
    var viewingTreeCanvas by remember { mutableStateOf(false) }

    var showCreateTreeDialog by remember { mutableStateOf(false) }
    var showJoinTreeDialog by remember { mutableStateOf(false) }
    var showShareInviteSheet by remember { mutableStateOf(false) }
    var showInviteFamilyScreen by remember { mutableStateOf(false) }
    var showTreeMembersScreen by remember { mutableStateOf(false) }
    var showPendingReviewScreen by remember { mutableStateOf(false) }
    var showYourRoleSheet by remember { mutableStateOf(false) }
    var showSiblingsSheet by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddNewsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var showRelationshipFinder by remember { mutableStateOf(false) }
    var showStatsScreen by remember { mutableStateOf(false) }
    var showTreeOptionsSheet by remember { mutableStateOf(false) }
    var showEditTreeDetailsDialog by remember { mutableStateOf(false) }
    var showRecentChangesScreen by remember { mutableStateOf(false) }
    var showFirstStepsSheet by remember { mutableStateOf(false) }
    var showPendingActionsSheet by remember { mutableStateOf(false) }
    var selectedMemberDetail by remember { mutableStateOf<FamilyMember?>(null) }

    var showMemberFormSheet by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var anchorMember by remember { mutableStateOf<FamilyMember?>(null) }
    var initialRelation by remember { mutableStateOf(RelationType.SON) }
    var formFromQuickAddMenu by remember { mutableStateOf(false) }

    var quickAddMenuAnchor by remember { mutableStateOf<FamilyMember?>(null) }
    var bulkAddAnchor by remember { mutableStateOf<FamilyMember?>(null) }
    var assignChildrenPair by remember { mutableStateOf<Pair<FamilyMember, FamilyMember>?>(null) }
    var reassignChildMotherPair by remember { mutableStateOf<Pair<FamilyMember, FamilyMember>?>(null) }

    // Zero-permission SAF Backup Export & Restore launchers
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            val json = vm.buildBackupJson()
            if (json != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    scope.launch { snackbarHostState.showSnackbar("تم حفظ ملف النسخة الاحتياطية بنجاح") }
                } catch (_: Exception) {
                    scope.launch { snackbarHostState.showSnackbar("تعذر حفظ الملف") }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    vm.restoreBackupJson(json) {
                        selectedTab = ShajaraTab.HOME
                    }
                }
            } catch (_: Exception) {
                scope.launch { snackbarHostState.showSnackbar("تعذر فتح ملف النسخة الاحتياطية") }
            }
        }
    }

    val allTrees = (treesState as? UiState.Success)?.data.orEmpty()
    val allMembers = (membersState as? UiState.Success)?.data.orEmpty()
    val allNews = (newsState as? UiState.Success)?.data.orEmpty()
    val currentTree = activeTree

    ShajaraTheme(themeMode = themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showInviteFamilyScreen && currentTree != null) {
                InviteFamilyScreen(
                    tree = currentTree,
                    members = allMembers,
                    collaborators = collaborators,
                    selfMemberId = mySelfMemberId,
                    currentRole = currentRole,
                    isBusy = isBusy,
                    onBack = { showInviteFamilyScreen = false },
                    onCreateTargetedInvite = { role, targetMemberId, targetMemberName, onCodeReady ->
                        vm.createInvite(
                            role = role,
                            maxUses = 1L,
                            targetMemberId = targetMemberId,
                            targetMemberName = targetMemberName,
                            onCreated = onCodeReady,
                        )
                    },
                )
            } else if (showTreeMembersScreen && currentTree != null) {
                TreeMembersScreen(
                    tree = currentTree,
                    currentUserId = currentUserId,
                    members = allMembers,
                    collaborators = collaborators,
                    invites = invites,
                    onBack = { showTreeMembersScreen = false },
                    onOpenInvite = {
                        showTreeMembersScreen = false
                        showInviteFamilyScreen = true
                    },
                    onOpenRecentChanges = {
                        showTreeMembersScreen = false
                        showRecentChangesScreen = true
                    },
                    onFocusMember = { memberId ->
                        showTreeMembersScreen = false
                        vm.requestFocusMember(memberId)
                        viewingTreeCanvas = true
                    },
                    onChangeRole = vm::updateCollaboratorRole,
                    onLinkPosition = vm::linkCollaboratorToMember,
                    onRemoveCollaborator = vm::removeCollaborator,
                    onToggleInvite = vm::toggleInvite,
                )
            } else if (showPendingReviewScreen && currentTree != null) {
                PendingReviewScreen(
                    tree = currentTree,
                    invites = invites,
                    onBack = { showPendingReviewScreen = false },
                    onToggleInvite = vm::toggleInvite,
                )
            } else if (showRecentChangesScreen && currentTree != null) {
                RecentChangesScreen(
                    treeName = currentTree.name,
                    currentUserId = currentUserId,
                    canEdit = currentRole.canEdit,
                    changes = changes,
                    onBack = { showRecentChangesScreen = false },
                    onFocusMember = { memberId ->
                        showRecentChangesScreen = false
                        vm.requestFocusMember(memberId)
                        viewingTreeCanvas = true
                    },
                    onUndo = vm::undoChange,
                )
            } else if (showRelationshipFinder && currentTree != null) {
                RelationshipFinderScreen(
                    members = allMembers,
                    treeName = currentTree.name,
                    initialMemberA = immediateFamily.self,
                    onDismiss = { showRelationshipFinder = false },
                )
            } else if (showStatsScreen && currentTree != null) {
                StatsScreen(
                    tree = currentTree,
                    members = allMembers,
                    selfMemberId = mySelfMemberId ?: immediateFamily.self?.id,
                    onBack = { showStatsScreen = false },
                )
            } else if (showSearchOverlay && currentTree != null) {
                TreeSearchOverlayScreen(
                    members = allMembers,
                    onSelectMember = { member ->
                        showSearchOverlay = false
                        vm.requestFocusMember(member.id)
                        viewingTreeCanvas = true
                    },
                    onOpenRelationshipFinder = {
                        showSearchOverlay = false
                        showRelationshipFinder = true
                    },
                    onDismiss = { showSearchOverlay = false },
                )
            } else if (viewingTreeCanvas && currentTree != null) {
                TreeViewerScreen(
                    tree = currentTree,
                    members = allMembers,
                    layout = treeLayout,
                    layoutMode = layoutMode,
                    currentRole = currentRole,
                    focusMemberId = focusMemberId,
                    selfMemberId = mySelfMemberId ?: immediateFamily.self?.id,
                    onBack = { viewingTreeCanvas = false },
                    onOpenSearch = { showSearchOverlay = true },
                    onOpenStats = { showStatsScreen = true },
                    onOpenOptions = { showTreeOptionsSheet = true },
                    onToggleLayoutMode = vm::toggleLayoutMode,
                    onToggleCollapse = vm::toggleCollapse,
                    onMemberClick = { selectedMemberDetail = it },
                    onAddRelativeClick = { anchor ->
                        if (!currentRole.canEdit) {
                            scope.launch { snackbarHostState.showSnackbar("صلاحيتك «مشاهد» فقط — لا يمكنك الإضافة") }
                        } else if (anchor == null) {
                            editingMember = null
                            anchorMember = null
                            formFromQuickAddMenu = false
                            initialRelation = RelationType.STANDALONE
                            showMemberFormSheet = true
                        } else {
                            quickAddMenuAnchor = anchor
                        }
                    },
                    onFocusConsumed = { vm.requestFocusMember(null) },
                )
            } else {
                when (selectedTab) {
                    ShajaraTab.HOME -> {
                        if (treesState is UiState.Loading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                            }
                        } else {
                            HomeScreen(
                                activeTree = currentTree,
                                profile = userProfile,
                                immediateFamily = immediateFamily,
                                treeStats = treeStats,
                                newsCount = allNews.size + invites.count { it.active && it.treeId == currentTree?.id },
                                currentRole = currentRole,
                                onOpenTree = { if (currentTree != null) viewingTreeCanvas = true },
                                onCreateTree = { showCreateTreeDialog = true },
                                onJoinTree = { showJoinTreeDialog = true },
                                onOpenSearch = { if (currentTree != null) showSearchOverlay = true else showSearchSheet = true },
                                onOpenPendingActions = { showPendingActionsSheet = true },
                                onOpenFirstSteps = { showFirstStepsSheet = true },
                                onOpenShareInvite = { if (currentTree != null) showInviteFamilyScreen = true },
                                onTriggerBackup = { vm.markCloudBackupSynced() },
                                onEditProfile = { showEditProfileDialog = true },
                                onMemberClick = { selectedMemberDetail = it },
                                onQuickAddRelation = { anchor, relation ->
                                    if (!currentRole.canEdit) {
                                        scope.launch { snackbarHostState.showSnackbar("صلاحيتك «مشاهد» فقط — لا يمكنك الإضافة") }
                                    } else {
                                        editingMember = null
                                        anchorMember = anchor
                                        formFromQuickAddMenu = false
                                        initialRelation = relation
                                        showMemberFormSheet = true
                                    }
                                },
                                onOpenSiblings = { showSiblingsSheet = true },
                                onOpenYourRole = { if (currentTree != null) showYourRoleSheet = true },
                            )
                        }
                    }

                    ShajaraTab.NEWS -> NewsScreen(
                        activeTree = currentTree,
                        newsList = allNews,
                        currentUserId = currentUserId,
                        canPost = currentRole.canEdit,
                        isOwner = currentRole.isOwner,
                        onAddNews = { showAddNewsSheet = true },
                        onDeleteNews = vm::deleteNews,
                    )

                    ShajaraTab.TREES -> MyTreesScreen(
                        trees = allTrees,
                        activeTreeId = currentTree?.id,
                        currentUserId = currentUserId,
                        activeLivingCount = treeStats.livingCount,
                        onSelectAndOpenTree = { tree ->
                            vm.selectTree(tree.id)
                            viewingTreeCanvas = true
                        },
                        onOpenStats = { tree ->
                            vm.selectTree(tree.id)
                            showStatsScreen = true
                        },
                        onCreateTree = { showCreateTreeDialog = true },
                        onJoinByCode = { showJoinTreeDialog = true },
                    )

                    ShajaraTab.SETTINGS -> SettingsScreen(
                        profile = userProfile,
                        fallbackName = userDisplayName,
                        fallbackEmail = userEmail,
                        activeTree = currentTree,
                        themeMode = themeMode,
                        onEditProfile = { showEditProfileDialog = true },
                        onOpenMyTrees = { selectedTab = ShajaraTab.TREES },
                        onSyncCloudBackup = { vm.markCloudBackupSynced() },
                        onExportJsonBackup = {
                            if (currentTree != null) {
                                exportBackupLauncher.launch("shajara_${currentTree.name.replace(" ", "_")}.json")
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("أنشئ شجرة أولاً قبل التصدير") }
                            }
                        },
                        onImportJsonBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                        onOpenShareInvite = { if (currentTree != null) showInviteFamilyScreen = true },
                        onCycleThemeMode = vm::cycleThemeMode,
                        onToggleCalendarType = vm::toggleCalendarType,
                        onToggleNotifications = vm::toggleNotifications,
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                    )
                }

                // Floating white pill Bottom Nav Bar
                FloatingBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Snackbar positioned neatly above the floating bottom nav
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (viewingTreeCanvas || showInviteFamilyScreen || showTreeMembersScreen || showPendingReviewScreen || showRecentChangesScreen) 24.dp else 94.dp, start = 16.dp, end = 16.dp),
            )
        }

        // --- DIALOGS & SHEETS ---
        if (showCreateTreeDialog) {
            CreateTreeDialog(
                defaultOwnerName = userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                isBusy = isBusy,
                onCreate = { name, desc, rootName, rootGender ->
                    vm.createTree(name, desc, rootName, rootGender) {
                        showCreateTreeDialog = false
                        selectedTab = ShajaraTab.HOME
                    }
                },
                onDismiss = { showCreateTreeDialog = false },
            )
        }

        if (showJoinTreeDialog) {
            JoinTreeDialog(
                isBusy = isBusy,
                onJoin = { code ->
                    vm.joinByCode(code) {
                        showJoinTreeDialog = false
                        selectedTab = ShajaraTab.HOME
                    }
                },
                onDismiss = { showJoinTreeDialog = false },
            )
        }

        if (showShareInviteSheet && currentTree != null) {
            ShareInviteSheet(
                tree = currentTree,
                invites = invites,
                isOwner = currentTree.ownerId == currentUserId,
                isBusy = isBusy,
                onCreateInvite = { role, maxUses ->
                    vm.createInvite(role = role, maxUses = maxUses, onCreated = {})
                },
                onToggleInvite = vm::toggleInvite,
                onCopyMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { showShareInviteSheet = false },
            )
        }

        if (showEditProfileDialog) {
            EditProfileDialog(
                profile = userProfile,
                fallbackName = userDisplayName,
                isBusy = isBusy,
                onSave = { name, eng, phone, birthDate, birthCity ->
                    vm.updateProfile(name, eng, phone, birthDate, birthCity) {
                        showEditProfileDialog = false
                    }
                },
                onDismiss = { showEditProfileDialog = false },
            )
        }

        if (showAddNewsSheet && currentTree != null) {
            AddNewsSheet(
                treeName = currentTree.name,
                currentRole = currentRole,
                isBusy = isBusy,
                onPost = { cat, title, body, memberName, eventDate, audience, locationUrl, photoBase64 ->
                    vm.postNews(
                        category = cat,
                        title = title,
                        body = body,
                        memberName = memberName,
                        eventDate = eventDate,
                        audience = audience,
                        locationUrl = locationUrl,
                        photoBase64 = photoBase64,
                    ) {
                        showAddNewsSheet = false
                    }
                },
                onDismiss = { showAddNewsSheet = false },
            )
        }

        if (showSearchSheet) {
            SearchMembersSheet(
                members = allMembers,
                onSelectMember = { member ->
                    showSearchSheet = false
                    vm.requestFocusMember(member.id)
                    if (currentTree != null) viewingTreeCanvas = true
                },
                onDismiss = { showSearchSheet = false },
            )
        }

        if (showTreeOptionsSheet && currentTree != null) {
            TreeOptionsSheet(
                tree = currentTree,
                currentUserId = currentUserId,
                activeInvitesCount = invites.count { it.active && it.treeId == currentTree.id },
                onInviteFamily = {
                    showTreeOptionsSheet = false
                    showInviteFamilyScreen = true
                },
                onOpenMembersList = {
                    showTreeOptionsSheet = false
                    showTreeMembersScreen = true
                },
                onOpenPendingInvites = {
                    showTreeOptionsSheet = false
                    showPendingReviewScreen = true
                },
                onOpenYourRole = {
                    showTreeOptionsSheet = false
                    showYourRoleSheet = true
                },
                onExportPoster = {
                    showTreeOptionsSheet = false
                    val ok = TreePosterExporter.exportAndSharePoster(context, currentTree, treeLayout)
                    if (!ok) {
                        shareText(
                            context,
                            "شجرة عائلة «${currentTree.name}» — ${allMembers.size} أفراد، ${treeLayout.generationCount} أجيال.",
                            "مشاركة ملخص الشجرة",
                        )
                        scope.launch { snackbarHostState.showSnackbar("تعذر حفظ صورة الملصق على هذا الجهاز، تم فتح مشاركة النص") }
                    }
                },
                onEditTreeDetails = {
                    showTreeOptionsSheet = false
                    showEditTreeDetailsDialog = true
                },
                onOpenRecentChanges = {
                    showTreeOptionsSheet = false
                    showRecentChangesScreen = true
                },
                onExpandAll = {
                    showTreeOptionsSheet = false
                    vm.expandAllBranches()
                },
                onExportJsonBackup = {
                    showTreeOptionsSheet = false
                    exportBackupLauncher.launch("shajara_${currentTree.name.replace(" ", "_")}.json")
                },
                onDeleteTree = {
                    showTreeOptionsSheet = false
                    vm.deleteActiveTree {
                        viewingTreeCanvas = false
                        selectedTab = ShajaraTab.TREES
                    }
                },
                onDismiss = { showTreeOptionsSheet = false },
            )
        }

        if (showYourRoleSheet && currentTree != null) {
            val myMember = mySelfMemberId?.let { id -> allMembers.find { it.id == id } }
            YourRoleSheet(
                treeName = currentTree.name,
                currentRole = currentRole,
                linkedMemberName = myMember?.name.orEmpty(),
                onOpenMembers = {
                    showYourRoleSheet = false
                    showTreeMembersScreen = true
                },
                onDismiss = { showYourRoleSheet = false },
            )
        }

        if (showSiblingsSheet && currentTree != null) {
            val selfMember = immediateFamily.self
            if (selfMember != null) {
                SiblingsSheet(
                    self = selfMember,
                    allMembers = allMembers,
                    canEdit = currentRole.canEdit,
                    onMemberClick = { member ->
                        showSiblingsSheet = false
                        selectedMemberDetail = member
                    },
                    onAddSibling = {
                        showSiblingsSheet = false
                        editingMember = null
                        anchorMember = selfMember
                        formFromQuickAddMenu = true
                        initialRelation = RelationType.BROTHER
                        showMemberFormSheet = true
                    },
                    onReorderSiblings = { orderedIds ->
                        vm.reorderMembers(orderedIds)
                    },
                    onDismiss = { showSiblingsSheet = false },
                )
            } else {
                showSiblingsSheet = false
            }
        }

        if (showEditTreeDetailsDialog && currentTree != null) {
            EditTreeDetailsDialog(
                tree = currentTree,
                isBusy = isBusy,
                onSave = { name, desc ->
                    vm.updateTreeDetails(name, desc) {
                        showEditTreeDetailsDialog = false
                    }
                },
                onDismiss = { showEditTreeDetailsDialog = false },
            )
        }

        if (showFirstStepsSheet) {
            FirstStepsSheet(
                tree = currentTree,
                profile = userProfile,
                membersCount = allMembers.size,
                invitesCount = invites.count { it.treeId == currentTree?.id },
                onAddMember = {
                    showFirstStepsSheet = false
                    if (!currentRole.canEdit) {
                        scope.launch { snackbarHostState.showSnackbar("صلاحيتك «مشاهد» فقط — لا يمكنك الإضافة") }
                    } else {
                        editingMember = null
                        anchorMember = immediateFamily.self
                        formFromQuickAddMenu = false
                        initialRelation = RelationType.SON
                        showMemberFormSheet = true
                    }
                },
                onInviteFamily = {
                    showFirstStepsSheet = false
                    if (currentTree != null) showInviteFamilyScreen = true
                },
                onEditTree = {
                    showFirstStepsSheet = false
                    if (currentTree != null && currentRole.canEdit) showEditTreeDetailsDialog = true
                },
                onEditProfile = {
                    showFirstStepsSheet = false
                    showEditProfileDialog = true
                },
                onDismiss = { showFirstStepsSheet = false },
            )
        }

        if (showPendingActionsSheet) {
            PendingActionsSheet(
                activeInvites = invites.filter { it.active && it.treeId == currentTree?.id },
                newsCount = allNews.size,
                profileMissing = (userProfile?.completionCount() ?: 0) < 4,
                onOpenInvites = {
                    showPendingActionsSheet = false
                    if (currentTree != null) showPendingReviewScreen = true
                },
                onOpenNews = {
                    showPendingActionsSheet = false
                    selectedTab = ShajaraTab.NEWS
                },
                onEditProfile = {
                    showPendingActionsSheet = false
                    showEditProfileDialog = true
                },
                onDismiss = { showPendingActionsSheet = false },
            )
        }

        quickAddMenuAnchor?.let { anchor ->
            QuickAddRelativeSheet(
                anchor = anchor,
                onSelectRelation = { rel ->
                    quickAddMenuAnchor = null
                    editingMember = null
                    anchorMember = anchor
                    formFromQuickAddMenu = true
                    initialRelation = rel
                    showMemberFormSheet = true
                },
                onBulkAddChildren = {
                    quickAddMenuAnchor = null
                    bulkAddAnchor = anchor
                },
                onDismiss = { quickAddMenuAnchor = null },
            )
        }

        bulkAddAnchor?.let { anchor ->
            val membersById = allMembers.associateBy { it.id }
            val wives = if (anchor.genderEnum == Gender.MALE) {
                anchor.spouseIds.mapNotNull { membersById[it] }
                    .filter { it.genderEnum == Gender.FEMALE }
                    .distinctBy { it.id }
            } else emptyList()
            BulkAddChildrenSheet(
                anchor = anchor,
                wives = wives,
                isBusy = isBusy,
                onSaveBulk = { motherId, drafts ->
                    vm.addBulkChildren(anchor, motherId, drafts) {
                        bulkAddAnchor = null
                    }
                },
                onDismiss = { bulkAddAnchor = null },
            )
        }

        selectedMemberDetail?.let { member ->
            if (currentTree != null) {
                MemberDetailSheet(
                    member = member,
                    treeName = currentTree.name,
                    allMembers = allMembers,
                    isSelfLinked = mySelfMemberId == member.id,
                    canEdit = currentRole.canEdit,
                    onAddRelative = {
                        selectedMemberDetail = null
                        quickAddMenuAnchor = member
                    },
                    onEdit = {
                        selectedMemberDetail = null
                        editingMember = member
                        anchorMember = null
                        formFromQuickAddMenu = false
                        showMemberFormSheet = true
                    },
                    onFocusInTree = {
                        selectedMemberDetail = null
                        vm.requestFocusMember(member.id)
                        viewingTreeCanvas = true
                    },
                    onLinkAsSelf = {
                        vm.linkSelfMember(member.id)
                        selectedMemberDetail = null
                    },
                    onOpenMember = { next ->
                        selectedMemberDetail = next
                    },
                    onAssignChildrenToWife = { wife, husband ->
                        selectedMemberDetail = null
                        assignChildrenPair = wife to husband
                    },
                    onCorrectChildMother = { child, father ->
                        selectedMemberDetail = null
                        reassignChildMotherPair = child to father
                    },
                    onReorderMembers = { orderedIds ->
                        vm.reorderMembers(orderedIds)
                    },
                    onOpenRelationshipFinder = {
                        selectedMemberDetail = null
                        showRelationshipFinder = true
                    },
                    onDelete = {
                        vm.deleteMember(member.id) {
                            selectedMemberDetail = null
                        }
                    },
                    onDismiss = { selectedMemberDetail = null },
                )
            }
        }

        if (showMemberFormSheet && currentTree != null) {
            val capturedAnchor = anchorMember
            AddEditMemberSheet(
                editingMember = editingMember,
                anchorMember = capturedAnchor,
                initialRelation = initialRelation,
                fromQuickAddMenu = formFromQuickAddMenu,
                allMembers = allMembers,
                isBusy = isBusy,
                onSaveNew = { name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, rel, selectedMotherId ->
                    vm.addMember(
                        name = name,
                        fullName = fullName,
                        gender = gender,
                        alive = alive,
                        birthDate = birthDate,
                        deathDate = deathDate,
                        birthCity = birthCity,
                        branchName = branchName,
                        phone = phone,
                        notes = notes,
                        anchorMember = capturedAnchor,
                        relation = rel,
                        selectedMotherId = selectedMotherId,
                    ) { newId ->
                        showMemberFormSheet = false
                        // Right after adding a new wife to a husband who already has children,
                        // ask which of his existing children belong to her!
                        if (rel == RelationType.SPOUSE &&
                            gender == Gender.FEMALE &&
                            capturedAnchor != null &&
                            capturedAnchor.genderEnum == Gender.MALE
                        ) {
                            val existingKids = allMembers.filter { it.fatherId == capturedAnchor.id }
                            if (existingKids.isNotEmpty()) {
                                val tempWife = FamilyMember(
                                    id = newId,
                                    treeId = currentTree.id,
                                    name = name.trim(),
                                    fullName = fullName.trim(),
                                    gender = Gender.FEMALE.name,
                                    alive = alive,
                                    birthDate = birthDate.trim(),
                                    spouseIds = listOf(capturedAnchor.id),
                                )
                                assignChildrenPair = tempWife to capturedAnchor
                            }
                        }
                    }
                },
                onSaveEdit = { memberId, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, updatedMotherId ->
                    vm.updateMember(memberId, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, updatedMotherId) {
                        showMemberFormSheet = false
                    }
                },
                onDismiss = { showMemberFormSheet = false },
            )
        }

        assignChildrenPair?.let { (wife, husband) ->
            val husbandKids = BirthOrderSorter.sort(allMembers.filter { it.fatherId == husband.id })
            val membersById = allMembers.associateBy { it.id }
            AssignWifeChildrenSheet(
                wife = wife,
                husband = husband,
                husbandChildren = husbandKids,
                membersById = membersById,
                isBusy = isBusy,
                onConfirmAssign = { selectedIds, removedIds ->
                    vm.assignChildrenToMother(wife.id, wife.name, selectedIds, removedIds) {
                        assignChildrenPair = null
                    }
                },
                onSkip = { assignChildrenPair = null },
            )
        }

        reassignChildMotherPair?.let { (child, father) ->
            val membersById = allMembers.associateBy { it.id }
            val wives = father.spouseIds.mapNotNull { membersById[it] }
                .filter { it.genderEnum == Gender.FEMALE }
                .distinctBy { it.id }
            ReassignChildMotherSheet(
                child = child,
                father = father,
                wives = wives,
                isBusy = isBusy,
                onSaveMother = { newMotherId ->
                    vm.updateMemberMother(child.id, newMotherId) {
                        reassignChildMotherPair = null
                    }
                },
                onDismiss = { reassignChildMotherPair = null },
            )
        }
    }
}
