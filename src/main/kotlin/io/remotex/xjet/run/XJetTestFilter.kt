package io.remotex.xjet.run

object XJetTestFilter {

    /**
     * Build the list of `--filter <pattern>` arguments for an ancestry chain.
     *
     * xJet anchors each filter with `^...$` and aligns the array of patterns to
     * the END of the test path (see SuiteState.matchesFilter in xJet source).
     * Passing one filter per ancestry segment uniquely identifies a single test.
     */
    fun toFilterArgs(segments: List<String>): List<String> = segments
}
