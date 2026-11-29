package com.example.conversormoeda.controller
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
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
        listarRecursos()
}
private fun listarRecursos() {
    val saldos = carteira.consultarSaldos()
    val itens = moedas.map { moeda ->
        val saldo = saldos.getValue(moeda.codigo)
        "${moeda.nome} - ${formatarValor(saldo, moeda)}"
    }
    val adaptador = ArrayAdapter(this, android.R.layout.simple_list_item_1, itens)
    lista.adapter = adaptador
}
override fun onDestroy() {
    carteira.fechar()
    super.onDestroy()
    }
}
