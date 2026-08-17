package com.projet.musique.core

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
