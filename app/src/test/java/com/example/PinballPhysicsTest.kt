package com.example

import com.example.engine.PinballPhysicsEngine
import com.example.engine.ProceduralTableGenerator
import com.example.model.RelicId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PinballPhysicsTest {

    @Test
    fun `procedural generator creates deterministic escalating floors with bosses every third floor`() {
        val seed = 424242L
        val floor1A = ProceduralTableGenerator.generateFloor(1, seed)
        val floor1B = ProceduralTableGenerator.generateFloor(1, seed)
        val floor2 = ProceduralTableGenerator.generateFloor(2, seed)
        val floor3Boss = ProceduralTableGenerator.generateFloor(3, seed)

        assertEquals(floor1A.biome, floor1B.biome)
        assertEquals(floor1A.layoutName, floor1B.layoutName)
        assertEquals(floor1A.targetScore, floor1B.targetScore)

        assertFalse(floor1A.isBossFloor)
        assertNull(floor1A.bossCore)
        assertTrue(floor2.targetScore > floor1A.targetScore)

        assertTrue(floor3Boss.isBossFloor)
        assertNotNull(floor3Boss.bossCore)
        assertTrue((floor3Boss.bossCore?.maxHp ?: 0) >= 10)
    }

    @Test
    fun `plunger launches ball cleanly out of shooter lane into main playfield and scores`() {
        val table = ProceduralTableGenerator.generateFloor(1, 1337L)
        val engine = PinballPhysicsEngine(
            initialTable = table,
            relicStacks = mapOf(RelicId.AEGIS_POST to 1, RelicId.PLASMA_ARC to 1),
            rng = Random(99L),
        )

        assertTrue(engine.currentSnapshot().ballWaitingInShooter)
        assertTrue(engine.releasePlunger(minCharge = 0.85f))

        var exitedShooter = false
        var totalScore = 0L
        repeat(240) {
            val res = engine.step(1f / 60f)
            totalScore += res.scoreDelta
            if (res.snapshot.balls.any { !it.inShooterLane }) {
                exitedShooter = true
            }
        }

        assertTrue("Ball should exit shooter lane around top arch", exitedShooter)
        assertTrue("Ball should strike bumpers/lanes and score points", totalScore > 0L)
    }

    @Test
    fun `titan flippers relic extends flipper reach and active press rotates flipper`() {
        val table = ProceduralTableGenerator.generateFloor(1, 7L)
        val baseEngine = PinballPhysicsEngine(table, emptyMap())
        val titanEngine = PinballPhysicsEngine(table, mapOf(RelicId.TITAN_FLIPPERS to 2))

        assertTrue(
            titanEngine.currentSnapshot().leftFlipper.length >
                baseEngine.currentSnapshot().leftFlipper.length,
        )

        val restAngle = baseEngine.currentSnapshot().leftFlipper.currentAngleRad
        baseEngine.setLeftFlipperPressed(true)
        repeat(10) { baseEngine.step(1f / 60f) }
        val activeAngle = baseEngine.currentSnapshot().leftFlipper.currentAngleRad
        assertTrue("Left flipper should swing upward when pressed", activeAngle < restAngle)
    }
}
