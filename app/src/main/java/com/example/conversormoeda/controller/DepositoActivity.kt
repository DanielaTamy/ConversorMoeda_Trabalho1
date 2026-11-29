package com.example.conversormoeda.controller
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.conversormoeda.R
import com.example.conversormoeda.data.dao.CarteiraDAO
import com.example.conversormoeda.model.arredondarValor
import com.example.conversormoeda.model.formatarValor
import com.example.conversormoeda.model.lerValor
import com.example.conversormoeda.model.real
class DepositoActivity : AppCompatActivity() {
    private lateinit var carteira: CarteiraDAO
    private lateinit var campoValor: EditText
    private lateinit var textoSaldo: TextView
    override fun onCreate(estadoSalvo: Bundle?) {
        super.onCreate(estadoSalvo)
        setContentView(R.layout.activity_deposito)
        carteira = CarteiraDAO(this)
        campoValor = findViewById(R.id.campo_deposito)
        textoSaldo = findViewById(R.id.texto_saldo_deposito)
        mostrarSaldo(carteira.consultarSaldos().getValue(real.codigo))
    }
    fun depositar(visao: View) {
        val valor = lerValor(campoValor.text.toString(), real)
        if (valor == null) {
            campoValor.error = "Informe um valor positivo com até 2 casas decimais"
            return
        }
        try {
            val saldoAtual = carteira.consultarSaldos().getValue(real.codigo)
            val novoSaldo = arredondarValor(saldoAtual + valor, real)
            if (!novoSaldo.isFinite() || novoSaldo <= saldoAtual) {
                campoValor.error = "Valor fora do limite"
                return
            }
            carteira.salvarSaldos(mapOf(real.codigo to novoSaldo))
            mostrarSaldo(novoSaldo)
            campoValor.text.clear()
            Toast.makeText(this, "Depósito realizado", Toast.LENGTH_SHORT).show()
        } catch (erro: SQLiteException) {
            Toast.makeText(this, "Falha ao salvar o depósito", Toast.LENGTH_SHORT).show()
        }
    }
    private fun mostrarSaldo(saldo: Double) {
        textoSaldo.text = "Saldo em reais: ${formatarValor(saldo, real)}"
    }
    override fun onDestroy() {
        carteira.fechar()
        super.onDestroy()
    }
}