package org.example.project.data

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

// Initialize Ktor client once
val httpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            isLenient = true
        })
    }
}

class ApiService {
    private val baseUrl = "https://dummyjson.com/products"

    /**
     * Fetches a specific product, which will serve as the reading passage or image source.
     * @param productId The ID of the product to fetch.
     * @return ProductResponse object.
     */
    suspend fun fetchProduct(productId: Int): ProductResponse {
        val url = "$baseUrl/$productId"
        return httpClient.get(url).body<ProductResponse>()
    }
}