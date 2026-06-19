package com.example.ticnewsreader

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.ticnewsreader.scheduler.NewsSyncScheduler

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Register the nightly sync on first launch.
        NewsSyncScheduler.enqueueNightlySync(this)

        // Observe WorkManager state in real time and update the UI.
        val statusText = findViewById<TextView>(R.id.tvStatus)
        val lastSyncText = findViewById<TextView>(R.id.tvLastSync)

        WorkManager.getInstance(this)
            .getWorkInfosByTagLiveData(NewsSyncScheduler.TAG)
            .observe(this) { workInfos ->
                if (workInfos.isNullOrEmpty()) {
                    statusText.text = "⏳ Programando worker..."
                    return@observe
                }

                val info = workInfos.first()
                statusText.text = when (info.state) {
                    WorkInfo.State.ENQUEUED   -> "🟡 En cola — esperando: cargando + WiFi + idle"
                    WorkInfo.State.RUNNING    -> "🟢 Ejecutando descarga nocturna..."
                    WorkInfo.State.SUCCEEDED  -> "✅ Último sync completado"
                    WorkInfo.State.FAILED     -> "❌ Falló — reintentando próxima ventana"
                    WorkInfo.State.BLOCKED    -> "🔒 Bloqueado — restricciones no cumplidas"
                    WorkInfo.State.CANCELLED  -> "⛔ Cancelado"
                    else                      -> "⏳ Iniciando..."
                }

                lastSyncText.text = "Worker ID: ${info.id.toString().take(8)}..."
            }
    }
}