package com.example.domain

enum class Carrier(
    val id: String,
    val ussdPrefix: String
) {
    LIBYANA(id = "libyana", ussdPrefix = "120"),
    ALMADAR(id = "almadar", ussdPrefix = "112");

    companion object {
        fun fromId(id: String?): Carrier? = entries.firstOrNull { it.id == id }
    }
}
