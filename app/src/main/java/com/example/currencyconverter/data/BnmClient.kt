package com.example.currencyconverter.data

import com.example.currencyconverter.domain.Formats
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/** Источник XML с курсами. Интерфейс нужен, чтобы в тестах подменять сеть. */
interface RatesSource {
    fun fetchXml(date: LocalDate): String
}

/** Нет сети, таймаут, ошибка HTTP. */
class NetworkException(message: String, cause: Throwable? = null) : Exception(message, cause)

class BnmClient(private val timeoutMs: Int = 10_000) : RatesSource {

    override fun fetchXml(date: LocalDate): String {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(urlFor(date)).openConnection() as HttpURLConnection
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("User-Agent", "CurrencyConverterAndroid/1.0")
            val code = connection.responseCode
            if (code !in 200..299) throw NetworkException("Сервер bnm.md ответил кодом $code")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: NetworkException) {
            throw e
        } catch (e: Exception) {
            throw NetworkException("Нет соединения с bnm.md", e)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        fun urlFor(date: LocalDate): String =
            "https://www.bnm.md/en/official_exchange_rates?get_xml=1&date=${Formats.date(date)}"
    }
}
