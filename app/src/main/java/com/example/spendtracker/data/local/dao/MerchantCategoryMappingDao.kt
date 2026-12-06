package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.MerchantCategoryMappingEntity

@Dao
interface MerchantCategoryMappingDao {
    @Query("SELECT * FROM merchant_category_mappings WHERE normalizedMerchant = :merchantKey LIMIT 1")
    suspend fun get(merchantKey: String): MerchantCategoryMappingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(mapping: MerchantCategoryMappingEntity)
}
