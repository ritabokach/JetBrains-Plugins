package ru.bokach.plugins.domain

import kotlinx.serialization.Serializable

/**
 * [slug] is how the API addresses the vendor, [name] is the public name shown
 * to people and used in search results.
 */
@Serializable
data class Vendor(
    val slug: String,
    val name: String,
    val url: String,
    val country: String?,
    val isVerified: Boolean,
)
