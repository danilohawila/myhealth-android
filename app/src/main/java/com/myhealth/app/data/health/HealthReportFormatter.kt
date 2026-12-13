package com.myhealth.app.data.health

import com.myhealth.app.data.local.ProfileOptions
import java.util.Locale
import kotlin.math.round

object HealthReportFormatter {

    fun formatMarkdownReport(
        payload: HealthContextPayload,
        insights: DerivedInsights,
        profile: UserProfile,
        latestEvaluation: String?,
        locale: Locale = Locale.getDefault()
    ): String {
        val ptBr = locale.language.equals("pt", ignoreCase = true)
        val readiness = HealthInsights.readinessLevel(insights)
        val readinessText = when (readiness) {
            ReadinessLevel.READY -> if (ptBr) "Pronto" else "Ready"
            ReadinessLevel.CAUTION -> if (ptBr) "Atenção" else "Caution"
            ReadinessLevel.RECOVERY -> if (ptBr) "Priorize recuperação" else "Prioritize recovery"
        }

        return buildString {
            appendLine(if (ptBr) "# Relatório MyHealth (${payload.windowDays}d)" else "# MyHealth Report (${payload.windowDays}d)")
            appendLine(if (ptBr) "_Gerado em: ${payload.generatedAtIso}_" else "_Generated at: ${payload.generatedAtIso}_")
            appendLine()

            appendLine(if (ptBr) "## Prontidão: $readinessText" else "## Readiness: $readinessText")
            if (insights.flags.isNotEmpty()) {
                appendLine((if (ptBr) "- Alertas: " else "- Alerts: ") + insights.flags.joinToString(", "))
            }
            insights.restingHr?.deltaPct?.let {
                appendLine((if (ptBr) "- FC Repouso vs base: " else "- Resting HR vs baseline: ") + "${if (it >= 0) "+" else ""}$it%")
            }
            insights.hrvRmssdMs?.deltaPct?.let {
                appendLine((if (ptBr) "- HRV vs base: " else "- HRV vs baseline: ") + "${if (it >= 0) "+" else ""}$it%")
            }
            insights.sleepDebt7dMinutes?.takeIf { it > 0L }?.let { debt ->
                appendLine((if (ptBr) "- Débito de sono (7d): " else "- Sleep debt (7d): ") + "${debt / 60}h${(debt % 60).toString().padStart(2, '0')}m")
            }
            appendLine()

            appendLine(if (ptBr) "## Perfil" else "## Profile")
            profile.age?.let { appendLine(if (ptBr) "- Idade: $it anos" else "- Age: $it years") }
            profile.heightCm?.let { appendLine(if (ptBr) "- Altura: ${it.toInt()} cm" else "- Height: ${it.toInt()} cm") }
            val weight = payload.latestBody?.weightKg
            if (weight != null && profile.heightCm != null && profile.heightCm > 0.0) {
                val hM = profile.heightCm / 100.0
                val bmi = round((weight / (hM * hM)) * 10.0) / 10.0
                appendLine(if (ptBr) "- IMC: $bmi" else "- BMI: $bmi")
            }
            profile.goal?.takeIf { it.isNotBlank() }?.let {
                appendLine((if (ptBr) "- Objetivo: " else "- Goal: ") + ProfileOptions.formatGoalForPrompt(it, ptBr))
            }
            appendLine()

            val today = payload.today
            appendLine(if (ptBr) "## Resumo (${today.date})" else "## Summary (${today.date})")
            appendLine(if (ptBr) "- Passos hoje: ${today.steps} (média ${payload.windowDays}d: ${payload.avgDailySteps})" else "- Steps today: ${today.steps} (${payload.windowDays}d avg: ${payload.avgDailySteps})")
            today.sleep?.let { s ->
                appendLine(if (ptBr) "- Sono: ${s.totalMinutes / 60}h${(s.totalMinutes % 60).toString().padStart(2, '0')}m (Profundo ${s.deepMinutes}m, REM ${s.remMinutes}m)" else "- Sleep: ${s.totalMinutes / 60}h${(s.totalMinutes % 60).toString().padStart(2, '0')}m (Deep ${s.deepMinutes}m, REM ${s.remMinutes}m)")
            }
            today.vitals?.let { v ->
                v.restingHr?.let { appendLine(if (ptBr) "- FC Repouso: $it bpm" else "- Resting HR: $it bpm") }
                v.hrvRmssdMs?.let { appendLine("- HRV: ${it.toInt()} ms") }
                v.avgSpo2Pct?.let { appendLine("- SpO2: ${it.toInt()}%") }
            }
            payload.latestBody?.let { b ->
                val bodyParts = buildList {
                    b.weightKg?.let { add(if (ptBr) "Peso ${it}kg" else "Weight ${it}kg") }
                    b.bodyFatPct?.let { add(if (ptBr) "Gordura ${it}%" else "Body fat ${it}%") }
                    b.leanBodyMassKg?.let { add(if (ptBr) "Massa magra ${it}kg" else "Lean mass ${it}kg") }
                }
                if (bodyParts.isNotEmpty()) {
                    appendLine((if (ptBr) "- Composição corporal: " else "- Body composition: ") + bodyParts.joinToString(" • "))
                }
            }
            appendLine()

            if (!latestEvaluation.isNullOrBlank()) {
                appendLine(if (ptBr) "## Última análise do Coach IA" else "## Latest AI Coach Briefing")
                appendLine(latestEvaluation.trim())
                appendLine()
            }

            appendLine(
                if (ptBr) "_Aviso: relatório informativo de bem-estar pessoal; não substitui avaliação médica._"
                else "_Disclaimer: personal wellness summary only; not medical advice._"
            )
        }.trim()
    }
}
