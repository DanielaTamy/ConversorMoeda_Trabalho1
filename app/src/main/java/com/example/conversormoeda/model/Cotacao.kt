package com.example.conversormoeda.model

import com.google.gson.annotations.SerializedName

data class Cotacao(
    @SerializedName("bid") val valorCotado: String?
)