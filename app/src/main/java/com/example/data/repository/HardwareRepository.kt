package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.HardwareItem
import com.example.data.model.OperationType
import com.example.data.model.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for managing user hardware inventory (consoles, controllers, accessories)
 * stored under `users/{uid}/hardware/{hardwareId}`.
 */
class HardwareRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: throw IllegalStateException("L'utilisateur doit être connecté avec Google pour accéder à l'inventaire matériel.")
    }

    fun observeHardware(): Flow<List<HardwareItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/hardware"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("hardware")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toObject(HardwareItem::class.java) }
                        .sortedByDescending { it.addedAt }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addHardware(item: HardwareItem): Result<String> {
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("hardware")
            val payload = item.copy(addedAt = item.addedAt.takeIf { it > 0L } ?: System.currentTimeMillis()).toCreateMap()
            try {
                val docRef = collectionRef.add(payload).await()
                Result.success(docRef.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, collectionRef.path)
                Result.failure(e)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateHardware(item: HardwareItem): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "Hardware ID must not be blank for update" }
            val docRef = db.collection("users").document(uid).collection("hardware").document(item.id)
            val payload = item.toUpdateMap()
            try {
                docRef.update(payload).await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                Result.failure(e)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHardware(hardwareId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(hardwareId.isNotBlank()) { "Hardware ID must not be blank for deletion" }
            val docRef = db.collection("users").document(uid).collection("hardware").document(hardwareId)
            try {
                docRef.delete().await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, docRef.path)
                Result.failure(e)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
