package com.myhealth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `parseMarkdownBlocks parses headings bullets numbered lists and paragraphs`() {
        val md = """
            ## Resumo do dia
            - Passos acima da meta
            1. Treino de força moderado
            2. Dormir 30 min mais cedo

            Mantenha a hidratação.
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(5, blocks.size)
        assertEquals(MarkdownBlock.Heading(2, "Resumo do dia"), blocks[0])
        assertEquals(MarkdownBlock.BulletItem("Passos acima da meta"), blocks[1])
        assertEquals(MarkdownBlock.NumberedItem("1.", "Treino de força moderado"), blocks[2])
        assertEquals(MarkdownBlock.NumberedItem("2.", "Dormir 30 min mais cedo"), blocks[3])
        assertEquals(MarkdownBlock.Paragraph("Mantenha a hidratação."), blocks[4])
    }

    @Test
    fun `parseInlineMarkdown parses bold italic code and unclosed delimiters`() {
        val spans = parseInlineMarkdown("Texto **negrito**, *itálico*, `120 bpm` e **aberto")
        assertTrue(spans.any { it == InlineSpan("negrito", InlineStyle.BOLD) })
        assertTrue(spans.any { it == InlineSpan("itálico", InlineStyle.ITALIC) })
        assertTrue(spans.any { it == InlineSpan("120 bpm", InlineStyle.CODE) })
        assertTrue(spans.any { it == InlineSpan(" e **aberto", InlineStyle.NORMAL) })
    }
}
