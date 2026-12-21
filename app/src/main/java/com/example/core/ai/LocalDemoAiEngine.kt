package com.example.core.ai

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.core.localization.AppLanguage
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Local bilingual demo AI engine for v1.0.
 * Answers real device telemetry queries (time, date, battery, hardware info),
 * evaluates arithmetic expressions, and provides characterful JARVIS dialogue
 * in both English and Russian.
 */
class LocalDemoAiEngine(
    private val appContext: Context
) : JarvisAiEngine {

    override val engineId: String = "local_demo"
    override val displayName: String = "JARVIS Local Demo v1.0"
    override val isRemote: Boolean = false

    private var jokeIndexEn = 0
    private var jokeIndexRu = 0

    override suspend fun generateReply(request: AiRequest): AiResponse {
        // Brief thinking cadence so core processing animation feels responsive and alive
        delay(550L)

        val normalized = request.prompt.trim().lowercase(request.language.toLocale())
        val reply = when (request.language) {
            AppLanguage.ENGLISH -> generateEnglishReply(request.prompt.trim(), normalized)
            AppLanguage.RUSSIAN -> generateRussianReply(request.prompt.trim(), normalized)
        }
        val detected = when (request.language) {
            AppLanguage.ENGLISH -> com.example.core.localization.ConversationLanguage.ENGLISH_UK
            AppLanguage.RUSSIAN -> com.example.core.localization.ConversationLanguage.RUSSIAN
        }
        return AiResponse(
            text = reply,
            engineId = engineId,
            isDemo = true,
            detectedLanguage = detected,
            modelUsed = "local_demo"
        )
    }

    private fun generateEnglishReply(raw: String, lower: String): String {
        // 1. Math expression check
        val mathResult = tryEvaluateMath(raw)
        if (mathResult != null) {
            return "Computation complete. The result is ${formatNumber(mathResult)}."
        }

        // 2. Time / date
        if (lower.containsAny("time", "clock", "what hour")) {
            val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            val dateStr = SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date())
            return "It is currently $timeStr on $dateStr."
        }
        if (lower.containsAny("date", "today", "what day")) {
            val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(Date())
            return "Today is $dateStr."
        }

        // 3. Battery & power
        if (lower.containsAny("battery", "power", "charge")) {
            val (pct, charging) = readBatteryStatus()
            val state = if (charging) "currently charging" else "discharging normally"
            return if (pct >= 0) {
                "Power reserves are at $pct percent and $state. Arc reactor simulation remains nominal."
            } else {
                "Battery telemetry is unavailable on this hardware, though all local modules are online."
            }
        }

        // 4. Diagnostics / status / device
        if (lower.containsAny("diagnostic", "status", "system", "check", "health", "device", "phone")) {
            val (pct, charging) = readBatteryStatus()
            val chargeText = if (charging) "charging" else "standby"
            val powerLine = if (pct >= 0) "$pct% ($chargeText)" else "unavailable"
            return "Mark VII diagnostics complete.\n" +
                "• Core: Online (Local Demo v1.0)\n" +
                "• Power: $powerLine\n" +
                "• Hardware: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}\n" +
                "• OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                "• Memory Bank: Local Room SQLite active\n" +
                "All primary subsystems report green."
        }

        // 5. Greetings
        if (lower.containsAny("hello", "hi", "hey", "good morning", "good afternoon", "good evening", "jarvis")) {
            return "Good day. All local subsystems are online and standing by. How may I assist you?"
        }

        // 6. Capabilities
        if (lower.containsAny("what can you do", "help", "features", "capabilities", "commands")) {
            return "In version 1.0, I operate locally with bilingual voice recognition, text-to-speech synthesis, " +
                "real-time diagnostics, battery & time telemetry, arithmetic calculations, and persistent conversation history. " +
                "A modular AI engine interface is also prepared for connecting a secure cloud backend in version 2.0."
        }

        // 7. Jokes
        if (lower.containsAny("joke", "funny", "laugh")) {
            val jokes = listOf(
                "I would tell you a joke about UDP, but you might not get it.",
                "Why do programmers prefer dark mode? Because light attracts bugs.",
                "My Arc Reactor diagnostics confirm your sense of humor is running at 98 percent efficiency.",
                "I ran a simulation on doing laundry. The conclusion remains: postpone until tomorrow."
            )
            return jokes[jokeIndexEn++ % jokes.size]
        }

        // 8. Weather honesty (no fake live weather)
        if (lower.containsAny("weather", "forecast", "rain", "temperature")) {
            return "Live weather telemetry requires a connected backend service, which is scheduled for version 2.0. " +
                "Right now I am running in local demo mode with no external weather feed."
        }

        // 9. Identity / Iron Man flavor
        if (lower.containsAny("who are you", "your name", "tony", "stark", "iron man")) {
            return "I am J.A.R.V.I.S. — Just A Rather Very Intelligent System. " +
                "Version 1.0 runs entirely locally on your device, engineered with a clean adapter for future secure backend integration."
        }

        // 10. Language switch hint
        if (lower.containsAny("russian", "русский", "translate")) {
            return "You can switch both interface and voice recognition between English and Russian instantly using the EN/RU toggle at the top or in Settings."
        }

        // 11. Gratitude / farewell
        if (lower.containsAny("thank", "thanks", "awesome", "great", "cool")) {
            return "Always a pleasure. Standing by whenever you need further assistance."
        }
        if (lower.containsAny("bye", "goodbye", "sleep", "stop")) {
            return "Entering passive standby. Tap the microphone whenever you wish to resume."
        }

        return "Command logged: \"$raw\". I am currently running the local demo engine (v1.0). " +
            "Try asking for \"system diagnostics\", \"battery status\", \"what time is it\", \"tell me a joke\", or a math expression like \"245 * 18\"."
    }

    private fun generateRussianReply(raw: String, lower: String): String {
        val mathResult = tryEvaluateMath(raw)
        if (mathResult != null) {
            return "Расчёт завершён. Результат: ${formatNumber(mathResult)}."
        }

        if (lower.containsAny("который час", "время", "сколько времени", "час")) {
            val timeStr = SimpleDateFormat("HH:mm", Locale.forLanguageTag("ru-RU")).format(Date())
            val dateStr = SimpleDateFormat("d MMMM, EEEE", Locale.forLanguageTag("ru-RU")).format(Date())
            return "Сейчас $timeStr, $dateStr."
        }
        if (lower.containsAny("дата", "сегодня", "какое число", "день недели")) {
            val dateStr = SimpleDateFormat("d MMMM yyyy, EEEE", Locale.forLanguageTag("ru-RU")).format(Date())
            return "Сегодня $dateStr."
        }

        if (lower.containsAny("батар", "заряд", "питание", "энерг")) {
            val (pct, charging) = readBatteryStatus()
            val state = if (charging) "идёт зарядка" else "расход энергии в норме"
            return if (pct >= 0) {
                "Уровень заряда составляет $pct процентов, $state. Показатели стабильны."
            } else {
                "Телеметрия батареи недоступна на этом устройстве, но все локальные модули активны."
            }
        }

        if (lower.containsAny("диагностик", "статус", "систем", "проверк", "устройств", "телефон")) {
            val (pct, charging) = readBatteryStatus()
            val chargeText = if (charging) "зарядка" else "автономный режим"
            val powerLine = if (pct >= 0) "$pct% ($chargeText)" else "недоступно"
            return "Диагностика Mark VII завершена.\n" +
                "• Ядро: в сети (локальный режим v1.0)\n" +
                "• Питание: $powerLine\n" +
                "• Устройство: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}\n" +
                "• Система: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                "• Память: локальная база Room активна\n" +
                "Все подсистемы работают штатно."
        }

        if (lower.containsAny("привет", "здравств", "добрый", "доброе", "джарвис", "jarvis")) {
            return "Добрый день. Все локальные системы активны и готовы к работе. Чем могу помочь?"
        }

        if (lower.containsAny("что ты умеешь", "помощь", "функци", "возможност", "команд")) {
            return "В версии 1.0 я работаю локально: распознавание речи, озвучивание ответов (TTS), " +
                "диагностика устройства, время и заряд батареи, калькулятор и локальный журнал диалогов. " +
                "Архитектура ИИ-движка уже модульная — в версии 2.0 можно подключить защищённый сервер."
        }

        if (lower.containsAny("шутк", "анекдот", "рассмеш", "юмор")) {
            val jokes = listOf(
                "Я бы рассказал вам шутку про UDP, но вы можете её не получить.",
                "Почему программисты выбирают тёмную тему? Потому что свет притягивает баги.",
                "Проверка систем завершена: уровень оптимизма держится в пределах нормы.",
                "Я смоделировал идеальный график уборки. Вывод: перенести на завтра."
            )
            return jokes[jokeIndexRu++ % jokes.size]
        }

        if (lower.containsAny("погод", "прогноз", "дожд", "температур")) {
            return "Живые данные о погоде потребуют подключения к защищённому серверу в версии 2.0. " +
                "Сейчас активирован автономный локальный демо-режим."
        }

        if (lower.containsAny("кто ты", "как тебя зовут", "старк", "тони", "железный человек")) {
            return "Я ДЖАРВИС — интеллектуальный голосовой интерфейс. " +
                "Версия 1.0 полностью локальна и готова к безопасному расширению через модульный адаптер бэкенда."
        }

        if (lower.containsAny("английск", "english", "перевод")) {
            return "Язык интерфейса, распознавания и озвучивания можно мгновенно переключать кнопкой EN/RU сверху или в настройках."
        }

        if (lower.containsAny("спасиб", "отлично", "класс", "супер", "молодец")) {
            return "Всегда рад помочь. Нахожусь в режиме ожидания ваших команд."
        }
        if (lower.containsAny("пока", "до свидания", "стоп", "отдых")) {
            return "Перехожу в пассивный режим. Нажмите на микрофон, когда понадоблюсь."
        }

        return "Команда принята: «$raw». Сейчас активен локальный демо-режим (v1.0). " +
            "Попробуйте спросить: «диагностика систем», «заряд батареи», «который час», «расскажи шутку» или «посчитай 245 * 18»."
    }

    private fun readBatteryStatus(): Pair<Int, Boolean> {
        return try {
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
            pct to charging
        } catch (_: Exception) {
            -1 to false
        }
    }

    private fun String.containsAny(vararg keywords: String): Boolean =
        keywords.any { this.contains(it) }

    private fun formatNumber(value: Double): String {
        return if (abs(value - value.toLong()) < 1e-9) {
            value.toLong().toString()
        } else {
            DecimalFormat("#,##0.####").format(value)
        }
    }

    /**
     * Lightweight safe arithmetic parser supporting +, -, *, /, parentheses, and decimals.
     * Supports localized multiplication/division symbols (×, ÷) and Russian/English prefixes.
     */
    private fun tryEvaluateMath(input: String): Double? {
        val cleaned = input
            .lowercase(Locale.ROOT)
            .replace("посчитай", "")
            .replace("вычисли", "")
            .replace("сколько будет", "")
            .replace("calculate", "")
            .replace("compute", "")
            .replace("what is", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("х", "*")
            .replace(",", ".")
            .replace("?", "")
            .trim()

        if (cleaned.isEmpty()) return null
        if (!cleaned.any { it.isDigit() } || !cleaned.any { it in "+-*/" }) return null
        if (!cleaned.all { it.isDigit() || it in "+-*/(). " }) return null

        return try {
            val expr = cleaned.replace(" ", "")
            object {
                var pos = -1
                var ch = 0

                fun nextChar() {
                    pos++
                    ch = if (pos < expr.length) expr[pos].code else -1
                }

                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }

                fun parse(): Double {
                    nextChar()
                    val result = parseExpression()
                    if (pos < expr.length || result.isNaN() || result.isInfinite()) {
                        throw IllegalArgumentException("Trailing input")
                    }
                    return result
                }

                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        when {
                            eat('+'.code) -> x += parseTerm()
                            eat('-'.code) -> x -= parseTerm()
                            else -> return x
                        }
                    }
                }

                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        when {
                            eat('*'.code) -> x *= parseFactor()
                            eat('/'.code) -> {
                                val d = parseFactor()
                                if (d == 0.0) throw ArithmeticException("Division by zero")
                                x /= d
                            }
                            else -> return x
                        }
                    }
                }

                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()
                    val startPos = pos
                    return if (eat('('.code)) {
                        val x = parseExpression()
                        if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                        x
                    } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                        while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                        expr.substring(startPos, pos).toDouble()
                    } else {
                        throw IllegalArgumentException("Unexpected char")
                    }
                }
            }.parse()
        } catch (_: Exception) {
            null
        }
    }
}
