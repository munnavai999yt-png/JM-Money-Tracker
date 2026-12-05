package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.LoanRepository
import com.example.model.LoanRecord
import com.example.notifications.ReminderReceiver
import com.example.ui.screens.AddEditLoanScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReceiptScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudioAndAnalyticsScreen
import com.example.ui.theme.JMLedgerTheme
import com.example.viewmodel.LedgerViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface AppDestination {
    data object Dashboard : AppDestination
    data class AddEdit(val loan: LoanRecord? = null) : AppDestination
    data class Receipt(val loanId: String) : AppDestination
    data object StudioAnalytics : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderReceiver.ensureChannel(this)
        val initialLoanIdFromNotif = intent?.getStringExtra(ReminderReceiver.EXTRA_LOAN_ID).orEmpty()

        setContent {
            JMLedgerTheme {
                JMLedgerApp(initialLoanIdFromNotif = initialLoanIdFromNotif)
            }
        }
    }
}

@Composable
fun JMLedgerApp(initialLoanIdFromNotif: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInAttempted by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(showSplash, currentUser) {
        if (!showSplash && currentUser == null && !autoSignInAttempted) {
            autoSignInAttempted = true
            val credentialManager = CredentialManager.create(context)
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            key(user.uid) {
                AuthenticatedLedgerShell(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    initialLoanIdFromNotif = initialLoanIdFromNotif,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedLedgerShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    initialLoanIdFromNotif: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val viewModel: LedgerViewModel = viewModel(
        viewModelStoreOwner = owner,
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LedgerViewModel(
                    repository = LoanRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    var destination by remember(currentUserId) {
        mutableStateOf<AppDestination>(
            if (initialLoanIdFromNotif.isNotBlank()) {
                AppDestination.Receipt(initialLoanIdFromNotif)
            } else {
                AppDestination.Dashboard
            }
        )
    }

    val loansState by viewModel.loansState.collectAsStateWithLifecycle()
    val loadedLoans = (loansState as? UiState.Success)?.data ?: emptyList()

    AnimatedContent(
        targetState = destination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "app_destination"
    ) { target ->
        when (target) {
            is AppDestination.Dashboard -> {
                DashboardScreen(
                    viewModel = viewModel,
                    userDisplayName = userDisplayName,
                    onAddLoan = { destination = AppDestination.AddEdit(null) },
                    onOpenReceipt = { loan -> destination = AppDestination.Receipt(loan.id) },
                    onOpenStudioAndAnalytics = { destination = AppDestination.StudioAnalytics }
                )
            }
            is AppDestination.AddEdit -> {
                AddEditLoanScreen(
                    viewModel = viewModel,
                    editingLoan = target.loan,
                    onBack = {
                        destination = if (target.loan != null) {
                            AppDestination.Receipt(target.loan.id)
                        } else {
                            AppDestination.Dashboard
                        }
                    }
                )
            }
            is AppDestination.Receipt -> {
                val matchedLoan = loadedLoans.firstOrNull { it.id == target.loanId }
                if (matchedLoan != null) {
                    ReceiptScreen(
                        loan = matchedLoan,
                        viewModel = viewModel,
                        onEdit = { destination = AppDestination.AddEdit(matchedLoan) },
                        onBack = { destination = AppDestination.Dashboard }
                    )
                } else {
                    // Fallback gracefully back to Dashboard if deleted or missing
                    DashboardScreen(
                        viewModel = viewModel,
                        userDisplayName = userDisplayName,
                        onAddLoan = { destination = AppDestination.AddEdit(null) },
                        onOpenReceipt = { loan -> destination = AppDestination.Receipt(loan.id) },
                        onOpenStudioAndAnalytics = { destination = AppDestination.StudioAnalytics }
                    )
                }
            }
            is AppDestination.StudioAnalytics -> {
                StudioAndAnalyticsScreen(
                    viewModel = viewModel,
                    userEmail = userEmail,
                    onBack = { destination = AppDestination.Dashboard },
                    onSignedOut = onSignedOut
                )
            }
        }
    }
}
