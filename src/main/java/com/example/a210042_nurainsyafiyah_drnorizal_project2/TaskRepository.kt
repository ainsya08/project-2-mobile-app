package com.example.a210042_nurainsyafiyah_drnorizal_project2

import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    suspend fun insert(task: TaskEntity) = taskDao.insertTask(task)
    suspend fun update(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun updateCategory(category: CategoryEntity) =
        categoryDao.updateCategory(category)

    suspend fun seedCategoriesIfEmpty(categories: List<MiniPlaylist>) {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(
                categories.map { CategoryEntity(it.id, it.title, it.emoji) }
            )
        }
    }
}