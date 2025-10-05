package com.example.eventplanner.models

data class Guest(
    var id: String = "",
    var firstName: String = "",
    var lastName: String = "",
    var email: String = "",
    var phone: String = "",
    var guestType: String = "",          // Add this
    var plusOne: String = "",            // Add this
    var dietaryRestrictions: String = "",// Add this
    var status: String = "Pending"       // default status
)
