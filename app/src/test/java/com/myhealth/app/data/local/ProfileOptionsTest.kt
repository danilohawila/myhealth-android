package com.myhealth.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileOptionsTest {
    @Test
    fun `normalizeGoal maps legacy PT-BR and EN strings to stable keys`() {
        assertEquals(ProfileOptions.GOAL_LOSE_FAT, ProfileOptions.normalizeGoal("Perder gordura"))
        assertEquals(ProfileOptions.GOAL_LOSE_FAT, ProfileOptions.normalizeGoal("Lose fat"))
        assertEquals(ProfileOptions.GOAL_GAIN_MUSCLE, ProfileOptions.normalizeGoal("Ganhar massa"))
        assertEquals(ProfileOptions.GOAL_CONDITIONING, ProfileOptions.normalizeGoal("Conditioning"))
        assertEquals(ProfileOptions.GOAL_GENERAL_HEALTH, ProfileOptions.normalizeGoal("Saúde geral"))
        assertEquals("", ProfileOptions.normalizeGoal("   "))
    }

    @Test
    fun `normalizeCheckInTag maps legacy PT-BR and EN strings to stable keys`() {
        assertEquals(ProfileOptions.CHECKIN_WELL_RESTED, ProfileOptions.normalizeCheckInTag("Bem disposto"))
        assertEquals(ProfileOptions.CHECKIN_TIRED, ProfileOptions.normalizeCheckInTag("Tired"))
        assertEquals(ProfileOptions.CHECKIN_SORE, ProfileOptions.normalizeCheckInTag("Dor muscular"))
        assertEquals(ProfileOptions.CHECKIN_STRESSED, ProfileOptions.normalizeCheckInTag("Stressed"))
    }

    @Test
    fun `formatGoalForPrompt and formatCheckInForPrompt respect locale`() {
        assertEquals("Perder gordura", ProfileOptions.formatGoalForPrompt(ProfileOptions.GOAL_LOSE_FAT, ptBr = true))
        assertEquals("Lose fat", ProfileOptions.formatGoalForPrompt(ProfileOptions.GOAL_LOSE_FAT, ptBr = false))
        assertEquals("Cansado", ProfileOptions.formatCheckInForPrompt(ProfileOptions.CHECKIN_TIRED, ptBr = true))
        assertEquals("Tired", ProfileOptions.formatCheckInForPrompt(ProfileOptions.CHECKIN_TIRED, ptBr = false))
    }
}
