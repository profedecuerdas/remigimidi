package com.robsonmartins.androidmidisynth

class SynthManager {
    
    companion object {
        init {
            System.loadLibrary("synth-lib")
        }
    }

    external fun fluidsynthInit()
    // Añadido el "program" (Instrumento)
    external fun fluidsynthLoadSF(sfPath: String, program: Int): Int
    external fun fluidsynthFree()
    // Eliminado el "channel", solo enviamos nota y velocidad
    external fun fluidsynthNoteOn(note: Int, velocity: Int)
    external fun fluidsynthNoteOff(note: Int)
    external fun fluidsynthCC(controller: Int, value: Int)
    external fun fluidsynthReverb(level: Int)
}
