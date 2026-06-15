package io.remotex.xjet.run

// Radio-button group in the run-config editor.
//   ALL       - run every test file the project picks up
//   DIRECTORY - restrict discovery to a directory (passes a glob to --suites)
//   FILE      - restrict to one file (--suites <path>)
//   SUITE     - restrict to one or more describe(...) blocks
//   TEST      - restrict to one or more test(...) leaves
//
// SUITE and TEST are mechanically identical from xJet's perspective (both use
// --filter); the distinction is purely so the editor can show the right label.
enum class XJetScope { ALL, DIRECTORY, FILE, SUITE, TEST }
