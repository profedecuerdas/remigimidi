# Proyecto Remigimidi: Sintetizador y Ensamble Digital

El proyecto **Remigimidi** es un ecosistema educativo que integra la fabricación digital (impresión 3D, electrónica libre) y la educación musical. Desarrollado en el marco de una investigación doctoral en Educación Virtual, busca transformar el aula a través del movimiento Maker, permitiendo a estudiantes de secundaria construir sus propios instrumentos musicales (basados en microcontroladores como Raspberry Pi Pico/RP2040) y conformar un ensamble musical.

Este repositorio contiene la **Aplicación Android (Sintetizador Remigimidi)**, que actúa como el "cerebro" y motor de audio del ecosistema.

## Características Principales

* **Motor de Síntesis Profesional:** Utiliza FluidSynth (escrito en C/C++) integrado a través de JNI para un procesamiento de audio de baja latencia.
* **Soporte MIDI por USB:** La aplicación decodifica eventos MIDI nativos, permitiendo conectar los instrumentos físicos creados por los estudiantes mediante un adaptador OTG.
* **Arquitectura Loopback (Virtual):** Permite recibir eventos de otras aplicaciones o servicios MIDI virtuales instalados en el mismo dispositivo para pruebas de emulación sin hardware.
* **Soporte SoundFont (Próximamente):** Capacidad para cargar bancos de sonido General MIDI (GM), permitiendo que un solo dispositivo emule una guitarra, un bajo, una flauta o una batería para el ensamble escolar.

## Créditos y Reconocimientos

Este desarrollo no habría sido posible sin el trabajo fundacional de la comunidad de software libre. 

El puente arquitectónico principal entre Kotlin y C++ (FluidSynth JNI) de esta aplicación es un trabajo derivado y adaptado del proyecto original [Android MIDI Synth](https://github.com/robsonsmartins/android-midi-synth) creado por **Robson Martins**. Agradecemos profundamente su contribución al código abierto, la cual sirvió como base técnica para este ecosistema educativo.

## Licencia

Este proyecto se distribuye bajo la **Licencia MIT**. Consulta el archivo `LICENSE` para más información.

**Componentes de terceros:**
* **FluidSynth:** LGPL 2.1
