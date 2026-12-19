package id.gulamacro.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchingModelsTest {

    private val models = listOf("large", "large-2", "small")

    @Test
    fun `typing narrows the list`() = assertEquals(listOf("large", "large-2"), matchingModels(models, "LAR"))

    @Test
    fun `a chosen model does not hide the others`() = assertEquals(models, matchingModels(models, "large"))
}
