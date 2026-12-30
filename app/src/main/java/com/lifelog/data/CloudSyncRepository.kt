package com.lifelog.data

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.lifelog.model.Entry
import com.lifelog.model.SyncStatus
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private fun userEntriesCollection(uid: String) =
        firestore.collection("users").document(uid).collection("entries")

    suspend fun syncEntryToCloud(entry: Entry): Entry {
        val uid = auth.currentUser?.uid ?: return entry.copy(syncStatus = SyncStatus.PENDING)
        return try {
            val remoteImageUri = uploadMediaIfLocal(uid, "images", "${entry.id}.jpg", entry.imageUri)
            val remoteAudioUri = uploadMediaIfLocal(uid, "audio", "${entry.id}.m4a", entry.audioUri)

            val data = hashMapOf(
                "id" to entry.id,
                "title" to entry.title,
                "description" to entry.description,
                "category" to entry.category,
                "mood" to entry.mood,
                "timestamp" to entry.timestamp,
                "tags" to entry.tags,
                "hasImage" to entry.hasImage,
                "hasAudio" to entry.hasAudio,
                "imageUri" to remoteImageUri,
                "audioUri" to remoteAudioUri
            )

            userEntriesCollection(uid).document(entry.id).set(data).await()
            entry.copy(syncStatus = SyncStatus.SYNCED)
        } catch (e: Exception) {
            e.printStackTrace()
            entry.copy(syncStatus = SyncStatus.FAILED)
        }
    }

    suspend fun deleteEntryFromCloud(entryId: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            userEntriesCollection(uid).document(entryId).delete().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun pullEntriesFromCloud(): List<Entry> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        return try {
            val snapshot = userEntriesCollection(uid).get().await()
            snapshot.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val tagsList = (doc.get("tags") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                Entry(
                    id = doc.getString("id") ?: doc.id,
                    title = title,
                    description = doc.getString("description") ?: "",
                    category = doc.getString("category") ?: "Personal",
                    mood = doc.getString("mood") ?: "🙂 Good",
                    timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                    tags = tagsList,
                    hasImage = doc.getBoolean("hasImage") ?: false,
                    hasAudio = doc.getBoolean("hasAudio") ?: false,
                    imageUri = doc.getString("imageUri"),
                    audioUri = doc.getString("audioUri"),
                    syncStatus = SyncStatus.SYNCED
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private suspend fun uploadMediaIfLocal(
        uid: String,
        folder: String,
        fileName: String,
        uriString: String?
    ): String? {
        if (uriString.isNullOrBlank()) return null
        if (uriString.startsWith("https://") || uriString.startsWith("http://")) {
            return uriString
        }
        return try {
            val uri = Uri.parse(uriString)
            val ref = storage.reference.child("users/$uid/$folder/$fileName")
            ref.putFile(uri).await()
            ref.downloadUrl.await().toString()
        } catch (e: Exception) {
            // Firebase Storage may not be enabled (requires Blaze plan); keep local URI so Firestore sync still succeeds
            uriString
        }
    }
}
