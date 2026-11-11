package io.github.gianpamx.koko

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform