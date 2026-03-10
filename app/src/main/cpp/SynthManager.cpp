/*
 * Copyright (c) 2024 Robson Martins
 * ... (resto de la licencia omitida por brevedad, pero mantenemos el código intacto)
 */
// -----------------------------------------------------------------------------------------------
/**
 * @file cpp/SynthManager.cpp
 * @brief Implementation of SynthManager class.
 *
 * @author Robson Martins (https://www.robsonmartins.com)
 */
// -----------------------------------------------------------------------------------------------

#include <jni.h>
#include <unistd.h>

#include "MidiSpec.h"
#include "SynthManager.h"

static const int kFluidSynthSampleRate = 44100;
static const int kFluidSynthLatency = 10;

#define LATENCY_TO_BUFFER_SIZE(x) (kFluidSynthSampleRate * (x) / 1000.0)

// -----------------------------------------------------------------------------------------------

SynthManager* SynthManager::instance = nullptr;

SynthManager::SynthManager(): soundfontId(-1) {
    settings = new_fluid_settings();
    if (settings == nullptr) return;
    fluid_settings_setint(settings, "synth.cpu-cores", 4);
    fluid_settings_setnum(settings, "synth.gain", 0.6);
    fluid_settings_setstr(settings, "audio.oboe.performance-mode", "LowLatency");
    fluid_settings_setstr(settings, "audio.oboe.sharing-mode", "Exclusive");
    fluid_settings_setnum(settings, "synth.sample-rate", kFluidSynthSampleRate);
    setLatency(kFluidSynthLatency);
    synth = new_fluid_synth(settings);
    if (synth == nullptr) {
        delete_fluid_settings(settings);
        return;
    }
    driver = new_fluid_audio_driver(settings, synth);
    if (driver == nullptr) {
        delete_fluid_synth(synth);
        delete_fluid_settings(settings);
        return;
    }
}

SynthManager::~SynthManager() {
    if (synth && soundfontId != -1) fluid_synth_sfunload(synth, soundfontId, 1);
    if (driver) delete_fluid_audio_driver(driver);
    if (synth) delete_fluid_synth(synth);
    if (settings) delete_fluid_settings(settings);
}

SynthManager* SynthManager::getInstance() {
    if (!instance) instance = new SynthManager();
    return instance;
}

void SynthManager::freeInstance() {
    if (instance) {
        delete instance;
        instance = nullptr;
    }
}

bool SynthManager::loadSF(const char *soundfontPath, int program) {
    if (synth == nullptr) return false;
    int id = fluid_synth_sfload(synth, soundfontPath, 0);
    if (id == FLUID_FAILED) return false;
    fluid_synth_sfont_select(synth, 0, id);
    fluid_synth_program_change(synth, 0, program);
    soundfontId = id;
    return true;
}

void SynthManager::noteOn(int note, int velocity) {
    if (synth == nullptr) return;
    fluid_synth_noteon(synth, 0, note, velocity);
}

void SynthManager::noteOff(int note) {
    if (synth == nullptr) return;
    fluid_synth_noteoff(synth, 0, note);
}

void SynthManager::reverb(int level) {
    if (synth == nullptr) return;
    fluid_synth_reverb_on(synth, -1, level > 0);
    fluid_synth_set_reverb_group_level(synth, -1, level / 127.0);
}

void SynthManager::sendCC(int controller, int value) {
    if (synth == nullptr) return;
    fluid_synth_cc(synth, 0, controller, value);
}

void SynthManager::setLatency(int ms){
    double bufferSizeInSamples = LATENCY_TO_BUFFER_SIZE(ms);
    fluid_settings_setnum(settings, "audio.period-size", bufferSizeInSamples);
    fluid_settings_setint(settings, "audio.periods", 2);
}

// -----------------------------------------------------------------------------------------------

extern "C" {

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthInit(
        JNIEnv *env, jobject) {
    SynthManager::getInstance();
}

JNIEXPORT int JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthLoadSF(
        JNIEnv *env, jobject, jstring jSoundfontPath, int program) {
    const char *soundfontPath = env->GetStringUTFChars(jSoundfontPath, nullptr);
    return SynthManager::getInstance()->loadSF(soundfontPath, program) ? 0 : -1;
}

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthFree(
        JNIEnv *env, jobject) {
    SynthManager::freeInstance();
}

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthNoteOn(
        JNIEnv *env, jobject, int note, int velocity) {
    SynthManager::getInstance()->noteOn(note, velocity);
}

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthNoteOff(
        JNIEnv *env, jobject, int note) {
    SynthManager::getInstance()->noteOff(note);
}

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthCC(
        JNIEnv *env, jobject, int controller, int value) {
    SynthManager::getInstance()->sendCC(controller, value);
}

JNIEXPORT void JNICALL
Java_com_robsonmartins_androidmidisynth_SynthManager_fluidsynthReverb(
        JNIEnv *env, jobject, int level) {
    SynthManager::getInstance()->reverb(level);
}

} // extern "C"
