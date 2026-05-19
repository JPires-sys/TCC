package com.example.tcc

import android.os.Bundle
import android.widget.Button
import android.app.usage.UsageStatsManager
import android.content.Context
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent
import android.provider.Settings
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.*
import android.os.Process
import android.app.AppOpsManager


class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }



        val botao = findViewById<Button>(R.id.btnEnviar)
        val text = findViewById<TextView>(R.id.txtResposta)

        botao.setOnClickListener {


            if (temPermissao(this) == true){
                val resp = verTempo(this)
                val primeiroAPP = resp[3].first
                val lista = primeiroAPP.split(".")
                val prTemp = resp[3].second
                var textoFinal = ""

                for (app in resp){

                    val nome = app.first
                    val filtro = nome.split(".")
                    val tempoApp = formatarTempo(app.second)

                    textoFinal = textoFinal + nome + " ficou por " + tempoApp + "\n"

                }
                val textoParaAnalise = "O texto abaixo, indica o tempo de uso de tela, dos aplicativos, no periodo das ultimas 24 horas. Analise estes numeros e me indique o principal ponto de atenção, para caso tenha algum sinal negativo de uso. E me liste os principais apps da lista, com o tempo de tela, faça bem resumido \n de foco APENAS aos apps de REDES SOCIAIS \n" + textoFinal
                geminiAnalise(textoParaAnalise)
            }
            else{
                config(this)
            }
        }



    }




    fun geminiAnalise(prompt: String) {
        val textoTela = findViewById<TextView>(R.id.txtResposta)

        textoTela.text = "Carregando..."


        val genAI = GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = "AIzaSyCIoKshdimTD5AKkD0vT1d2MTIotGNO0Yc"
        )

        lifecycleScope.launch {
            try {
                val response = genAI.generateContent(prompt)
                textoTela.text = response.text ?: "Sem resposta"
            } catch (e: Exception) {
                textoTela.text = "Erro: ${e.message}"
                e.printStackTrace()
            }
        }
    }



    // ➡️➡️➡️ USO DE CELULAR FUNS ⬅️⬅️⬅️



    fun config(context: Context) {
        val inet = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        context.startActivity(inet)
    }

    fun temPermissao(context: Context): Boolean{

        val appOs = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOs.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )

        return mode == AppOpsManager.MODE_ALLOWED
    }



    fun verTempo (context: Context): List<Pair<String, Long>>{
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val calendario = Calendar.getInstance()
        val fimTempo = calendario.timeInMillis

        calendario.add(Calendar.DAY_OF_YEAR, -1)

        val inicioTempo = calendario.timeInMillis

        val status = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            inicioTempo,
            fimTempo
        )
        val result = mutableListOf<Pair<String, Long>>()

        for (app in status){
            if (app.totalTimeInForeground > 0){
                result.add(
                    Pair(app.packageName, app.totalTimeInForeground)
                )
            }

        }
        return result.sortedByDescending { it.second }
    }


    fun formatarTempo(ms: Long): String {
        val segundos = ms / 1000
        val minutos = segundos / 60
        val horas = minutos / 60

        return "${horas}h ${minutos % 60}m"
    }






}