package com.example.currencyconverter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.currencyconverter.data.BnmClient
import com.example.currencyconverter.data.RatesCache
import com.example.currencyconverter.data.RatesRepository
import com.example.currencyconverter.ui.CurrencyApp
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = RatesRepository(
            source = BnmClient(),
            cache = RatesCache(File(filesDir, "rates_cache.txt")),
        )
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CurrencyApp(repository)
                }
            }
        }
    }
}
