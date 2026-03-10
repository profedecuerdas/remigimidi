package com.robsonmartins.androidmidisynth

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var btnTestSound: Button
    private lateinit var tvStatus: TextView
    private var isSynthReady = false
    
    private val synth = SynthManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnTestSound = findViewById(R.id.btnTestSound)
        tvStatus = findViewById(R.id.tvStatus)
        btnTestSound.isSoundEffectsEnabled = false

        // Botón de prueba nativo (para asegurar que FluidSynth sigue vivo)
        btnTestSound.setOnTouchListener { _, event ->
            if (isSynthReady) {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        synth.fluidsynthNoteOn(60, 127)
                        synth.fluidsynthNoteOn(64, 127)
                        synth.fluidsynthNoteOn(67, 127)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        synth.fluidsynthNoteOff(60)
                        synth.fluidsynthNoteOff(64)
                        synth.fluidsynthNoteOff(67)
                    }
                }
            }
            true
        }

        prepararSintetizador()
    }

    private fun prepararSintetizador() {
        CoroutineScope(Dispatchers.IO).launch {
            val sfName = "KawaiStereoGrand.sf3"
            val sfFile = File(filesDir, sfName)

            try {
                if (sfFile.exists() && sfFile.length() < 1024 * 1024) {
                    sfFile.delete()
                }

                if (!sfFile.exists()) {
                    assets.open(sfName).use { inputStream ->
                        FileOutputStream(sfFile).use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                }

                synth.fluidsynthInit()
                val sfId = synth.fluidsynthLoadSF(sfFile.absolutePath, 0)
                synth.fluidsynthCC(7, 127) // Volumen al máximo

                withContext(Dispatchers.Main) {
                    if (sfId != -1) { 
                        isSynthReady = true
                        btnTestSound.isEnabled = true
                        tvStatus.text = "Motor listo. Esperando controlador..."
                        
                        // Una vez que el audio funciona, encendemos el oído MIDI
                        iniciarEscuchaMidi()
                    } else {
                        tvStatus.text = "Error cargando el SoundFont."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Error crítico: ${e.message}"
                }
            }
        }
    }

    private fun iniciarEscuchaMidi() {
        val midiManager = getSystemService(Context.MIDI_SERVICE) as MidiManager
        
        // 1. Revisar si el Emulador o USB ya estaba conectado antes de abrir el Sintetizador
        val devices = midiManager.devices
        val controllerDevice = devices.firstOrNull { it.outputPortCount > 0 }
        if (controllerDevice != null) {
            conectarDispositivo(controllerDevice, midiManager)
        }

        // 2. Quedarse escuchando por si el Emulador/USB se conecta DESPUÉS
        midiManager.registerDeviceCallback(object : MidiManager.DeviceCallback() {
            override fun onDeviceAdded(device: MidiDeviceInfo) {
                if (device.outputPortCount > 0) {
                    conectarDispositivo(device, midiManager)
                }
            }
        }, Handler(Looper.getMainLooper()))
    }

    // Esta función traduce los bytes crudos a órdenes para C++ (FluidSynth)
    private fun conectarDispositivo(deviceInfo: MidiDeviceInfo, midiManager: MidiManager) {
        val deviceName = deviceInfo.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "Controlador MIDI"
        
        midiManager.openDevice(deviceInfo, { device ->
            if (device != null) {
                val outputPort = device.openOutputPort(0)
                outputPort?.connect(object : MidiReceiver() {
                    
                    // Aquí llegan los arreglos de bytes de tu otra aplicación
                    override fun onSend(msg: ByteArray?, offset: Int, count: Int, timestamp: Long) {
                        if (msg == null || count == 0 || !isSynthReady) return

                        val status = msg[offset].toInt() and 0xFF
                        val command = status and 0xF0

                        if (count >= 3) {
                            val data1 = msg[offset + 1].toInt() and 0xFF // Nota (0-127)
                            val data2 = msg[offset + 2].toInt() and 0xFF // Velocidad/Volumen (0-127)

                            // 0x90 = Note ON
                            if (command == 0x90) { 
                                if (data2 == 0) { // Un Note ON con velocidad 0 es en realidad un Note OFF
                                    synth.fluidsynthNoteOff(data1)
                                } else {
                                    synth.fluidsynthNoteOn(data1, data2)
                                }
                            // 0x80 = Note OFF
                            } else if (command == 0x80) { 
                                synth.fluidsynthNoteOff(data1)
                            }
                        }
                    }
                })
                runOnUiThread { tvStatus.text = "¡Conectado a: $deviceName!" }
            }
        }, Handler(Looper.getMainLooper()))
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isSynthReady) {
            synth.fluidsynthFree()
        }
    }
}
