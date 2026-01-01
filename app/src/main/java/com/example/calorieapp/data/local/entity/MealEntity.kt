package com.example.calorieapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val color: Int, // Storing color as Int (ARGB)
    val imageUrl: String,
    val timestamp: Long = System.currentTimeMillis()
)
