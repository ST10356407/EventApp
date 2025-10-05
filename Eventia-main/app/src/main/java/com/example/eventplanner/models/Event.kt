package com.example.eventplanner.models

data class Event(
    var id: String = "",
    var type: String = "",
    var customCategory: String = "",
    var title: String = "",
    var description: String = "",
    var location: String = "",
    var startDate: String = "",
    var endDate: String = "",
    var budget: String = ""
)
