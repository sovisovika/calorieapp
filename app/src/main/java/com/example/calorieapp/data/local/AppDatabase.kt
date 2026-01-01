package com.example.calorieapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.calorieapp.data.local.dao.MealDao
import com.example.calorieapp.data.local.dao.UserDao
import com.example.calorieapp.data.local.entity.MealEntity
import com.example.calorieapp.data.local.entity.UserEntity

@Database(entities = [MealEntity::class, UserEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun userDao(): UserDao
}
