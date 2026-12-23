package androidx.collection.manual

import androidx.collection.MutableIntObjectMap
import androidx.collection.emptyIntObjectMap
import androidx.collection.intObjectMapOf
import androidx.collection.mutableIntObjectMapOf

class IntObjectMapTest : Tests {
    override fun tests(): List<Pair<String, () -> Unit>> = listOf(
        "intObjectMap" to { intObjectMap() },
        "testEmptyIntObjectMap" to { testEmptyIntObjectMap() },
        "intObjectMapFunction" to { intObjectMapFunction() },
        "zeroCapacityHashMap" to { zeroCapacityHashMap() },
        "intObjectMapWithCapacity" to { intObjectMapWithCapacity() },
        "intObjectMapInitFunction" to { intObjectMapInitFunction() },
        "getOrDefault" to { getOrDefault() },
        "put" to { put() },
        "remove" to { remove() },
        "clear" to { clear() },
        "containsKey" to { containsKey() },
        "containsValue" to { containsValue() },
        "size" to { size() },
        "findAfterDeleteKeepsProbingPastTombstone" to { findAfterDeleteKeepsProbingPastTombstone() },
        "findAfterMultipleTombstones" to { findAfterMultipleTombstones() },
        "growThenLookup" to { growThenLookup() },
        "negativeAndBoundaryKeys" to { negativeAndBoundaryKeys() },
        "putOverwriteAndRemoveReturns" to { putOverwriteAndRemoveReturns() },
        "removeThenReinsertKeepsOtherKeys" to { removeThenReinsertKeepsOtherKeys() },
    )

    private fun intObjectMap() {
        val map = MutableIntObjectMap<String>()
        checkEquals(7, map.capacity)
        checkEquals(0, map.size)
    }

    private fun testEmptyIntObjectMap() {
        val map = emptyIntObjectMap<String>()
        checkEquals(0, map.capacity)
        checkEquals(0, map.size)
        checkCondition(map === emptyIntObjectMap<String>())
    }

    private fun intObjectMapFunction() {
        val map = mutableIntObjectMapOf<String>()
        checkEquals(7, map.capacity)
        checkEquals(0, map.size)
    }

    private fun zeroCapacityHashMap() {
        val map = MutableIntObjectMap<String>(0)
        checkEquals(0, map.capacity)
        checkEquals(0, map.size)
    }

    private fun intObjectMapWithCapacity() {
        val map = MutableIntObjectMap<String>(1800)
        checkEquals(4095, map.capacity)
        checkEquals(0, map.size)
    }

    private fun intObjectMapInitFunction() {
        val map1 = intObjectMapOf(1, "World")
        checkEquals(1, map1.size)
        checkEquals("World", map1[1])

        val map2 = intObjectMapOf(1, "World", 2, "Monde")
        checkEquals(2, map2.size)
        checkEquals("World", map2[1])
        checkEquals("Monde", map2[2])
    }

    private fun getOrDefault() {
        val map = intObjectMapOf(1, "Hello")
        checkEquals("Hello", map.getOrDefault(1, "Default"))
        checkEquals("Default", map.getOrDefault(2, "Default"))
    }

    private fun put() {
        val map = MutableIntObjectMap<String>()
        map.put(1, "One")
        checkEquals("One", map[1])
        checkEquals(1, map.size)
        map.put(1, "Uno")
        checkEquals("Uno", map[1])
        checkEquals(1, map.size)
    }

    private fun remove() {
        val map = mutableIntObjectMapOf(1, "One", 2, "Two")
        map.remove(1)
        checkEquals(1, map.size)
        checkCondition(map.containsKey(2))
        checkCondition(!map.containsKey(1))
    }

    private fun clear() {
        val map = mutableIntObjectMapOf(1, "One", 2, "Two")
        map.clear()
        checkEquals(0, map.size)
    }

    private fun containsKey() {
        val map = intObjectMapOf(1, "One")
        checkCondition(map.containsKey(1))
        checkCondition(!map.containsKey(2))
    }

    private fun containsValue() {
        val map = intObjectMapOf(1, "One", 2, "Two")
        checkCondition(map.containsValue("One"))
        checkCondition(!map.containsValue("Three"))
    }

    private fun size() {
        val map = MutableIntObjectMap<String>()
        checkEquals(0, map.size)
        map.put(1, "One")
        checkEquals(1, map.size)
        map.put(2, "Two")
        checkEquals(2, map.size)
        map.remove(1)
        checkEquals(1, map.size)
    }

    /**
     * Lookup must skip Deleted slots and stop only at Empty. These keys all hash
     * to probe start 0. On a capacity-15 table the first group is slots 0-7, so
     * the 9th colliding key is stored in the next group. After one of the first
     * eight keys is removed, that first group has a tombstone and no empty slot;
     * Find still has to continue into the next group to locate the 9th key.
     */
    private fun findAfterDeleteKeepsProbingPastTombstone() {
        val map = MutableIntObjectMap<String>(8)
        checkEquals(15, map.capacity)

        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKey = 152
        for (key in firstGroupKeys) {
            map.put(key, "v$key")
        }
        map.put(overflowKey, "overflow")

        checkEquals(9, map.size)
        checkEquals("overflow", map[overflowKey])
        checkCondition(map.containsKey(overflowKey))

        map.remove(firstGroupKeys[0])
        checkEquals(8, map.size)
        checkCondition(!map.containsKey(firstGroupKeys[0]))

        for (i in 1 until firstGroupKeys.size) {
            val key = firstGroupKeys[i]
            checkEquals("v$key", map[key])
        }
        checkEquals("overflow", map[overflowKey])
        checkCondition(map.containsKey(overflowKey))
        checkEquals("overflow", map.getOrDefault(overflowKey, "missing"))
    }

    private fun findAfterMultipleTombstones() {
        val map = MutableIntObjectMap<String>(8)
        checkEquals(15, map.capacity)

        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKeys = intArrayOf(152, 155, 286)
        for (key in firstGroupKeys) {
            map.put(key, "v$key")
        }
        for (key in overflowKeys) {
            map.put(key, "overflow$key")
        }

        map.remove(0)
        map.remove(134)
        map.remove(143)
        map.remove(149)

        for (key in intArrayOf(131, 137, 140, 146)) {
            checkEquals("v$key", map[key])
        }
        for (key in overflowKeys) {
            checkEquals("overflow$key", map[key])
        }
        checkEquals(null, map[0])
        checkEquals(null, map[134])
    }

    private fun growThenLookup() {
        val map = MutableIntObjectMap<String>()
        for (i in 0 until 200) {
            map.put(i, "v$i")
        }
        checkEquals(200, map.size)
        checkCondition(map.capacity > 15)
        for (i in 0 until 200) {
            checkEquals("v$i", map[i])
        }
        for (i in 0 until 200 step 2) {
            checkEquals("v$i", map.remove(i))
        }
        checkEquals(100, map.size)
        for (i in 0 until 200) {
            if (i % 2 == 0) {
                checkEquals(null, map[i])
            } else {
                checkEquals("v$i", map[i])
            }
        }
        for (i in 200 until 260) {
            map.put(i, "v$i")
        }
        for (i in 1 until 200 step 2) {
            checkEquals("v$i", map[i])
        }
        for (i in 200 until 260) {
            checkEquals("v$i", map[i])
        }
    }

    private fun negativeAndBoundaryKeys() {
        val map = MutableIntObjectMap<String>()
        val keys = intArrayOf(Int.MIN_VALUE, Int.MAX_VALUE, -1, -2, -1000, 0, 1)
        for (key in keys) {
            map.put(key, "v$key")
        }
        checkEquals(keys.size, map.size)
        for (key in keys) {
            checkEquals("v$key", map[key])
        }
        checkEquals("v${Int.MIN_VALUE}", map.remove(Int.MIN_VALUE))
        checkEquals(null, map[Int.MIN_VALUE])
        checkEquals("v${Int.MAX_VALUE}", map[Int.MAX_VALUE])
        checkEquals("v-1", map[-1])
        map.put(Int.MIN_VALUE, "again")
        checkEquals("again", map[Int.MIN_VALUE])
    }

    private fun putOverwriteAndRemoveReturns() {
        val map = MutableIntObjectMap<String>()
        checkEquals(null, map.put(7, "seven"))
        checkEquals("seven", map.put(7, "SEVEN"))
        checkEquals("SEVEN", map[7])
        checkEquals(1, map.size)
        checkEquals("SEVEN", map.remove(7))
        checkEquals(null, map.remove(7))
        checkEquals(0, map.size)
        checkCondition(!map.containsKey(7))
    }

    private fun removeThenReinsertKeepsOtherKeys() {
        val map = MutableIntObjectMap<String>(8)
        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKey = 152
        for (key in firstGroupKeys) {
            map.put(key, "v$key")
        }
        map.put(overflowKey, "overflow")

        checkEquals("v0", map.remove(0))
        map.put(0, "again")
        checkEquals("again", map[0])
        checkEquals("overflow", map[overflowKey])
        for (key in firstGroupKeys) {
            checkCondition(map.containsKey(key))
        }
        checkEquals(9, map.size)
    }
}
