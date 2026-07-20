package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class InventoryRepository(private val inventoryDao: InventoryDao) {

    private val tag = "InventoryRepository"

    // Check if Firebase is available and initialized
    val isFirebaseAvailable: Boolean
        get() = try {
            FirebaseAuth.getInstance()
            FirebaseFirestore.getInstance()
            true
        } catch (e: Exception) {
            Log.w(tag, "Firebase is not initialized or unavailable. Running in local/simulated mode.", e)
            false
        }

    // Get current authenticated Firebase UID (or fallback to simulated default)
    val currentUserId: String
        get() = if (isFirebaseAvailable) {
            FirebaseAuth.getInstance().currentUser?.uid ?: "simulated_guest_uid"
        } else {
            "simulated_guest_uid"
        }

    // Listens to Firestore changes reactively, yielding flows; falls back to Room
    fun getItemsForUser(userId: String): Flow<List<InventoryItem>> {
        return if (isFirebaseAvailable) {
            callbackFlow {
                val db = FirebaseFirestore.getInstance()
                val query = db.collection("inventory")
                    .whereEqualTo("userId", userId)

                val listenerRegistration = query.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e(tag, "Firestore listen error for user $userId", error)
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val items = snapshot.documents.mapNotNull { doc ->
                            try {
                                val item = doc.toObject(InventoryItem::class.java)
                                item?.copy(id = doc.id)
                            } catch (e: Exception) {
                                Log.e(tag, "Error parsing Firestore document for ID: ${doc.id}", e)
                                null
                            }
                        }
                        trySend(items)
                    }
                }
                awaitClose {
                    listenerRegistration.remove()
                }
            }
        } else {
            inventoryDao.getAllItems(userId)
        }
    }

    suspend fun insertItem(item: InventoryItem) {
        val finalItem = if (item.id.isEmpty()) {
            val randomDocId = if (isFirebaseAvailable) {
                FirebaseFirestore.getInstance().collection("inventory").document().id
            } else {
                "item_" + java.util.UUID.randomUUID().toString().take(8)
            }
            item.copy(id = randomDocId)
        } else {
            item
        }

        if (isFirebaseAvailable) {
            try {
                val db = FirebaseFirestore.getInstance()
                db.collection("inventory").document(finalItem.id).set(finalItem).await()
                Log.d(tag, "Successfully synced item to Cloud Firestore: ${finalItem.id}")
            } catch (e: Exception) {
                Log.e(tag, "Firestore insert failed, saving locally in Room", e)
                inventoryDao.insertItem(finalItem)
            }
        } else {
            inventoryDao.insertItem(finalItem)
        }
    }

    suspend fun updateItem(item: InventoryItem) {
        if (isFirebaseAvailable) {
            try {
                val db = FirebaseFirestore.getInstance()
                db.collection("inventory").document(item.id).set(item).await()
                Log.d(tag, "Successfully updated item in Cloud Firestore: ${item.id}")
            } catch (e: Exception) {
                Log.e(tag, "Firestore update failed, saving locally in Room", e)
                inventoryDao.updateItem(item)
            }
        } else {
            inventoryDao.updateItem(item)
        }
    }

    suspend fun deleteItem(item: InventoryItem) {
        if (isFirebaseAvailable) {
            try {
                val db = FirebaseFirestore.getInstance()
                db.collection("inventory").document(item.id).delete().await()
                Log.d(tag, "Successfully deleted item from Cloud Firestore: ${item.id}")
            } catch (e: Exception) {
                Log.e(tag, "Firestore delete failed, removing locally in Room", e)
                inventoryDao.deleteItem(item)
            }
        } else {
            inventoryDao.deleteItem(item)
        }
    }

    suspend fun deleteItemById(id: String, userId: String) {
        if (isFirebaseAvailable) {
            try {
                val db = FirebaseFirestore.getInstance()
                db.collection("inventory").document(id).delete().await()
                Log.d(tag, "Successfully deleted item by ID from Cloud Firestore: $id")
            } catch (e: Exception) {
                Log.e(tag, "Firestore deleteById failed, removing locally in Room", e)
                inventoryDao.deleteItemById(id, userId)
            }
        } else {
            inventoryDao.deleteItemById(id, userId)
        }
    }
}
