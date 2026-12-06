package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "merchant_category_mappings")
data class MerchantCategoryMappingEntity(
    @PrimaryKey val normalizedMerchant: String,
    val merchantName: String,
    val category: String
)
