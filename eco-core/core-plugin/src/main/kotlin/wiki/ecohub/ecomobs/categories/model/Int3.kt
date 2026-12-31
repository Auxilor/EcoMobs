package wiki.ecohub.ecomobs.categories.model

data class Int3(
    val x: Int,
    val y: Int,
    val z: Int
) {
    operator fun rangeTo(other: Int3): Int3Range = Int3Range(start = this, end = other)
}

data class Int3Range(
    val start: Int3,
    val end: Int3
) {
    fun randomIterator(): Iterator<Int3> = RandomInt3Iterator(this)
}

class RandomInt3Iterator(
    private val range: Int3Range
) : Iterator<Int3> {
    override fun hasNext(): Boolean = true

    /**
     * Generate a random Int3 within the bounds
     */
    override fun next(): Int3 {
        if (!hasNext()) {
            throw NoSuchElementException()
        }

        return Int3(
            x = randomOnAxis(Int3::x),
            y = randomOnAxis(Int3::y),
            z = randomOnAxis(Int3::z)
        )
    }

    private fun randomOnAxis(axis: (Int3) -> Int): Int {
        val start = axis(range.start)
        val end = axis(range.end)

        return (if (start <= end) start..end else end..start).random()
    }
}
