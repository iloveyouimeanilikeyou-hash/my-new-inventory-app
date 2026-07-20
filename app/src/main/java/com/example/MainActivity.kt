package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.data.InventoryDatabase
import com.example.data.InventoryRepository
import com.example.ui.InventoryViewModel
import com.example.ui.InventoryViewModelFactory
import com.example.ui.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize SQLite Room Database
        val database = Room.databaseBuilder(
            applicationContext,
            InventoryDatabase::class.java,
            "mobile_inventory_db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()

        val repository = InventoryRepository(database.inventoryDao())
        val viewModelFactory = InventoryViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[InventoryViewModel::class.java]

        setContent {
            MyApplicationTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
