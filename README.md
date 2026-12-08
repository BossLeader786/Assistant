# Assistant

Offline personal AI for Android. Primary language: Hinglish.

## Approved interface
Minimal full-screen chat, sidebar with history and search, new chat, composer with attachments, microphone and send, voice mode, and settings for memory, model, language, permissions and theme. No bottom navigation or device dashboard.

## Architecture target
Kotlin, Jetpack Compose, native Android APIs, llama.cpp JNI, local SQLite memory, offline speech recognition and synthesis. Device actions use validated native tools; destructive actions require confirmation. No root or cloud AI API.

## Status
Design approved. Native implementation, APK build, runtime integration, voice accuracy and performance testing are pending. The Termux prototype is not included in this repository. Do not commit model weights, API keys or personal data.
