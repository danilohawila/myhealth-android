package com.myhealth.app.data.local

object ProfileOptions {
    const val GOAL_LOSE_FAT = "lose_fat"
    const val GOAL_GAIN_MUSCLE = "gain_muscle"
    const val GOAL_CONDITIONING = "conditioning"
    const val GOAL_GENERAL_HEALTH = "general_health"

    const val CHECKIN_WELL_RESTED = "well_rested"
    const val CHECKIN_TIRED = "tired"
    const val CHECKIN_SORE = "sore"
    const val CHECKIN_STRESSED = "stressed"

    fun normalizeGoal(raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.lowercase()) {
            "", GOAL_GENERAL_HEALTH, "saúde geral", "general health" ->
                if (trimmed.isEmpty()) "" else GOAL_GENERAL_HEALTH
            GOAL_LOSE_FAT, "perder gordura", "lose fat" -> GOAL_LOSE_FAT
            GOAL_GAIN_MUSCLE, "ganhar massa", "gain muscle" -> GOAL_GAIN_MUSCLE
            GOAL_CONDITIONING, "condicionamento", "conditioning" -> GOAL_CONDITIONING
            else -> trimmed
        }
    }

    fun normalizeCheckInTag(raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.lowercase()) {
            CHECKIN_WELL_RESTED, "bem disposto", "well rested" -> CHECKIN_WELL_RESTED
            CHECKIN_TIRED, "cansado", "tired" -> CHECKIN_TIRED
            CHECKIN_SORE, "dor muscular", "soreness" -> CHECKIN_SORE
            CHECKIN_STRESSED, "estressado", "stressed" -> CHECKIN_STRESSED
            else -> trimmed
        }
    }

    fun formatGoalForPrompt(code: String, ptBr: Boolean): String = when (normalizeGoal(code)) {
        GOAL_LOSE_FAT -> if (ptBr) "Perder gordura" else "Lose fat"
        GOAL_GAIN_MUSCLE -> if (ptBr) "Ganhar massa" else "Gain muscle"
        GOAL_CONDITIONING -> if (ptBr) "Condicionamento" else "Conditioning"
        GOAL_GENERAL_HEALTH -> if (ptBr) "Saúde geral" else "General health"
        else -> code
    }

    fun formatCheckInForPrompt(code: String, ptBr: Boolean): String = when (normalizeCheckInTag(code)) {
        CHECKIN_WELL_RESTED -> if (ptBr) "Bem disposto" else "Well rested"
        CHECKIN_TIRED -> if (ptBr) "Cansado" else "Tired"
        CHECKIN_SORE -> if (ptBr) "Dor muscular" else "Soreness"
        CHECKIN_STRESSED -> if (ptBr) "Estressado" else "Stressed"
        else -> code
    }
}
