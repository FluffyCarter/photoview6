package com.yourapp.photoview6.model
data class ApiResponse(
    val success: Boolean,
    val message: String? = null,
    val data: List<Photo>? = null
)