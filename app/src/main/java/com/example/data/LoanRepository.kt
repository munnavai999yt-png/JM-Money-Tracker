package com.example.data

import android.content.Context
import com.example.R
import com.example.model.LoanRecord
import com.example.model.LoanStatus
import com.example.model.PaymentMethod
import com.example.util.CurrencyUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LoanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun loansCollection(uid: String) =
        db.collection("users").document(uid).collection("loans")

    fun observeLoans(userId: String): Flow<List<LoanRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user read." }
        val path = "users/$uid/loans"
        emitAll(
            loansCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoanRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dueAtMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createLoan(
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
        dueAtMillis: Long
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loans"
        return try {
            val uid = requireUserId()
            val cleanName = recipientName.trim().take(100)
            val cleanPhone = recipientPhone.trim().take(30)
            val cleanRef = transactionRef.trim().take(80)
            val cleanNote = note.trim().take(500)

            require(cleanName.isNotEmpty()) { "Recipient name is required." }
            require(cleanPhone.length >= 3) { "Valid phone number is required." }
            require(sentAmount > 0.0 && sentAmount <= 1_000_000_000.0) { "Sent amount must be positive." }
            require(expectedReceiveAmount > 0.0 && expectedReceiveAmount <= 1_000_000_000.0) {
                "Expected receive amount must be positive."
            }
            require(sentAtMillis > 0L && dueAtMillis > 0L) { "Valid sent and due dates are required." }

            val docRef = loansCollection(uid).document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "receiptNumber" to CurrencyUtils.generateReceiptNumber(),
                "recipientName" to cleanName,
                "recipientPhone" to cleanPhone,
                "sentAmount" to sentAmount,
                "expectedReceiveAmount" to expectedReceiveAmount,
                "receivedAmount" to 0.0,
                "paymentMethod" to paymentMethod.name,
                "transactionRef" to cleanRef,
                "note" to cleanNote,
                "sentAtMillis" to sentAtMillis,
                "durationMonths" to durationMonths.coerceIn(0, 240).toLong(),
                "durationDays" to durationDays.coerceIn(0, 3650).toLong(),
                "dueAtMillis" to dueAtMillis,
                "status" to LoanStatus.ACTIVE.name,
                "receivedAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLoan(
        loanId: String,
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
        dueAtMillis: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loans/$loanId"
        return try {
            val uid = requireUserId()
            require(loanId.isNotBlank()) { "Loan ID must not be blank." }
            val cleanName = recipientName.trim().take(100)
            val cleanPhone = recipientPhone.trim().take(30)
            val cleanRef = transactionRef.trim().take(80)
            val cleanNote = note.trim().take(500)

            require(cleanName.isNotEmpty()) { "Recipient name is required." }
            require(cleanPhone.length >= 3) { "Valid phone number is required." }
            require(sentAmount > 0.0 && sentAmount <= 1_000_000_000.0) { "Sent amount must be positive." }
            require(expectedReceiveAmount > 0.0 && expectedReceiveAmount <= 1_000_000_000.0) {
                "Expected receive amount must be positive."
            }

            val docRef = loansCollection(uid).document(loanId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "recipientName" to cleanName,
                    "recipientPhone" to cleanPhone,
                    "sentAmount" to sentAmount,
                    "expectedReceiveAmount" to expectedReceiveAmount,
                    "paymentMethod" to paymentMethod.name,
                    "transactionRef" to cleanRef,
                    "note" to cleanNote,
                    "sentAtMillis" to sentAtMillis,
                    "durationMonths" to durationMonths.coerceIn(0, 240).toLong(),
                    "durationDays" to durationDays.coerceIn(0, 3650).toLong(),
                    "dueAtMillis" to dueAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmReceived(
        loanId: String,
        receivedAmount: Double,
        note: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loans/$loanId"
        return try {
            val uid = requireUserId()
            require(loanId.isNotBlank()) { "Loan ID must not be blank." }
            require(receivedAmount > 0.0 && receivedAmount <= 1_000_000_000.0) {
                "Received amount must be greater than zero."
            }
            val docRef = loansCollection(uid).document(loanId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to LoanStatus.RECEIVED.name,
                    "receivedAmount" to receivedAmount,
                    "receivedAtMillis" to System.currentTimeMillis(),
                    "note" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reopenLoan(loanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loans/$loanId"
        return try {
            val uid = requireUserId()
            require(loanId.isNotBlank()) { "Loan ID must not be blank." }
            val docRef = loansCollection(uid).document(loanId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to LoanStatus.ACTIVE.name,
                    "receivedAmount" to 0.0,
                    "receivedAtMillis" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(loanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loans/$loanId"
        return try {
            val uid = requireUserId()
            require(loanId.isNotBlank()) { "Loan ID must not be blank." }
            val docRef = loansCollection(uid).document(loanId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
