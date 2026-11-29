package com.example.conversormoeda.data.dao

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteException
import com.example.conversormoeda.data.db.DBHelper
import com.example.conversormoeda.model.moedas

class CarteiraDAO(contexto: Context) {
    private val auxiliar = DBHelper(contexto)

    fun consultarSaldos(): Map<String, Double> {
        val saldos = mutableMapOf<String, Double>()
        auxiliar.readableDatabase.query(DBHelper.NOME_TABELA, null, "id = 1", null, null, null, null)
            .use { cursor ->
                if (!cursor.moveToFirst()) throw SQLiteException("Carteira não encontrada")
                for (moeda in moedas) {
                    saldos[moeda.codigo] = cursor.getDouble(cursor.getColumnIndexOrThrow(moeda.codigo))
                }
            }
        return saldos
    }

    fun salvarSaldos(saldos: Map<String, Double>) {
        if (saldos.isEmpty() || saldos.keys.any { codigo -> moedas.none { it.codigo == codigo } } ||
            saldos.values.any { !it.isFinite() || it < 0.0 }) {
            throw IllegalArgumentException("Saldos inválidos")
        }
        val valores = ContentValues().apply {
            for ((codigo, saldo) in saldos) put(codigo, saldo)
        }
        val linhas = auxiliar.writableDatabase.update(DBHelper.NOME_TABELA, valores, "id = 1", null)
        if (linhas != 1) throw SQLiteException("Carteira não atualizada")
    }

    fun fechar() = auxiliar.close()
}
