package com.example.conversormoeda.controller

import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.conversormoeda.BuildConfig
import com.example.conversormoeda.R
import com.example.conversormoeda.data.api.CotacaoApi
import com.example.conversormoeda.data.dao.CarteiraDAO
import com.example.conversormoeda.model.Cotacao
import com.example.conversormoeda.model.Moeda
import com.example.conversormoeda.model.arredondarValor
import com.example.conversormoeda.model.calcularConversao
import com.example.conversormoeda.model.formatarValor
import com.example.conversormoeda.model.lerValor
import com.example.conversormoeda.model.moedas
import com.example.conversormoeda.model.real
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

class ConversaoActivity : AppCompatActivity() {
    private lateinit var carteira: CarteiraDAO
    private lateinit var api: CotacaoApi
    private lateinit var seletorOrigem: Spinner
    private lateinit var seletorDestino: Spinner
    private lateinit var campoValor: EditText
    private lateinit var botaoConverter: Button
    private lateinit var progresso: ProgressBar
    private lateinit var textoResultado: TextView

    override fun onCreate(estadoSalvo: Bundle?) {
        super.onCreate(estadoSalvo)
        setContentView(R.layout.activity_conversao)
        carteira = CarteiraDAO(this)
        seletorOrigem = findViewById(R.id.seletor_origem)
        seletorDestino = findViewById(R.id.seletor_destino)
        campoValor = findViewById(R.id.campo_conversao)
        botaoConverter = findViewById(R.id.botao_converter)
        progresso = findViewById(R.id.progresso)
        textoResultado = findViewById(R.id.texto_resultado)

        val nomes = moedas.map { "${it.nome} (${it.codigo})" }
        val adaptador = ArrayAdapter(this, android.R.layout.simple_spinner_item, nomes)
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        seletorOrigem.adapter = adaptador
        seletorDestino.adapter = adaptador
        if (estadoSalvo == null) seletorDestino.setSelection(1)

        api = Retrofit.Builder()
            .baseUrl("https://economia.awesomeapi.com.br/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CotacaoApi::class.java)
    }

    fun converter(visao: View) {
        val origem = moedas[seletorOrigem.selectedItemPosition]
        val destino = moedas[seletorDestino.selectedItemPosition]
        textoResultado.text = ""
        if (origem == destino) {
            textoResultado.setText(R.string.erro_moedas_iguais)
            return
        }
        val valor = lerValor(campoValor.text.toString(), origem)
        if (valor == null) {
            campoValor.error = getString(R.string.erro_valor_conversao, origem.casas)
            return
        }
        val saldoOrigem = try {
            carteira.consultarSaldos().getValue(origem.codigo)
        } catch (erro: SQLiteException) {
            textoResultado.setText(R.string.erro_carteira)
            return
        }
        if (saldoOrigem < valor) {
            textoResultado.text = getString(R.string.saldo_insuficiente, origem.nome)
            return
        }
        buscarCotacoesEConverter(origem, destino, valor)
    }

    private fun buscarCotacoesEConverter(origem: Moeda, destino: Moeda, valor: Double) {
        lifecycleScope.launch {
            try {
                definirCarregamento(true)
                delay(2_000)
                val pares = listOf(origem, destino)
                    .filter { it != real }
                    .joinToString(",") { "${it.codigo}-BRL" }
                val chave = BuildConfig.AWESOME_API_KEY.takeIf { it.isNotBlank() }
                val cotacoes = withContext(Dispatchers.IO) { api.buscarCotacoes(pares, chave) }
                val taxaOrigem = taxaEmReais(origem, cotacoes)
                val taxaDestino = taxaEmReais(destino, cotacoes)
                if (taxaOrigem == null || taxaDestino == null) {
                    textoResultado.setText(R.string.erro_cotacao)
                    return@launch
                }
                val convertido = calcularConversao(valor, taxaOrigem, taxaDestino, destino)
                atualizarCarteira(origem, destino, valor, convertido)
            } catch (erro: IOException) {
                textoResultado.setText(R.string.erro_rede)
            } catch (erro: HttpException) {
                textoResultado.text = when (erro.code()) {
                    401, 403 -> getString(R.string.erro_acesso_api)
                    429 -> getString(R.string.erro_limite_api)
                    else -> getString(R.string.erro_http, erro.code())
                }
            } catch (erro: JsonParseException) {
                textoResultado.setText(R.string.erro_resposta_api)
            } catch (erro: SQLiteException) {
                textoResultado.setText(R.string.erro_carteira)
            } finally {
                definirCarregamento(false)
            }
        }
    }

    private fun atualizarCarteira(origem: Moeda, destino: Moeda, valor: Double, convertido: Double) {
        val saldos = carteira.consultarSaldos()
        val saldoOrigem = saldos.getValue(origem.codigo)
        val saldoDestino = saldos.getValue(destino.codigo)
        if (saldoOrigem < valor) {
            textoResultado.text = getString(R.string.saldo_insuficiente, origem.nome)
            return
        }
        val novoOrigem = arredondarValor(saldoOrigem - valor, origem)
        val novoDestino = arredondarValor(saldoDestino + convertido, destino)
        if (!convertido.isFinite() || convertido <= 0.0 ||
            novoOrigem >= saldoOrigem || !novoDestino.isFinite() || novoDestino <= saldoDestino) {
            textoResultado.setText(R.string.erro_limite_conversao)
            return
        }
        carteira.salvarSaldos(mapOf(origem.codigo to novoOrigem, destino.codigo to novoDestino))
        textoResultado.text = getString(R.string.convertido, formatarValor(convertido, destino))
        campoValor.text.clear()
    }

    private fun taxaEmReais(moeda: Moeda, cotacoes: Map<String, Cotacao>): Double? {
        if (moeda == real) return 1.0
        val taxa = cotacoes["${moeda.codigo}BRL"]?.valorCotado?.toDoubleOrNull()
        return taxa?.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun definirCarregamento(emAndamento: Boolean) {
        progresso.visibility = if (emAndamento) View.VISIBLE else View.GONE
        botaoConverter.isEnabled = !emAndamento
        seletorOrigem.isEnabled = !emAndamento
        seletorDestino.isEnabled = !emAndamento
        campoValor.isEnabled = !emAndamento
    }

    override fun onDestroy() {
        carteira.fechar()
        super.onDestroy()
    }
}