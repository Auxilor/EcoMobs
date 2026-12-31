package wiki.ecohub.ecomobs.spawners

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.core.Eco
import wiki.ecohub.ecomobs.api.spawner.SpawnersManager
import wiki.ecohub.ecomobs.spawners.integration.SpawnerArgParser
import wiki.ecohub.ecomobs.spawners.integration.SpawnerBlock
import wiki.ecohub.ecomobs.spawners.integration.SpawnerBlockArgParser
import wiki.ecohub.ecomobs.spawners.service.SpawnerAnimations
import wiki.ecohub.ecomobs.spawners.service.SpawnerAttributes
import wiki.ecohub.ecomobs.spawners.service.SpawnerData
import wiki.ecohub.ecomobs.spawners.service.SpawnerDefaults
import wiki.ecohub.ecomobs.spawners.service.SpawnerLookupArguments
import wiki.ecohub.ecomobs.spawners.service.VanillaSpawnerDefaults
import wiki.ecohub.game.item.FastItemStack

class SpawnerArgParserTest {
    companion object {
        private val eco = mockk<Eco>(relaxed = true)

        @JvmStatic
        @BeforeAll
        fun stubEco() {
            mockkObject(Eco)
            every { Eco.get() } returns eco
            every { eco.createNamespacedKey(any(), any()) } answers {
                NamespacedKey(firstArg<String>(), secondArg<String>())
            }
        }

        @JvmStatic
        @AfterAll
        fun unstubEco() {
            unmockkObject(Eco)
        }
    }

    private val defaults = mockk<VanillaSpawnerDefaults> {
        every { values() } returns SpawnerDefaults.values.copy(delayMin = 100, delayMax = 400, pickup = "silk_touch")
    }
    private val config = mockk<Config>(relaxed = true) {
        every { getSubsection("spawner-animations").getKeys(false) } returns listOf("flame")
    }
    private val animations = SpawnerAnimations { config }
    private val arguments = SpawnerLookupArguments(SpawnerAttributes(mockk(relaxed = true), animations), defaults)
    private val parser = SpawnerArgParser(arguments)

    @Test
    fun `arguments are written back`() {
        val item = spawner()
        val lookup = "delay:100:200 radius:8 player-radius:32 count:6 max-nearby:20 " +
            "pickup:silk_touch explosion-proof no-ai particle:flame stack-size:8"

        assertNotNull(parser.parseArguments(lookup.split(" ").toTypedArray(), item))
        assertEquals(lookup, parser.serializeBack(item))
    }

    @Test
    fun `given attributes are matched`() {
        val predicate = parser.parseArguments(arrayOf("count:6"), spawner())!!

        assertTrue(predicate.test(spawner { it.spawnCount = 6 }))
        assertTrue(
            predicate.test(
                spawner { data ->
                    data.spawnCount = 6
                    data.noAI = true
                }
            )
        )
        assertFalse(predicate.test(spawner()))
    }

    @Test
    fun `invalid arguments are ignored`() {
        val item = spawner()

        val invalid = arrayOf("count:0", "delay:200:100", "delay:5", "particle:missing", "sharpness:5")

        assertNull(parser.parseArguments(invalid, item))
        assertNull(parser.serializeBack(item))
    }

    @Test
    fun `flags can be turned off`() {
        val predicate = parser.parseArguments(arrayOf("no-ai:false"), spawner())!!

        assertTrue(predicate.test(spawner()))
        assertFalse(predicate.test(spawner { it.noAI = true }))
    }

    @Test
    fun `other items are left alone`() {
        assertNull(parser.parseArguments(arrayOf("count:6"), stack(Material.SPAWNER)))
        assertNull(parser.parseArguments(arrayOf("count:6"), stack(Material.STONE)))
    }

    @Test
    fun `adopted spawners keep values`() {
        assertEquals("delay:100:400 pickup:silk_touch", parser.serializeBack(spawner { it.isAdopted = true }))
    }

    @Test
    fun `blocks take the arguments`() {
        val spawners = mockk<SpawnersManager> { every { createItem("zombie") } returns spawner() }
        val blockParser = SpawnerBlockArgParser(arguments, spawners, mockk())
        val block = SpawnerBlock(mockk(relaxed = true), mobId = "zombie", mockk())
        val result = blockParser.parseCustomArguments(arrayOf("count:6", "radius:0"), block)!!

        assertTrue(result.test.test(placed { it.spawnCount = 6 }))
        assertFalse(result.test.test(placed()))
        assertNull(blockParser.parseCustomArguments(arrayOf("radius:0"), block))
    }

    private fun placed(edit: (SpawnerData) -> Unit = {}): Block {
        val container = container()
        val data = SpawnerData(container)
        data.mob = "zombie"
        edit(data)
        val spawnerState = mockk<CreatureSpawner> { every { persistentDataContainer } returns container }

        return mockk<Block> { every { state } returns spawnerState }
    }

    private fun spawner(edit: (SpawnerData) -> Unit = {}): ItemStack = stack(Material.SPAWNER) { data ->
        data.mob = "zombie"
        edit(data)
    }

    private fun stack(material: Material, edit: (SpawnerData) -> Unit = {}): ItemStack {
        val container = container()
        edit(SpawnerData(container))
        val meta = mockk<ItemMeta> { every { persistentDataContainer } returns container }
        val item = mockk<ItemStack>(relaxed = true) {
            every { type } returns material
            every { itemMeta } returns meta
        }
        val fast = mockk<FastItemStack> { every { persistentDataContainer } returns container }
        every { eco.createFastItemStack(item) } returns fast
        return item
    }

    private fun container(): PersistentDataContainer {
        val values = mutableMapOf<NamespacedKey, Any>()

        return mockk<PersistentDataContainer> {
            every { get(any(), any<PersistentDataType<Any, Any>>()) } answers { values[firstArg<NamespacedKey>()] }
            every { has(any(), any<PersistentDataType<Any, Any>>()) } answers {
                firstArg<NamespacedKey>() in values
            }
            every { set(any(), any<PersistentDataType<Any, Any>>(), any()) } answers {
                values[firstArg<NamespacedKey>()] = thirdArg<Any>()
            }
            every { remove(any<NamespacedKey>()) } answers { values.remove(firstArg<NamespacedKey>()) }
        }
    }
}
