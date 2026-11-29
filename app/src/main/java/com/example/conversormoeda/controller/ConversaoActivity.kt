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
import com.example.conversormoeda.R
import com.example.conversormoeda.data.api.CotacaoApi
import com.example.conversormoeda.data.dao.CarteiraDAO
import com.example.conversormoeda.model.Cotacao
import com.example.conversormoeda.model.Moeda
import com.example.conversormoeda.model.arredondarValor
import com.example.conversormoeda.model.formatarValor
import com.example.conversormoeda.model.lerValor
import com.example.conversormoeda.model.moedas
import com.example.conversormoeda.model.real
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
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
    private lateinit var campoChave: EditText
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
        campoChave = findViewById(R.id.campo_chave)
        botaoConverter = findViewById(R.id.botao_converter)
        progresso = findViewById(R.id.progresso)
        textoResultado = findViewById(R.id.texto_resultado)

        val nomes = moedas.map { moeda ->
            "${moeda.nome} (${moeda.codigo})"
        }

        val adaptador = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            nomes
        )

        adaptador.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        seletorOrigem.adapter = adaptador
        seletorDestino.adapter = adaptador
        seletorDestino.setSelection(1)

        val retrofit = Retrofit.Builder()
            .baseUrl("https://economia.awesomeapi.com.br/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        api = retrofit.create(CotacaoApi::class.java)
    }

    fun converter(visao: View) {
        val origem = moedas[seletorOrigem.selectedItemPosition]
        val destino = moedas[seletorDestino.selectedItemPosition]

        textoResultado.text = ""

        if (origem == destino) {
            textoResultado.text = "Escolha moedas diferentes"
            return
        }

        val valor = lerValor(campoValor.text.toString(), origem)

        if (valor == null) {
            campoValor.error =
                "Informe um valor positivo com até ${origem.casas} casas decimais"
            return
        }

        val saldoOrigem = try {
            carteira.consultarSaldos().getValue(origem.codigo)
        } catch (erro: SQLiteException) {
            textoResultado.text = "Falha ao acessar os saldos da carteira"
            return
        }

        if (saldoOrigem < valor) {
            textoResultado.text = "Saldo insuficiente em ${origem.nome}"
            return
        }

        val chave = campoChave.text.toString().trim()

        if (chave.isEmpty() || chave.any { letra -> letra !in '!'..'~' }) {
            campoChave.error = "Cole uma chave válida da AwesomeAPI"
            return
        }

        buscarCotacoesEConverter(origem, destino, valor, chave)
    }

    private fun buscarCotacoesEConverter(
        origem: Moeda,
        destino: Moeda,
        valor: Double,
        chave: String
    ) {
        lifecycleScope.launch {
            try {
                definirCarregamento(true)

                val pares = listOf(origem, destino)
                    .filter { moeda -> moeda != real }
                    .joinToString(",") { moeda ->
                        "${moeda.codigo}-BRL"
                    }

                val cotacoes = withContext(Dispatchers.IO) {
                    api.buscarCotacoes(pares, chave)
                }

                val taxaOrigem = taxaEmReais(origem, cotacoes)
                val taxaDestino = taxaEmReais(destino, cotacoes)

                if (taxaOrigem == null || taxaDestino == null) {
                    textoResultado.text = "Cotação incompleta ou inválida"
                    return@launch
                }

                val convertido = arredondarValor(
                    valor * (taxaOrigem / taxaDestino),
                    destino
                )

                atualizarCarteira(origem, destino, valor, convertido)

            } catch (erro: IOException) {
                textoResultado.text =
                    "Falha de rede. Confira a conexão e tente novamente."

            } catch (erro: HttpException) {
                textoResultado.text = when (erro.code()) {
                    401, 403 -> "Acesso negado. Confira a chave da AwesomeAPI."
                    429 -> "Limite de consultas atingido. Tente novamente mais tarde."
                    else -> "Não foi possível obter a cotação (HTTP ${erro.code()})"
                }

            } catch (erro: JsonParseException) {
                textoResultado.text = "Resposta de cotação inválida"

            } catch (erro: SQLiteException) {
                textoResultado.text = "Falha ao acessar os saldos da carteira"

            } finally {
                definirCarregamento(false)
            }
        }
    }

    private fun atualizarCarteira(
        origem: Moeda,
        destino: Moeda,
        valor: Double,
        convertido: Double
    ) {
        val saldos = carteira.consultarSaldos()

        val saldoOrigem = saldos.getValue(origem.codigo)
        val saldoDestino = saldos.getValue(destino.codigo)

        if (saldoOrigem < valor) {
            textoResultado.text = "Saldo insuficiente em ${origem.nome}"
            return
        }

        val novoOrigem = arredondarValor(saldoOrigem - valor, origem)
        val novoDestino = arredondarValor(saldoDestino + convertido, destino)

        if (
            !convertido.isFinite() ||
            convertido <= 0.0 ||
            novoOrigem >= saldoOrigem ||
            !novoDestino.isFinite() ||
            novoDestino <= saldoDestino
        ) {
            textoResultado.text = "Valor fora dos limites de conversão"
            return
        }

        carteira.salvarSaldos(
            mapOf(
                origem.codigo to novoOrigem,
                destino.codigo to novoDestino
            )
        )

        textoResultado.text = "Convertido: ${formatarValor(convertido, destino)}"
        campoValor.text.clear()
    }

    private fun taxaEmReais(
        moeda: Moeda,
        cotacoes: Map<String, Cotacao>
    ): Double? {
        if (moeda == real) return 1.0

        val taxa = cotacoes["${moeda.codigo}BRL"]
            ?.valorCotado
            ?.toDoubleOrNull()

        return if (taxa != null && taxa.isFinite() && taxa > 0.0) {
            taxa
        } else {
            null
        }
    }

    private fun definirCarregamento(emAndamento: Boolean) {
        progresso.visibility = if (emAndamento) View.VISIBLE else View.GONE

        botaoConverter.isEnabled = !emAndamento
        seletorOrigem.isEnabled = !emAndamento
        seletorDestino.isEnabled = !emAndamento
        campoValor.isEnabled = !emAndamento
        campoChave.isEnabled = !emAndamento
    }

    override fun onDestroy() {
        carteira.fechar()
        super.onDestroy()
    }
}