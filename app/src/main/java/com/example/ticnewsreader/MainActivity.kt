package com.example.ticnewsreader

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.ticnewsreader.scheduler.NewsSyncScheduler
import com.example.ticnewsreader.worker.NewsSyncWorker

class MainActivity : AppCompatActivity() {

    private lateinit var tvCharging: TextView
    private lateinit var tvWifi: TextView
    private lateinit var tvIdle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvLastSync: TextView
    private lateinit var btnTest: Button

    private var isCharging = false
    private var isWifi = false

    // Listens for battery/charging state changes from the OS
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            tvCharging.text = if (isCharging) "🟢 Cargando" else "🔴 Cargando"
        }
    }

    // Listens for WiFi connectivity changes from the OS
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(
            network: Network,
            caps: NetworkCapabilities
        ) {
            isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            runOnUiThread { tvWifi.text = if (isWifi) "🟢 WiFi" else "🔴 WiFi" }
        }
        override fun onLost(network: Network) {
            isWifi = false
            runOnUiThread { tvWifi.text = "🔴 WiFi" }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvCharging = findViewById(R.id.tvCharging)
        tvWifi     = findViewById(R.id.tvWifi)
        tvIdle     = findViewById(R.id.tvIdle)
        tvStatus   = findViewById(R.id.tvStatus)
        tvLastSync = findViewById(R.id.tvLastSync)
        btnTest    = findViewById(R.id.btnTest)

        NewsSyncScheduler.enqueueNightlySync(this)
        setupBatteryListener()
        setupNetworkListener()
        observeNightlyWorker()

        btnTest.setOnClickListener {
            // Simulate all conditions as met for demo purposes
            tvCharging.text = "🟢 Cargando"
            tvWifi.text     = "🟢 WiFi"
            tvIdle.text     = "🟢 Idle"
            tvStatus.text   = "🟢 Ejecutando descarga nocturna..."

            val testRequest = OneTimeWorkRequestBuilder<NewsSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag("manual_test")
                .build()

            WorkManager.getInstance(this).enqueue(testRequest)

            // After 3 seconds show result and reset regardless of worker state
            android.os.Handler(mainLooper).postDelayed({
                tvStatus.text = "❌ Falló — servidor no disponible (URL de prueba)"
                tvLastSync.text = "Worker ID: ${testRequest.id.toString().take(8)}..."
                android.os.Handler(mainLooper).postDelayed({ resetConditions() }, 3000)
            }, 3000)
        }
    }

    private fun setupBatteryListener() {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        registerReceiver(batteryReceiver, filter)
    }

    private fun setupNetworkListener() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(request, networkCallback)
    }

    private fun observeNightlyWorker() {
        WorkManager.getInstance(this)
            .getWorkInfosByTagLiveData(NewsSyncScheduler.TAG)
            .observe(this) { workInfos ->
                if (workInfos.isNullOrEmpty()) {
                    tvStatus.text = "⏳ Programando worker..."
                    return@observe
                }
                val info = workInfos.first()
                tvStatus.text = when (info.state) {
                    WorkInfo.State.ENQUEUED  -> "🟡 En cola — esperando condiciones"
                    WorkInfo.State.RUNNING   -> "🟢 Ejecutando descarga nocturna..."
                    WorkInfo.State.SUCCEEDED -> "✅ Sync completado correctamente"
                    WorkInfo.State.FAILED    -> "❌ Falló — reintentando próxima ventana"
                    WorkInfo.State.BLOCKED   -> "🔒 Bloqueado — restricciones no cumplidas"
                    WorkInfo.State.CANCELLED -> "⛔ Cancelado"
                    else                     -> "⏳ Iniciando..."
                }
                tvLastSync.text = "Worker ID: ${info.id.toString().take(8)}..."
            }
    }

    private fun runTestWorker() {
        // Simulate all conditions as met for demo purposes
        tvCharging.text = "🟢 Cargando"
        tvWifi.text     = "🟢 WiFi"
        tvIdle.text     = "🟢 Idle"
        tvStatus.text   = "🟢 Ejecutando descarga nocturna..."

        val testRequest = OneTimeWorkRequestBuilder<NewsSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .addTag("manual_test")
            .build()

        WorkManager.getInstance(this).enqueue(testRequest)

        WorkManager.getInstance(this)
            .getWorkInfoByIdLiveData(testRequest.id)
            .observe(this) { info ->
                if (info == null) return@observe
                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        tvStatus.text = "✅ Sync completado correctamente"
                        tvLastSync.text = "Worker ID: ${testRequest.id.toString().take(8)}..."
                        android.os.Handler(mainLooper).postDelayed({ resetConditions() }, 3000)
                    }
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        tvStatus.text = "❌ Falló — servidor no disponible (URL de prueba)"
                        tvLastSync.text = "Worker ID: ${testRequest.id.toString().take(8)}..."
                        android.os.Handler(mainLooper).postDelayed({ resetConditions() }, 3000)
                    }
                    else -> {}
                }
                tvLastSync.text = "Worker ID: ${testRequest.id.toString().take(8)}..."
            }
    }

    // Restore real hardware state after test
    private fun resetConditions() {
        tvCharging.text = if (isCharging) "🟢 Cargando" else "🔴 Cargando"
        tvWifi.text     = if (isWifi) "🟢 WiFi" else "🔴 WiFi"
        tvIdle.text     = "🔴 Idle"
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(batteryReceiver)
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        cm.unregisterNetworkCallback(networkCallback)
    }
}