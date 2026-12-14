package com.apkguardian.core.compatibility

/** Versionado semántico: mayor.menor.parche. Se ignoran prefijos como «v» y sufijos como «-beta». */
data class SemVer(val major: Int, val minor: Int, val patch: Int) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int =
        compareValuesBy(this, other, SemVer::major, SemVer::minor, SemVer::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val pattern = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$")

        fun parse(text: String): SemVer? {
            val match = pattern.matchEntire(text.trim()) ?: return null
            val (major, minor, patch) = match.destructured
            return try {
                SemVer(major.toInt(), minor.toInt(), patch.toInt())
            } catch (e: NumberFormatException) {
                null
            }
        }
    }
}
