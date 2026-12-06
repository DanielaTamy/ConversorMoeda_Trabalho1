# Aplicativo Conversor de Moeda

O aplicativo Android mantém uma carteira virtual e consulta a [AwesomeAPI](https://docs.awesomeapi.com.br/api-de-moedas) para converter valores entre moedas.

## Integrantes

| Nome | GRR |
| --- | --- |
| Daniela Tamy Yuki | GRR20241665 |
| Laura Klemba Cordeiro | GRR20243748 |
| Nathalia Lyra Varela de Albuquerque | GRR20245377 |

## Funcionalidades

- Menu principal com acesso às telas de depósito, listagem de recursos e conversão.
- Depósito em reais com saldo persistido no SQLite.
- Listagem dos saldos em Real, Dólar, Euro, Bitcoin e Ethereum.
- Conversão entre as cinco moedas com cotações da AwesomeAPI e atualização dos saldos de origem e destino.
- Validação dos valores e do saldo disponível, indicador de carregamento e mensagens para erros de cotação, conexão ou acesso à carteira.
