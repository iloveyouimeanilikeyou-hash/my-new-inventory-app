package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items WHERE userId = :userId ORDER BY dateAdded DESC")
    fun getAllItems(userId: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE category = :category AND userId = :userId ORDER BY dateAdded DESC")
    fun getItemsByCategory(category: String, userId: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE id = :id AND userId = :userId")
    suspend fun getItemById(id: String, userId: String): InventoryItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InventoryItem): Long

    @Update
    suspend fun updateItem(item: InventoryItem)

    @Delete
    suspend fun deleteItem(item: InventoryItem)

    @Query("DELETE FROM inventory_items WHERE id = :id AND userId = :userId")
    suspend fun deleteItemById(id: String, userId: String)
}
