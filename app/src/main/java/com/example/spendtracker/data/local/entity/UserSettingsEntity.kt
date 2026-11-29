package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val monthlyBudget: Double = 30000.0,
    val isDarkMode: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoScanSmsOnLaunch: Boolean = true
)
