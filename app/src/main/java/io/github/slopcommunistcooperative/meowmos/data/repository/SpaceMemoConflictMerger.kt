package io.github.slopcommunistcooperative.meowmos.data.repository

enum class HunkChoice {
    REMOTE,
    LOCAL,
    BOTH_REMOTE_FIRST,
    BOTH_LOCAL_FIRST,
}

sealed class MergeHunk {
    data class Clean(val lines: List<String>) : MergeHunk()
    data class Conflict(
        val baseLines: List<String>,
        val localLines: List<String>,
        val remoteLines: List<String>,
    ) : MergeHunk()
}

data class ThreeWayMergeResult(
    val hunks: List<MergeHunk>,
) {
    val isClean: Boolean
        get() = hunks.none { it is MergeHunk.Conflict }

    val conflictCount: Int
        get() = hunks.count { it is MergeHunk.Conflict }

    fun cleanContent(): String = resolve(emptyMap(), HunkChoice.BOTH_REMOTE_FIRST)

    fun resolve(
        choices: Map<Int, HunkChoice>,
        defaultChoice: HunkChoice = HunkChoice.BOTH_REMOTE_FIRST,
    ): String {
        val out = mutableListOf<String>()
        var conflictIndex = 0
        for (hunk in hunks) {
            when (hunk) {
                is MergeHunk.Clean -> out.addAll(hunk.lines)
                is MergeHunk.Conflict -> {
                    val choice = choices[conflictIndex] ?: defaultChoice
                    conflictIndex += 1
                    when (choice) {
                        HunkChoice.REMOTE -> out.addAll(hunk.remoteLines)
                        HunkChoice.LOCAL -> out.addAll(hunk.localLines)
                        HunkChoice.BOTH_REMOTE_FIRST -> {
                            out.addAll(hunk.remoteLines)
                            out.addAll(hunk.localLines)
                        }
                        HunkChoice.BOTH_LOCAL_FIRST -> {
                            out.addAll(hunk.localLines)
                            out.addAll(hunk.remoteLines)
                        }
                    }
                }
            }
        }
        return out.joinToString("\n")
    }
}

/**
 * Hunk-level 3-way line merger for collaborative Space memos.
 *
 * Non-overlapping edits (such as independent Markdown checkbox toggles or edits to different
 * paragraphs) merge cleanly into a single [MergeHunk.Clean] result. Overlapping edits produce
 * minimal [MergeHunk.Conflict] hunks alongside already-merged clean context hunks so the user can
 * choose Remote, Local, or Both per hunk without raw git conflict markers.
 */
object SpaceMemoConflictMerger {
    private data class EditSpan(
        val baseStart: Int,
        val baseEnd: Int,
        val replacement: List<String>,
    )

    fun merge(base: String?, local: String, remote: String): ThreeWayMergeResult {
        val normLocal = normalize(local)
        val normRemote = normalize(remote)
        if (normLocal == normRemote) {
            return ThreeWayMergeResult(listOf(MergeHunk.Clean(splitLines(normLocal))))
        }
        if (base == null) {
            return ThreeWayMergeResult(
                listOf(MergeHunk.Conflict(emptyList(), splitLines(normLocal), splitLines(normRemote)))
            )
        }
        val normBase = normalize(base)
        if (normLocal == normBase) {
            return ThreeWayMergeResult(listOf(MergeHunk.Clean(splitLines(normRemote))))
        }
        if (normRemote == normBase) {
            return ThreeWayMergeResult(listOf(MergeHunk.Clean(splitLines(normLocal))))
        }

        val baseLines = splitLines(normBase)
        val localLines = splitLines(normLocal)
        val remoteLines = splitLines(normRemote)

        val localEdits = diffSpans(baseLines, localLines)
        val remoteEdits = diffSpans(baseLines, remoteLines)

        val rawHunks = mutableListOf<MergeHunk>()
        var basePos = 0
        var li = 0
        var ri = 0

        fun emitClean(lines: List<String>) {
            if (lines.isEmpty()) return
            val last = rawHunks.lastOrNull()
            if (last is MergeHunk.Clean) {
                rawHunks[rawHunks.lastIndex] = MergeHunk.Clean(last.lines + lines)
            } else {
                rawHunks.add(MergeHunk.Clean(lines))
            }
        }

        while (li < localEdits.size || ri < remoteEdits.size) {
            val lEdit = localEdits.getOrNull(li)
            val rEdit = remoteEdits.getOrNull(ri)
            val nextStart = minOf(lEdit?.baseStart ?: Int.MAX_VALUE, rEdit?.baseStart ?: Int.MAX_VALUE)

            if (nextStart > basePos) {
                emitClean(baseLines.subList(basePos, nextStart))
                basePos = nextStart
            }

            // Collect any overlapping cluster of edits from both sides starting at nextStart.
            var clusterEnd = nextStart
            val clusterLocal = mutableListOf<EditSpan>()
            val clusterRemote = mutableListOf<EditSpan>()
            var changed = true
            while (changed) {
                changed = false
                while (li < localEdits.size && overlaps(localEdits[li], nextStart, clusterEnd, clusterLocal.isEmpty() && clusterRemote.isEmpty())) {
                    val span = localEdits[li++]
                    clusterLocal.add(span)
                    if (span.baseEnd > clusterEnd) clusterEnd = span.baseEnd
                    changed = true
                }
                while (ri < remoteEdits.size && overlaps(remoteEdits[ri], nextStart, clusterEnd, clusterLocal.isEmpty() && clusterRemote.isEmpty())) {
                    val span = remoteEdits[ri++]
                    clusterRemote.add(span)
                    if (span.baseEnd > clusterEnd) clusterEnd = span.baseEnd
                    changed = true
                }
            }

            when {
                clusterRemote.isEmpty() -> {
                    emitClean(applySpans(baseLines, nextStart, clusterEnd, clusterLocal))
                }
                clusterLocal.isEmpty() -> {
                    emitClean(applySpans(baseLines, nextStart, clusterEnd, clusterRemote))
                }
                else -> {
                    val lResult = applySpans(baseLines, nextStart, clusterEnd, clusterLocal)
                    val rResult = applySpans(baseLines, nextStart, clusterEnd, clusterRemote)
                    if (lResult == rResult) {
                        emitClean(lResult)
                    } else {
                        rawHunks.add(
                            MergeHunk.Conflict(
                                baseLines = baseLines.subList(nextStart, clusterEnd).toList(),
                                localLines = lResult,
                                remoteLines = rResult,
                            )
                        )
                    }
                }
            }
            basePos = clusterEnd
        }

        if (basePos < baseLines.size) {
            emitClean(baseLines.subList(basePos, baseLines.size))
        }

        return ThreeWayMergeResult(rawHunks)
    }

    private fun overlaps(span: EditSpan, clusterStart: Int, clusterEnd: Int, isEmpty: Boolean): Boolean {
        if (isEmpty) return span.baseStart == clusterStart
        // Insertions at the exact same point (baseStart == baseEnd == clusterStart == clusterEnd) overlap.
        if (clusterStart == clusterEnd) return span.baseStart == clusterStart
        return span.baseStart < clusterEnd || (span.baseStart == clusterEnd && span.baseEnd == clusterEnd)
    }

    private fun applySpans(
        base: List<String>,
        start: Int,
        end: Int,
        spans: List<EditSpan>,
    ): List<String> {
        val out = mutableListOf<String>()
        var cursor = start
        for (span in spans) {
            if (span.baseStart > cursor) {
                out.addAll(base.subList(cursor, span.baseStart))
            }
            out.addAll(span.replacement)
            cursor = span.baseEnd
        }
        if (cursor < end) {
            out.addAll(base.subList(cursor, end))
        }
        return out
    }

    private fun diffSpans(base: List<String>, target: List<String>): List<EditSpan> {
        val matches = lcsMatches(base, target)
        val spans = mutableListOf<EditSpan>()
        var bi = 0
        var ti = 0
        for ((mb, mt) in matches) {
            if (bi < mb || ti < mt) {
                spans.add(EditSpan(bi, mb, target.subList(ti, mt).toList()))
            }
            bi = mb + 1
            ti = mt + 1
        }
        if (bi < base.size || ti < target.size) {
            spans.add(EditSpan(bi, base.size, target.subList(ti, target.size).toList()))
        }
        return spans
    }

    private fun lcsMatches(a: List<String>, b: List<String>): List<Pair<Int, Int>> {
        val n = a.size
        val m = b.size
        if (n == 0 || m == 0) return emptyList()

        // Trim common prefix and suffix to keep DP small on long memos.
        var prefix = 0
        while (prefix < n && prefix < m && a[prefix] == b[prefix]) prefix++
        var suffix = 0
        while (suffix < n - prefix && suffix < m - prefix && a[n - 1 - suffix] == b[m - 1 - suffix]) suffix++

        val midN = n - prefix - suffix
        val midM = m - prefix - suffix
        val matches = ArrayList<Pair<Int, Int>>(prefix + suffix + minOf(midN, midM))
        for (i in 0 until prefix) matches.add(i to i)

        if (midN > 0 && midM > 0) {
            val dp = Array(midN + 1) { IntArray(midM + 1) }
            for (i in midN - 1 downTo 0) {
                for (j in midM - 1 downTo 0) {
                    dp[i][j] = if (a[prefix + i] == b[prefix + j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            var i = 0
            var j = 0
            while (i < midN && j < midM) {
                when {
                    a[prefix + i] == b[prefix + j] -> {
                        matches.add((prefix + i) to (prefix + j))
                        i++
                        j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> i++
                    else -> j++
                }
            }
        }

        for (k in 0 until suffix) {
            matches.add((n - suffix + k) to (m - suffix + k))
        }
        return matches
    }

    private fun normalize(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')

    private fun splitLines(text: String): List<String> =
        if (text.isEmpty()) emptyList() else text.split("\n")
}
