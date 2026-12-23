package androidx.collection.manual

import androidx.collection.MutableIntSet
import androidx.collection.intSetOf
import androidx.collection.mutableIntSetOf

class IntSetTest : Tests {
    override fun tests(): List<Pair<String, () -> Unit>> = listOf(
        "emptyIntSetConstructor" to { emptyIntSetConstructor() },
        "zeroCapacityIntSet" to { zeroCapacityIntSet() },
        "mutableIntSetBuilder" to { mutableIntSetBuilder() },
        "addToIntSet" to { addToIntSet() },
        "addExistingElement" to { addExistingElement() },
        "addAllArray" to { addAllArray() },
        "addAllIntSet" to { addAllIntSet() },
        "remove" to { remove() },
        "removeAllArray" to { removeAllArray() },
        "removeAllIntSet" to { removeAllIntSet() },
        "clear" to { clear() },
        "forEach" to { forEach() },
        "insertManyEntries" to { insertManyEntries() },
        "string" to { string() },
        "findAfterDeleteKeepsProbingPastTombstone" to { findAfterDeleteKeepsProbingPastTombstone() },
        "findAfterMultipleTombstones" to { findAfterMultipleTombstones() },
        "growThenLookup" to { growThenLookup() },
        "negativeAndBoundaryKeys" to { negativeAndBoundaryKeys() },
        "removeThenReinsertKeepsOtherKeys" to { removeThenReinsertKeepsOtherKeys() },
    )

    private fun emptyIntSetConstructor() {
        val set = MutableIntSet()
        checkEquals(7, set.capacity)
        checkEquals(0, set.size)
    }

    private fun zeroCapacityIntSet() {
        val set = MutableIntSet(0)
        checkEquals(0, set.capacity)
        checkEquals(0, set.size)
    }

    private fun mutableIntSetBuilder() {
        val empty = mutableIntSetOf()
        checkEquals(0, empty.size)
        val withElements = mutableIntSetOf(1, 2)
        checkEquals(2, withElements.size)
        checkCondition(1 in withElements)
        checkCondition(2 in withElements)
    }

    private fun addToIntSet() {
        val set = MutableIntSet()
        set += 1
        checkCondition(set.add(2))
        checkEquals(2, set.size)
        val elements = IntArray(2)
        var index = 0
        set.forEach { element -> elements[index++] = element }
        elements.sort()
        checkEquals(1, elements[0])
        checkEquals(2, elements[1])
    }

    private fun addExistingElement() {
        val set = MutableIntSet(12)
        set += 1
        checkCondition(!set.add(1))
        set += 1
        checkEquals(1, set.size)
        checkEquals(1, set.first())
    }

    private fun addAllArray() {
        val set = mutableIntSetOf(1)
        checkCondition(!set.addAll(intArrayOf(1)))
        checkEquals(1, set.size)
        checkCondition(set.addAll(intArrayOf(1, 2)))
        checkEquals(2, set.size)
        checkCondition(2 in set)
    }

    private fun addAllIntSet() {
        val set = mutableIntSetOf(1)
        checkCondition(!set.addAll(mutableIntSetOf(1)))
        checkEquals(1, set.size)
        checkCondition(set.addAll(mutableIntSetOf(1, 2)))
        checkEquals(2, set.size)
        checkCondition(2 in set)
    }

    private fun remove() {
        val set = MutableIntSet()
        checkCondition(!set.remove(1))
        set += 1
        checkCondition(set.remove(1))
        checkEquals(0, set.size)
        set += 1
        set -= 1
        checkEquals(0, set.size)
    }

    private fun removeAllArray() {
        val set = mutableIntSetOf(1, 2)
        checkCondition(!set.removeAll(intArrayOf(3, 5)))
        checkEquals(2, set.size)
        checkCondition(set.removeAll(intArrayOf(3, 1, 5)))
        checkEquals(1, set.size)
        checkCondition((1 in set).not())
    }

    private fun removeAllIntSet() {
        val set = mutableIntSetOf(1, 2)
        checkCondition(!set.removeAll(mutableIntSetOf(3, 5)))
        checkEquals(2, set.size)
        checkCondition(set.removeAll(mutableIntSetOf(3, 1, 5)))
        checkEquals(1, set.size)
        checkCondition((1 in set).not())
    }

    private fun clear() {
        val set = MutableIntSet()
        for (i in 0 until 32) {
            set += i
        }
        val capacity = set.capacity
        set.clear()
        checkEquals(0, set.size)
        checkEquals(capacity, set.capacity)
    }

    private fun forEach() {
        for (i in 0..48) {
            val set = MutableIntSet()
            for (j in 0 until i) {
                set += j
            }
            val elements = IntArray(i)
            var index = 0
            set.forEach { element -> elements[index++] = element }
            elements.sort()
            index = 0
            elements.forEach { element ->
                checkEquals(element, index)
                index++
            }
        }
    }

    private fun insertManyEntries() {
        val set = MutableIntSet()
        for (i in 0 until 1700) {
            set += i
        }
        checkEquals(1700, set.size)
    }

    private fun string() {
        val set = MutableIntSet()
        checkEquals("[]", set.toString())
        set += 1
        set += 5
        val s = set.toString()
        checkCondition(s == "[1, 5]" || s == "[5, 1]")
    }

    /**
     * Lookup must skip Deleted slots and stop only at Empty. These elements all
     * hash to probe start 0. On a capacity-15 table the first group is slots 0-7,
     * so the 9th colliding element is stored in the next group. After one of the
     * first eight elements is removed, that first group has a tombstone and no
     * empty slot; Find still has to continue into the next group.
     */
    private fun findAfterDeleteKeepsProbingPastTombstone() {
        val set = MutableIntSet(8)
        checkEquals(15, set.capacity)

        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKey = 152
        for (key in firstGroupKeys) {
            checkCondition(set.add(key))
        }
        checkCondition(set.add(overflowKey))

        checkEquals(9, set.size)
        checkCondition(overflowKey in set)

        checkCondition(set.remove(firstGroupKeys[0]))
        checkEquals(8, set.size)
        checkCondition(firstGroupKeys[0] !in set)

        for (i in 1 until firstGroupKeys.size) {
            checkCondition(firstGroupKeys[i] in set)
        }
        checkCondition(overflowKey in set)
    }

    private fun findAfterMultipleTombstones() {
        val set = MutableIntSet(8)
        checkEquals(15, set.capacity)

        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKeys = intArrayOf(152, 155, 286)
        for (key in firstGroupKeys) {
            set += key
        }
        for (key in overflowKeys) {
            set += key
        }

        checkCondition(set.remove(0))
        checkCondition(set.remove(134))
        checkCondition(set.remove(143))
        checkCondition(set.remove(149))

        for (key in intArrayOf(131, 137, 140, 146)) {
            checkCondition(key in set)
        }
        for (key in overflowKeys) {
            checkCondition(key in set)
        }
        checkCondition(0 !in set)
        checkCondition(134 !in set)
    }

    private fun growThenLookup() {
        val set = MutableIntSet()
        for (i in 0 until 200) {
            set += i
        }
        checkEquals(200, set.size)
        checkCondition(set.capacity > 15)
        for (i in 0 until 200) {
            checkCondition(i in set)
        }
        for (i in 0 until 200 step 2) {
            checkCondition(set.remove(i))
        }
        checkEquals(100, set.size)
        for (i in 0 until 200) {
            checkEquals(i % 2 != 0, i in set)
        }
        for (i in 200 until 260) {
            set += i
        }
        for (i in 1 until 200 step 2) {
            checkCondition(i in set)
        }
        for (i in 200 until 260) {
            checkCondition(i in set)
        }
    }

    private fun negativeAndBoundaryKeys() {
        val set = MutableIntSet()
        val keys = intArrayOf(Int.MIN_VALUE, Int.MAX_VALUE, -1, -2, -1000, 0, 1)
        for (key in keys) {
            checkCondition(set.add(key))
        }
        checkEquals(keys.size, set.size)
        for (key in keys) {
            checkCondition(key in set)
        }
        checkCondition(set.remove(Int.MIN_VALUE))
        checkCondition(Int.MIN_VALUE !in set)
        checkCondition(Int.MAX_VALUE in set)
        checkCondition(-1 in set)
        checkCondition(set.add(Int.MIN_VALUE))
        checkCondition(Int.MIN_VALUE in set)
    }

    private fun removeThenReinsertKeepsOtherKeys() {
        val set = MutableIntSet(8)
        val firstGroupKeys = intArrayOf(0, 131, 134, 137, 140, 143, 146, 149)
        val overflowKey = 152
        for (key in firstGroupKeys) {
            set += key
        }
        set += overflowKey

        checkCondition(set.remove(0))
        checkCondition(set.add(0))
        checkCondition(0 in set)
        checkCondition(overflowKey in set)
        for (key in firstGroupKeys) {
            checkCondition(key in set)
        }
        checkEquals(9, set.size)
    }
}
