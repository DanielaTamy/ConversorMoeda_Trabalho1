package com.example.conversormoeda.controller

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.conversormoeda.R
import com.example.conversormoeda.data.dao.CarteiraDAO
import com.example.conversormoeda.model.formatarValor
import com.example.conversormoeda.model.real

class MainActivity : AppCompatActivity() {
    private lateinit var carteira: CarteiraDAO
    private lateinit var textoSaldo: TextView

    override fun onCreate(estadoSalvo: Bundle?) {
        super.onCreate(estadoSalvo)
        setContentView(R.layout.activity_main)
        carteira = CarteiraDAO(this)
        textoSaldo = findViewById(R.id.texto_saldo)
    }

    override fun onResume() {
        super.onResume()
        textoSaldo.text = try {
            val saldo = carteira.consultarSaldos().getValue(real.codigo)
            getString(R.string.saldo_reais, formatarValor(saldo, real))
        } catch (erro: SQLiteException) {
            getString(R.string.erro_carteira)
        }
    }

    fun abrirDeposito(visao: View) = startActivity(Intent(this, DepositoActivity::class.java))
    fun abrirRecursos(visao: View) = startActivity(Intent(this, RecursosActivity::class.java))
    fun abrirConversao(visao: View) = startActivity(Intent(this, ConversaoActivity::class.java))

    override fun onDestroy() {
        carteira.fechar()
        super.onDestroy()
    }
}
