package com.verse.music.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeSceneTest {

    @Test fun `every month maps to its meteorological season`() {
        val expected = mapOf(
            12 to ThemeScene.WINTER, 1 to ThemeScene.WINTER, 2 to ThemeScene.WINTER,
            3 to ThemeScene.SPRING, 4 to ThemeScene.SPRING, 5 to ThemeScene.SPRING,
            6 to ThemeScene.SUMMER, 7 to ThemeScene.SUMMER, 8 to ThemeScene.SUMMER,
            9 to ThemeScene.AUTUMN, 10 to ThemeScene.AUTUMN, 11 to ThemeScene.AUTUMN,
        )

        expected.forEach { (month, scene) -> assertEquals(scene, seasonSceneFor(month)) }
    }

    @Test fun `auto follows the date and a manual choice ignores it`() {
        assertEquals(ThemeScene.SUMMER, ThemeScene.AUTO.resolved(month = 7))
        assertEquals(ThemeScene.WINTER, ThemeScene.WINTER.resolved(month = 7))
        assertEquals(ThemeScene.STUDIO, ThemeScene.STUDIO.resolved(month = 1))
    }

    @Test fun `auto only ever resolves to a season`() {
        val seasons = setOf(ThemeScene.WINTER, ThemeScene.SPRING, ThemeScene.SUMMER, ThemeScene.AUTUMN)

        (1..12).forEach { month -> assert(ThemeScene.AUTO.resolved(month) in seasons) }
    }

    @Test fun `persisted names keep their order`() {
        assertEquals(
            listOf("AUTO", "STUDIO", "WINTER", "SPRING", "SUMMER", "AUTUMN", "RAIN", "AURORA", "COSMOS"),
            ThemeScene.entries.map { it.name },
        )
        assertEquals(listOf("ICE", "VIOLET"), WinterTint.entries.map { it.name })
    }
}
