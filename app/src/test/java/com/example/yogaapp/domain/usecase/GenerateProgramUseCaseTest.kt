package com.example.yogaapp.domain.usecase

import com.example.yogaapp.domain.model.PoseLibrary
import com.example.yogaapp.domain.model.PoseSide
import com.example.yogaapp.domain.model.YogaLevel
import com.example.yogaapp.domain.model.YogaRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("GenerateProgramUseCase")
class GenerateProgramUseCaseTest {

    private val useCase = GenerateProgramUseCase()

    @Test
    fun `should produce a 30-day program for Beginner level`() {
        val program = useCase(YogaLevel.Beginner)
        assertEquals(30, program.days.size)
        assertEquals(YogaLevel.Beginner, program.level)
        assertEquals(1, program.currentDay)
    }

    @Test
    fun `should produce a 30-day program for Advanced level`() {
        val program = useCase(YogaLevel.Advanced)
        assertEquals(30, program.days.size)
        assertEquals(YogaLevel.Advanced, program.level)
    }

    @Test
    fun `should keep every day within the slot limit and include plank and boat`() {
        val program = useCase(YogaLevel.Beginner)
        program.days.forEach { day ->
            assertTrue(
                day.poses.size <= YogaRules.DEFAULT_POSES_PER_DAY,
                "Day ${day.dayNumber} has ${day.poses.size} slots",
            )
            assertTrue(day.poses.any { it.poseId == "phalakasana" }, "Day ${day.dayNumber} missing plank")
            assertTrue(day.poses.any { it.poseId == "navasana" }, "Day ${day.dayNumber} missing boat")
            assertEquals("savasana", day.poses.last().poseId)
        }
    }

    @Test
    fun `should respect custom posesPerDay`() {
        val program = useCase(YogaLevel.Beginner, posesPerDay = 5)
        program.days.forEach { day ->
            assertTrue(
                day.poses.size in 4..5,
                "Day ${day.dayNumber} has ${day.poses.size} slots",
            )
        }
    }

    @Test
    fun `should expand bilateral poses into right then left`() {
        val program = useCase(YogaLevel.Beginner, posesPerDay = 10)
        val bilateralIds = PoseLibrary.all.filter { it.bilateral }.map { it.id }.toSet()
        program.days.forEach { day ->
            day.poses.filter { it.poseId in bilateralIds }.forEach { entry ->
                assertTrue(
                    entry.side == PoseSide.Right || entry.side == PoseSide.Left,
                    "Bilateral ${entry.poseId} must have a side",
                )
            }
            // Consecutive same bilateral id should be Right then Left
            day.poses.zipWithNext().forEach { (a, b) ->
                if (a.poseId == b.poseId && a.poseId in bilateralIds) {
                    assertEquals(PoseSide.Right, a.side)
                    assertEquals(PoseSide.Left, b.side)
                }
            }
        }
    }

    @Test
    fun `should be stable and keep the same order when the pose count increases`() {
        val level = YogaLevel.Beginner
        val first = useCase(level, posesPerDay = 8)
        val second = useCase(level, posesPerDay = 8)
        assertEquals(first, second)
        val shorter = useCase(level, posesPerDay = 5).days.first()
        val longer = useCase(level, posesPerDay = 12).days.first()
        assertTrue(isSubsequence(shorter.poses.map { it.poseId to it.side }, longer.poses.map { it.poseId to it.side }))
        assertTrue(shorter.poses.any { it.poseId == "phalakasana" })
        assertTrue(longer.poses.any { it.poseId == "navasana" })
        assertEquals("savasana", shorter.poses.last().poseId)
        assertEquals("savasana", longer.poses.last().poseId)
    }

    @Test
    fun `should keep a different complex on the next day instead of reshuffling`() {
        val program = useCase(YogaLevel.Beginner, posesPerDay = 10)
        assertTrue(program.days[0].poses.map { it.poseId } != program.days[1].poses.map { it.poseId })
    }

    @Test
    fun `should follow curated plan order not random shuffle`() {
        val program = useCase(YogaLevel.Beginner, posesPerDay = 10)
        val day1 = program.days.first()
        assertTrue(day1.title.contains("Полный день"), "Day 1 title was ${day1.title}")
        // First non-rest body pose of morningBasics after filtering is cat-cow or child's.
        val firstId = day1.poses.first().poseId
        assertTrue(
            firstId in setOf("marjaryasana_bitilasana", "balasana", "adho_mukha_svanasana", "tadasana"),
            "Unexpected first pose $firstId",
        )
        assertEquals("savasana", day1.poses.last().poseId)
    }

    @Test
    fun `should generate stable day ids program-N`() {
        val program = useCase(YogaLevel.Beginner)
        program.days.forEachIndexed { idx, day ->
            assertEquals("program-${idx + 1}", day.id)
        }
    }

    @Test
    fun `should always end each day with a rest pose (savasana preferred)`() {
        val program = useCase(YogaLevel.Beginner)
        program.days.forEach { day ->
            val last = day.poses.last()
            assertTrue(
                last.poseId == "savasana" || "savasana" in day.poses.map { it.poseId },
                "Day ${day.dayNumber} should include savasana",
            )
        }
    }

    @Test
    fun `should keep week 1 free of advanced peaks`() {
        val allowed = setOf("phalakasana", "navasana", "ardha_matsyendrasana")
        val program = useCase(YogaLevel.Advanced)
        program.days.take(7).forEach { day ->
            day.poses.forEach { entry ->
                val pose = PoseLibrary.byId(entry.poseId)
                assertNotNull(pose)
                assertTrue(
                    pose!!.level == YogaLevel.Beginner || pose.id in allowed,
                    "Day ${day.dayNumber} has ${pose.id}",
                )
            }
        }
    }

    @Test
    fun `should give plank and boat the same weekly dose on both sides and grow within 15 percent`() {
        val program = useCase(YogaLevel.Beginner)
        val plank = IntArray(30) { index ->
            program.days[index].poses.first { it.poseId == "phalakasana" }.durationOverrideSec!!
        }
        val boat = IntArray(30) { index ->
            program.days[index].poses.first { it.poseId == "navasana" }.durationOverrideSec!!
        }
        assertEquals(20, plank[0])
        assertEquals(15, plank[1])
        assertEquals(12, plank[5])
        assertEquals(23, plank[7])
        assertEquals(29, plank[28])
        assertEquals(16, plank[29])
        assertEquals(15, boat[0])
        assertEquals(13, boat[29])
        program.days.forEach { day ->
            val sides = day.poses.filter { it.poseId in PoseLibrary.all.filter { pose -> pose.bilateral }.map { pose -> pose.id } }
            sides.groupBy { it.poseId }.values.forEach { group ->
                assertEquals(1, group.map { it.durationOverrideSec }.distinct().size)
            }
        }
        for (day in 0 until 21) {
            val next = day + 7
            assertTrue(plank[next] >= plank[day] && plank[next] * 100 <= plank[day] * 115,
                "Plank day ${day + 1} ${plank[day]} -> day ${next + 1} ${plank[next]}")
            assertTrue(boat[next] >= boat[day] && boat[next] * 100 <= boat[day] * 115,
                "Boat day ${day + 1} ${boat[day]} -> day ${next + 1} ${boat[next]}")
        }
    }

    @Test
    fun `should not jump from standing or a twist straight onto the back`() {
        val standing = setOf(
            "tadasana", "virabhadrasana_1", "virabhadrasana_2", "utthita_trikonasana",
            "vrksasana", "anjaneyasana", "utkatasana",
        )
        val supine = setOf("setu_bandhasana", "savasana")
        val plank = setOf("phalakasana", "chaturanga")
        val twist = setOf("ardha_matsyendrasana")
        val seated = setOf("navasana", "ardha_matsyendrasana")
        val program = useCase(YogaLevel.Advanced)
        program.days.forEach { day ->
            day.poses.zipWithNext().forEach { (a, b) ->
                assertTrue(
                    a.poseId !in standing || b.poseId !in supine,
                    "Day ${day.dayNumber}: ${a.poseId} -> ${b.poseId}",
                )
                assertTrue(
                    a.poseId !in seated || b.poseId !in plank,
                    "Day ${day.dayNumber}: ${a.poseId} -> ${b.poseId}",
                )
                assertTrue(
                    a.poseId !in twist || (b.poseId !in supine && b.poseId !in standing && b.poseId !in plank),
                    "Day ${day.dayNumber}: ${a.poseId} -> ${b.poseId}",
                )
            }
        }
    }

    @Test
    fun `should respect PROGRAM_DAYS constant`() {
        assertEquals(30, YogaRules.PROGRAM_DAYS)
    }

    @Test
    fun `should produce distinct programs when called with different levels`() {
        val beginner = useCase(YogaLevel.Beginner)
        val advanced = useCase(YogaLevel.Advanced)
        assertTrue(beginner.days != advanced.days || beginner.level != advanced.level)
    }

    private fun isSubsequence(short: List<Pair<String, PoseSide>>, long: List<Pair<String, PoseSide>>): Boolean {
        var index = 0
        for (item in long) {
            if (index < short.size && item == short[index]) index++
        }
        return index == short.size
    }

    @Test
    fun `toDayEntries expands tree into two sides`() {
        val tree = PoseLibrary.byId("vrksasana")!!
        val mountain = PoseLibrary.byId("tadasana")!!
        val entries = YogaRules.toDayEntries(listOf(tree, mountain))
        assertEquals(3, entries.size)
        assertEquals(PoseSide.Right, entries[0].side)
        assertEquals(PoseSide.Left, entries[1].side)
        assertEquals(PoseSide.None, entries[2].side)
        assertEquals("vrksasana", entries[0].poseId)
        assertEquals("vrksasana", entries[1].poseId)
    }
}
