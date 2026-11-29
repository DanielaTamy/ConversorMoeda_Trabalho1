package com.example.conversormoeda.data.api

import com.example.conversormoeda.model.Cotacao
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

interface CotacaoApi {
    @GET("json/last/{pares}")
    suspend fun buscarCotacoes(
        @Path("pares") pares: String,
        @Header("x-api-key") chave: String? = null
    ): Map<String, Cotacao>
}
