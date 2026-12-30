package com.lifelog.data

import com.lifelog.model.Entry
import com.lifelog.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class EntryRepository(
    private val entryDao: EntryDao,
    private val cloudSync: CloudSyncRepository? = null
) {

    val allEntries: Flow<List<Entry>> = entryDao.getAllEntries()

    suspend fun insertEntry(entry: Entry) {
        val pendingEntry = entry.copy(syncStatus = SyncStatus.PENDING)
        entryDao.insertEntry(pendingEntry)
        val synced = cloudSync?.syncEntryToCloud(pendingEntry) ?: return
        entryDao.updateEntry(synced)
    }

    suspend fun updateEntry(entry: Entry) {
        val pendingEntry = entry.copy(syncStatus = SyncStatus.PENDING)
        entryDao.updateEntry(pendingEntry)
        val synced = cloudSync?.syncEntryToCloud(pendingEntry) ?: return
        entryDao.updateEntry(synced)
    }

    suspend fun deleteEntry(id: String) {
        entryDao.deleteEntryById(id)
        cloudSync?.deleteEntryFromCloud(id)
    }

    suspend fun getEntryById(id: String): Entry? {
        return entryDao.getEntryById(id)
    }

    suspend fun syncAllPendingAndPull(): String {
        val sync = cloudSync ?: return "Cloud sync not configured."
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            ?: return "Not signed in to Firebase. Please sign out and sign in again."
        var pushed = 0
        var failed = 0
        val localEntries = entryDao.getAllEntries().first()
        for (entry in localEntries) {
            if (entry.syncStatus != SyncStatus.SYNCED) {
                val updated = sync.syncEntryToCloud(entry)
                entryDao.updateEntry(updated)
                if (updated.syncStatus == SyncStatus.SYNCED) pushed++ else failed++
            }
        }
        val remoteEntries = sync.pullEntriesFromCloud()
        var pulled = 0
        for (remote in remoteEntries) {
            if (entryDao.getEntryById(remote.id) == null) {
                entryDao.insertEntry(remote)
                pulled++
            }
        }
        return when {
            failed > 0 ->
                "Synced $pushed entries ($failed failed). Check internet or Firestore rules."
            pushed == 0 && pulled == 0 ->
                "All ${localEntries.size} entries are already synced."
            else ->
                "Cloud sync complete: $pushed uploaded, $pulled downloaded."
        }
    }
}
