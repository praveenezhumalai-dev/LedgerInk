package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.GenZFontChoice

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val monthlyBudget: Double = 30000.0,
    val isDarkMode: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val isGenZTheme: Boolean = false,
    @ColumnInfo(defaultValue = "'brand_pairing'")
    val genZFontChoice: String = GenZFontChoice.BRAND_PAIRING.storageKey,
    @ColumnInfo(defaultValue = "100")
    val genZTextScalePercent: Int = 100,
    @ColumnInfo(defaultValue = "0")
    val genZBoldText: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoScanSmsOnLaunch: Boolean = true,
    val fixedCategoryNames: String = "RENT,BILLS_UTILITIES,EMI",
    val includeStaleBalancesInTotal: Boolean = true,
    val keepOriginalBalanceSms: Boolean = false
)
