package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0,
    val notes: String = "",
    val dateAdded: Long = System.currentTimeMillis(),
    val userId: String = ""
)
