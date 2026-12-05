package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LoanRepository
import com.example.model.LoanFilter
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.model.LoanVisualState
import com.example.model.PaymentMethod
import com.example.notifications.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PortfolioSummary(
    val totalActiveSent: Double = 0.0,
    val totalExpectedReturn: Double = 0.0,
    val totalCollected: Double = 0.0,
    val activeCount: Int = 0,
    val dueSoonCount: Int = 0,
    val overdueCount: Int = 0,
    val receivedCount: Int = 0
)

class LedgerViewModel(
    private val repository: LoanRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(LoanFilter.ALL)
    val selectedFilter: StateFlow<LoanFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    val loansState: StateFlow<UiState<List<LoanRecord>>> = repository.observeLoans(currentUserId)
        .map<List<LoanRecord>, UiState<List<LoanRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing loans", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load lending records."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val filteredLoans: StateFlow<List<LoanRecord>> = combine(
        loansState,
        _selectedFilter,
        _searchQuery
    ) { state, filter, query ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val now = System.currentTimeMillis()
        val cleanQuery = query.trim().lowercase()
        list.filter { loan ->
            val vs = loan.visualState(now)
            val matchesFilter = when (filter) {
                LoanFilter.ALL -> true
                LoanFilter.ACTIVE -> loan.statusEnum() == LoanStatus.ACTIVE && vs != LoanVisualState.OVERDUE
                LoanFilter.DUE_SOON -> vs == LoanVisualState.DUE_TODAY ||
                    vs == LoanVisualState.DUE_SOON_3D ||
                    vs == LoanVisualState.DUE_SOON_10D
                LoanFilter.OVERDUE -> vs == LoanVisualState.OVERDUE
                LoanFilter.RECEIVED -> loan.statusEnum() == LoanStatus.RECEIVED
            }
            val matchesSearch = if (cleanQuery.isEmpty()) {
                true
            } else {
                loan.recipientName.lowercase().contains(cleanQuery) ||
                    loan.recipientPhone.lowercase().contains(cleanQuery) ||
                    loan.receiptNumber.lowercase().contains(cleanQuery) ||
                    loan.methodEnum().label.lowercase().contains(cleanQuery) ||
                    loan.transactionRef.lowercase().contains(cleanQuery)
            }
            matchesFilter && matchesSearch
        }.sortedWith(
            compareBy<LoanRecord> {
                when (it.visualState(now)) {
                    LoanVisualState.OVERDUE -> 0
                    LoanVisualState.DUE_TODAY -> 1
                    LoanVisualState.DUE_SOON_3D -> 2
                    LoanVisualState.DUE_SOON_10D -> 3
                    LoanVisualState.ACTIVE -> 4
                    LoanVisualState.RECEIVED -> 5
                }
            }.thenBy { it.dueAtMillis }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val summary: StateFlow<PortfolioSummary> = loansState.map { state ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val now = System.currentTimeMillis()
        var activeSent = 0.0
        var expectedReturn = 0.0
        var collected = 0.0
        var active = 0
        var dueSoon = 0
        var overdue = 0
        var received = 0

        for (loan in list) {
            when (val vs = loan.visualState(now)) {
                LoanVisualState.RECEIVED -> {
                    received++
                    collected += loan.receivedAmount
                }
                LoanVisualState.OVERDUE -> {
                    overdue++
                    active++
                    activeSent += loan.sentAmount
                    expectedReturn += loan.expectedReceiveAmount
                }
                LoanVisualState.DUE_TODAY,
                LoanVisualState.DUE_SOON_3D,
                LoanVisualState.DUE_SOON_10D -> {
                    dueSoon++
                    active++
                    activeSent += loan.sentAmount
                    expectedReturn += loan.expectedReceiveAmount
                }
                LoanVisualState.ACTIVE -> {
                    active++
                    activeSent += loan.sentAmount
                    expectedReturn += loan.expectedReceiveAmount
                }
            }
        }
        PortfolioSummary(
            totalActiveSent = activeSent,
            totalExpectedReturn = expectedReturn,
            totalCollected = collected,
            activeCount = active,
            dueSoonCount = dueSoon,
            overdueCount = overdue,
            receivedCount = received
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PortfolioSummary()
    )

    fun setFilter(filter: LoanFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveLoan(
        appContext: Context,
        existingLoanId: String?,
        recipientName: String,
        recipientPhone: String,
        sentAmount: Double,
        expectedReceiveAmount: Double,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        note: String,
        sentAtMillis: Long,
        durationMonths: Int,
        durationDays: Int,
        dueAtMillis: Long,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val success = if (existingLoanId.isNullOrBlank()) {
                val res = repository.createLoan(
                    recipientName = recipientName,
                    recipientPhone = recipientPhone,
                    sentAmount = sentAmount,
                    expectedReceiveAmount = expectedReceiveAmount,
                    paymentMethod = paymentMethod,
                    transactionRef = transactionRef,
                    note = note,
                    sentAtMillis = sentAtMillis,
                    durationMonths = durationMonths,
                    durationDays = durationDays,
                    dueAtMillis = dueAtMillis
                )
                res.fold(
                    onSuccess = { newId ->
                        ReminderScheduler.scheduleLoanReminders(
                            appContext,
                            LoanRecord(
                                id = newId,
                                recipientName = recipientName,
                                recipientPhone = recipientPhone,
                                sentAmount = sentAmount,
                                expectedReceiveAmount = expectedReceiveAmount,
                                paymentMethod = paymentMethod.name,
                                dueAtMillis = dueAtMillis,
                                status = LoanStatus.ACTIVE.name
                            )
                        )
                        _events.emit("Receipt created & 10d / 3d / due reminders armed.")
                        true
                    },
                    onFailure = { err ->
                        _events.emit(err.localizedMessage ?: "Could not save transaction.")
                        false
                    }
                )
            } else {
                val res = repository.updateLoan(
                    loanId = existingLoanId,
                    recipientName = recipientName,
                    recipientPhone = recipientPhone,
                    sentAmount = sentAmount,
                    expectedReceiveAmount = expectedReceiveAmount,
                    paymentMethod = paymentMethod,
                    transactionRef = transactionRef,
                    note = note,
                    sentAtMillis = sentAtMillis,
                    durationMonths = durationMonths,
                    durationDays = durationDays,
                    dueAtMillis = dueAtMillis
                )
                res.fold(
                    onSuccess = {
                        ReminderScheduler.scheduleLoanReminders(
                            appContext,
                            LoanRecord(
                                id = existingLoanId,
                                recipientName = recipientName,
                                recipientPhone = recipientPhone,
                                sentAmount = sentAmount,
                                expectedReceiveAmount = expectedReceiveAmount,
                                paymentMethod = paymentMethod.name,
                                dueAtMillis = dueAtMillis,
                                status = LoanStatus.ACTIVE.name
                            )
                        )
                        _events.emit("Transaction & reminders updated.")
                        true
                    },
                    onFailure = { err ->
                        _events.emit(err.localizedMessage ?: "Could not update transaction.")
                        false
                    }
                )
            }
            _isMutating.value = false
            onComplete(success)
        }
    }

    fun confirmReceived(
        appContext: Context,
        loan: LoanRecord,
        receivedAmount: Double,
        note: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.confirmReceived(loan.id, receivedAmount, note)
            val ok = res.fold(
                onSuccess = {
                    ReminderScheduler.cancelLoanReminders(appContext, loan.id)
                    _events.emit("Confirmed received from ${loan.recipientName}.")
                    true
                },
                onFailure = { err ->
                    _events.emit(err.localizedMessage ?: "Failed to confirm receipt.")
                    false
                }
            )
            _isMutating.value = false
            onComplete(ok)
        }
    }

    fun reopenLoan(appContext: Context, loan: LoanRecord) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.reopenLoan(loan.id)
            res.fold(
                onSuccess = {
                    ReminderScheduler.scheduleLoanReminders(
                        appContext,
                        loan.copy(status = LoanStatus.ACTIVE.name)
                    )
                    _events.emit("Transaction reopened to Active.")
                },
                onFailure = { err ->
                    _events.emit(err.localizedMessage ?: "Failed to reopen transaction.")
                }
            )
            _isMutating.value = false
        }
    }

    fun deleteLoan(appContext: Context, loanId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteLoan(loanId)
            res.fold(
                onSuccess = {
                    ReminderScheduler.cancelLoanReminders(appContext, loanId)
                    _events.emit("Transaction deleted.")
                    onComplete()
                },
                onFailure = { err ->
                    _events.emit(err.localizedMessage ?: "Failed to delete transaction.")
                }
            )
            _isMutating.value = false
        }
    }

    private companion object {
        const val TAG = "LedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
