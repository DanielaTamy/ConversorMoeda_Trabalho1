package com.example.conversormoeda.controller

import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.conversormoeda.R
import com.example.conversormoeda.data.dao.CarteiraDAO
import com.example.conversormoeda.model.formatarValor
import com.example.conversormoeda.model.moedas

class RecursosActivity : AppCompatActivity() {
    private lateinit var carteira: CarteiraDAO
    private lateinit var lista: ListView

    override fun onCreate(estadoSalvo: Bundle?) {
        super.onCreate(estadoSalvo)
        setContentView(R.layout.activity_recursos)
        carteira = CarteiraDAO(this)
        lista = findViewById(R.id.lista_recursos)
    }

    override fun onResume() {
        super.onResume()
        try {
            val saldos = carteira.consultarSaldos()
            val itens = moedas.map { moeda ->
                "${moeda.nome} - ${formatarValor(saldos.getValue(moeda.codigo), moeda)}"
            }
            lista.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, itens)
        } catch (erro: SQLiteException) {
            Toast.makeText(this, R.string.erro_carteira, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        carteira.fechar()
        super.onDestroy()
    }
}
