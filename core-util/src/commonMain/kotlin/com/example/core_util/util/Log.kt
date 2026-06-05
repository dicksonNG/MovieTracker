package com.example.core_util.util

enum class LogLevel { INFO, DEBUG, WARN, ERROR }

object Log {

    fun log(level: LogLevel, tag: String, message: String) {
        val formattedMessage = "[${level.name}] [$tag] -> $message"

        println(formattedMessage)
    }
    fun d(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)
    fun i(tag: String, message: String) = log(LogLevel.INFO, tag, message)
    fun w(tag: String, message: String) = log(LogLevel.WARN, tag, message)
    fun e(tag: String, message: String) = log(LogLevel.ERROR, tag, message)
}