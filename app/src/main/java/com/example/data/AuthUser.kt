package com.example.data

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String = "",
    val photoUrl: String = "",
    val isSimulated: Boolean = false
)
