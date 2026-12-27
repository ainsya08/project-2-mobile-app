package com.example.a210042_nurainsyafiyah_drnorizal_project2

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val emoji: String
)