package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FamilyMember
import com.example.data.RelationType
import com.example.data.ShajaraRepository
import com.example.data.signOutUser
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.JoinTreeDialog
import com.example.ui.components.ShajaraTab
import com.example.ui.components.ShareInviteSheet
import com.example.ui.components.TreePosterExporter
import com.example.ui.components.shareText
import com.example.ui.screens.AddEditMemberSheet
import com.example.ui.screens.AddNewsSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateTreeDialog
import com.example.ui.screens.EditProfileDialog
import com.example.ui.screens.EditTreeDetailsDialog
import com.example.ui.screens.FirstStepsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemberDetailSheet
import com.example.ui.screens.MyTreesScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PendingActionsSheet
import com.example.ui.screens.RecentChangesSheet
import com.example.ui.screens.RelationshipFinderScreen
import com.example.ui.screens.SearchMembersSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TreeOptionsSheet
import com.example.ui.screens.TreeSearchOverlayScreen
import com.example.ui.screens.TreeViewerScreen
import com.example.ui.state.ShajaraViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.ShajaraTheme
import com.google.firebase.Firebase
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
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        ShajaraTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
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
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddNewsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var showRelationshipFinder by remember { mutableStateOf(false) }
    var showStatsScreen by remember { mutableStateOf(false) }
    var showTreeOptionsSheet by remember { mutableStateOf(false) }
    var showEditTreeDetailsDialog by remember { mutableStateOf(false) }
    var showRecentChangesSheet by remember { mutableStateOf(false) }
    var showFirstStepsSheet by remember { mutableStateOf(false) }
    var showPendingActionsSheet by remember { mutableStateOf(false) }
    var selectedMemberDetail by remember { mutableStateOf<FamilyMember?>(null) }

    var showMemberFormSheet by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var anchorMember by remember { mutableStateOf<FamilyMember?>(null) }
    var initialRelation by remember { mutableStateOf(RelationType.SON) }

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
            if (showRelationshipFinder && currentTree != null) {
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
                    selfMemberId = userProfile?.selfMemberId ?: immediateFamily.self?.id,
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
                    focusMemberId = focusMemberId,
                    selfMemberId = userProfile?.selfMemberId ?: immediateFamily.self?.id,
                    onBack = { viewingTreeCanvas = false },
                    onOpenSearch = { showSearchOverlay = true },
                    onOpenStats = { showStatsScreen = true },
                    onOpenOptions = { showTreeOptionsSheet = true },
                    onToggleLayoutMode = vm::toggleLayoutMode,
                    onToggleCollapse = vm::toggleCollapse,
                    onMemberClick = { selectedMemberDetail = it },
                    onAddRelativeClick = { anchor ->
                        editingMember = null
                        anchorMember = anchor
                        initialRelation = if (anchor == null) RelationType.STANDALONE else RelationType.SON
                        showMemberFormSheet = true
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
                                onOpenTree = { if (currentTree != null) viewingTreeCanvas = true },
                                onCreateTree = { showCreateTreeDialog = true },
                                onJoinTree = { showJoinTreeDialog = true },
                                onOpenSearch = { if (currentTree != null) showSearchOverlay = true else showSearchSheet = true },
                                onOpenPendingActions = { showPendingActionsSheet = true },
                                onOpenFirstSteps = { showFirstStepsSheet = true },
                                onOpenShareInvite = { if (currentTree != null) showShareInviteSheet = true },
                                onTriggerBackup = { vm.markCloudBackupSynced() },
                                onEditProfile = { showEditProfileDialog = true },
                                onMemberClick = { selectedMemberDetail = it },
                                onQuickAddRelation = { anchor, relation ->
                                    editingMember = null
                                    anchorMember = anchor
                                    initialRelation = relation
                                    showMemberFormSheet = true
                                },
                            )
                        }
                    }

                    ShajaraTab.NEWS -> NewsScreen(
                        activeTree = currentTree,
                        newsList = allNews,
                        currentUserId = currentUserId,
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
                        onOpenShareInvite = { if (currentTree != null) showShareInviteSheet = true },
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
                    .padding(bottom = if (viewingTreeCanvas) 24.dp else 94.dp, start = 16.dp, end = 16.dp),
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
                    vm.createInvite(role, maxUses) {}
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
                isBusy = isBusy,
                onPost = { cat, title, body, memberName, eventDate ->
                    vm.postNews(cat, title, body, memberName, eventDate) {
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
                    showShareInviteSheet = true
                },
                onOpenMembersList = {
                    showTreeOptionsSheet = false
                    showSearchOverlay = true
                },
                onOpenPendingInvites = {
                    showTreeOptionsSheet = false
                    showShareInviteSheet = true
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
                    showRecentChangesSheet = true
                },
                onExpandAll = {
                    showTreeOptionsSheet = false
                    vm.expandAllBranches()
                },
                onExportJsonBackup = {
                    showTreeOptionsSheet = false
                    exportBackupLauncher.launch("shajara_${currentTree.name.replace(" ", "_")}.json")
                },
                onDismiss = { showTreeOptionsSheet = false },
            )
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

        if (showRecentChangesSheet) {
            RecentChangesSheet(
                members = allMembers,
                onMemberClick = { m ->
                    showRecentChangesSheet = false
                    selectedMemberDetail = m
                },
                onDismiss = { showRecentChangesSheet = false },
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
                    editingMember = null
                    anchorMember = immediateFamily.self
                    initialRelation = RelationType.SON
                    showMemberFormSheet = true
                },
                onInviteFamily = {
                    showFirstStepsSheet = false
                    if (currentTree != null) showShareInviteSheet = true
                },
                onEditTree = {
                    showFirstStepsSheet = false
                    if (currentTree != null) showEditTreeDetailsDialog = true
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
                    if (currentTree != null) showShareInviteSheet = true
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

        selectedMemberDetail?.let { member ->
            if (currentTree != null) {
                MemberDetailSheet(
                    member = member,
                    treeName = currentTree.name,
                    isSelfLinked = userProfile?.selfMemberId == member.id,
                    onAddRelative = {
                        selectedMemberDetail = null
                        editingMember = null
                        anchorMember = member
                        initialRelation = RelationType.SON
                        showMemberFormSheet = true
                    },
                    onEdit = {
                        selectedMemberDetail = null
                        editingMember = member
                        anchorMember = null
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
            AddEditMemberSheet(
                editingMember = editingMember,
                anchorMember = anchorMember,
                initialRelation = initialRelation,
                isBusy = isBusy,
                onSaveNew = { name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, rel ->
                    vm.addMember(name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, anchorMember, rel) {
                        showMemberFormSheet = false
                    }
                },
                onSaveEdit = { memberId, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes ->
                    vm.updateMember(memberId, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes) {
                        showMemberFormSheet = false
                    }
                },
                onDismiss = { showMemberFormSheet = false },
            )
        }
    }
}
