package androidx.collection.manual

import androidx.collection.MutableIntObjectMap
import androidx.collection.MutableIntSet
import kotlin.random.Random

class IntCollectionFuzzTest : Tests {
    override fun tests(): List<Pair<String, () -> Unit>> = listOf(
        "intSetMatchesHashSetSmallUniverse" to { intSetMatchesHashSet(universe = 64, steps = 2500) },
        "intSetMatchesHashSetWideKeys" to { intSetMatchesHashSet(universe = 4000, steps = 2500) },
        "intSetMatchesHashSetGrowth" to { intSetMatchesHashSet(universe = 800, steps = 3000) },
        "intObjectMapMatchesHashMapSmallUniverse" to { intObjectMapMatchesHashMap(universe = 64, steps = 2500) },
        "intObjectMapMatchesHashMapWideKeys" to { intObjectMapMatchesHashMap(universe = 4000, steps = 2500) },
        "intObjectMapMatchesHashMapGrowth" to { intObjectMapMatchesHashMap(universe = 800, steps = 3000) },
    )

    private fun intSetMatchesHashSet(universe: Int, steps: Int) {
        for (seed in FUZZ_SEEDS) {
            val rng = Random(seed)
            val set = MutableIntSet()
            val oracle = HashSet<Int>()
            repeat(steps) { step ->
                val key = randomKey(rng, universe)
                when (rng.nextInt(6)) {
                    0, 1 -> checkEquals(oracle.add(key), set.add(key), seed, step, "add $key")

                    2 -> checkEquals(oracle.remove(key), set.remove(key), seed, step, "remove $key")

                    3 -> checkEquals(key in oracle, key in set, seed, step, "contains $key")

                    4 -> {
                        if (oracle.isNotEmpty() && rng.nextBoolean()) {
                            val existing = oracle.elementAt(rng.nextInt(oracle.size))
                            checkCondition(existing in set)
                        } else {
                            checkEquals(key in oracle, set.contains(key), seed, step, "contains $key")
                        }
                    }

                    else -> {
                        set += key
                        oracle += key
                    }
                }
                if (step % 100 == 0) {
                    assertIntSetMatches(set, oracle, seed, step)
                }
            }
            assertIntSetMatches(set, oracle, seed, steps)
        }
    }

    private fun intObjectMapMatchesHashMap(universe: Int, steps: Int) {
        for (seed in FUZZ_SEEDS) {
            val rng = Random(seed)
            val map = MutableIntObjectMap<String>()
            val oracle = HashMap<Int, String>()
            repeat(steps) { step ->
                val key = randomKey(rng, universe)
                when (rng.nextInt(7)) {
                    0, 1 -> {
                        val value = "v$key#${rng.nextInt(8)}"
                        checkEquals(oracle.put(key, value), map.put(key, value), seed, step, "put $key")
                    }

                    2 -> checkEquals(oracle.remove(key), map.remove(key), seed, step, "remove $key")

                    3 -> checkEquals(oracle[key], map[key], seed, step, "get $key")

                    4 -> checkEquals(key in oracle, map.containsKey(key), seed, step, "containsKey $key")

                    5 -> {
                        if (oracle.isNotEmpty() && rng.nextBoolean()) {
                            val existing = oracle.keys.elementAt(rng.nextInt(oracle.size))
                            checkEquals(oracle[existing], map[existing], seed, step, "get existing $existing")
                        } else {
                            val value = oracle[key]
                            if (value != null && map[key] == value) {
                                checkEquals(oracle.remove(key), map.remove(key), seed, step, "remove $key=$value")
                            } else {
                                checkEquals(oracle[key], map[key], seed, step, "get $key")
                            }
                        }
                    }

                    else -> {
                        val value = "n${rng.nextInt(32)}"
                        map[key] = value
                        oracle[key] = value
                    }
                }
                if (step % 100 == 0) {
                    assertIntObjectMapMatches(map, oracle, seed, step)
                }
            }
            assertIntObjectMapMatches(map, oracle, seed, steps)
        }
    }

    private fun randomKey(rng: Random, universe: Int): Int {
        val raw = rng.nextInt(universe * 2) - universe
        return if (rng.nextInt(20) == 0) {
            when (rng.nextInt(4)) {
                0 -> Int.MIN_VALUE
                1 -> Int.MAX_VALUE
                2 -> -1
                else -> 0
            }
        } else {
            raw
        }
    }

    private fun assertIntSetMatches(set: MutableIntSet, oracle: Set<Int>, seed: Int, step: Int) {
        checkEquals(oracle.size, set.size, seed, step, "size")
        val actual = HashSet<Int>()
        set.forEach { actual += it }
        checkEquals(oracle.size, actual.size, seed, step, "forEach size")
        for (key in oracle) {
            checkCondition(key in set)
            checkCondition(key in actual)
        }
        for (key in actual) {
            checkCondition(key in oracle)
        }
        for (candidate in -8..8) {
            if (candidate !in oracle) {
                checkCondition(candidate !in set)
            }
        }
    }

    private fun assertIntObjectMapMatches(
      map: MutableIntObjectMap<String>,
      oracle: Map<Int, String>,
      seed: Int,
      step: Int,
    ) {
        checkEquals(oracle.size, map.size, seed, step, "size")
        val actual = HashMap<Int, String>()
        map.forEach { key, value -> actual[key] = value }
        checkEquals(oracle.size, actual.size, seed, step, "forEach size")
        for ((key, value) in oracle) {
            checkEquals(value, map[key], seed, step, "oracle key $key")
            checkEquals(value, actual[key], seed, step, "forEach key $key")
            checkCondition(map.containsKey(key))
        }
        for ((key, value) in actual) {
            checkEquals(oracle[key], value, seed, step, "actual key $key")
        }
        for (candidate in -8..8) {
            if (candidate !in oracle) {
                checkEquals(null, map[candidate], seed, step, "missing $candidate")
            }
        }
    }

    private fun checkEquals(expected: Any?, actual: Any?, seed: Int, step: Int, op: String) {
        if (expected != actual) {
            throw RuntimeException("seed=$seed step=$step $op: Expected $expected but got $actual")
        }
    }

    companion object {
        private val FUZZ_SEEDS = intArrayOf(1, 7, 42, 99, 12345)
    }
}
