package com.example.a210042_nurainsyafiyah_drnorizal_project2.firebase

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class CommunityTask(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val sharedBy: String = "",
    val timestamp: Long = 0L
)

class CommunityRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val collection = firestore.collection("community_tasks")

    suspend fun shareTask(task: CommunityTask): Boolean {
        return try {
            collection.add(task).await()
            true
        } catch (e: Exception) { false }
    }

    suspend fun getCommunityTasks(): List<CommunityTask> {
        return try {
            collection.orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get().await()
                .toObjects(CommunityTask::class.java)
        } catch (e: Exception) { emptyList() }
    }
}