# xJet plugin for WebStorm / IntelliJ IDEA Ultimate

Run [xJet](https://github.com/remotex-labs/xJet) tests from the IDE, like the
built-in Jest integration:

- Gutter run-icons next to `describe` / `test` / `it` (including `.only` /
  `.skip` / `.todo` / `.failing` / `.each` variants).
- Live test tree with pass/fail/duration, click-to-source on failures, and
  inline expected-vs-actual diffs for `expect(...).toBe(...)`-style failures.
- Run a single project, a single file, or a single test (right-click → Run, or
  click the gutter icon).
- Debug mode launches Node with `--inspect-brk` and prints the port for
  WebStorm's *Attach to Node.js/Chrome* configuration.
- Watch mode (`--watch`) keeps the runner alive; the red Stop button sends
  SIGTERM then SIGKILL through `KillableProcessHandler`.

## How it works

The plugin ships a JavaScript reporter at
`src/main/resources/reporter/xjet-intellij-reporter.js`. On run it extracts the
reporter to the IDE's system directory and launches:

```
node <xjet-bin> --reporter <path-to-xjet-intellij-reporter.js> [--suites file] [--filter name…] [--config path] [--watch]
```

The reporter implements xJet's [`AbstractReporter`](https://github.com/remotex-labs/xJet/blob/master/src/modules/messages/abstract/report.abstract.ts)
hooks (`init`, `suiteStart`, `suiteEnd`, `describeStart`, `describeEnd`,
`testStart`, `testEnd`, `log`, `finish`) and emits
[TeamCity service messages](https://www.jetbrains.com/help/teamcity/service-messages.html)
(`##teamcity[testStarted …]`, `testFailed`, `testFinished`, etc.) on stdout,
which `SMTRunnerConsoleView` parses into the live test tree natively.

For per-test re-runs the plugin builds one `--filter <regex>` argument per
ancestry segment, matching xJet's filter semantics in
[`SuiteState.matchesFilter`](https://github.com/remotex-labs/xJet/blob/master/src/modules/shared/states/suite.state.ts):
regexes are anchored with `^...$` and aligned to the end of the test path.

## Build

Requirements: JDK 21, internet access for the first build (downloads the
IntelliJ Platform 2025.1 SDK and dependencies).

```bash
./gradlew buildPlugin
```

The plugin zip lands in `build/distributions/`.

To smoke-test against a sandbox IDE:

```bash
./gradlew runIde
```

## Install

In WebStorm → Settings → Plugins → ⚙️ → Install Plugin from Disk… → pick the
zip from `build/distributions/`.

## Use

1. Open a project that has xJet as a dev dependency:
   `npm install --save-dev @remotex-labs/xjet`.
2. Open any `*.test.ts` / `*.spec.ts` file. Green run icons appear in the
   gutter next to every `describe` / `test` / `it`.
3. Click the icon → "Run xJet test 'X'". The test tree appears in the run
   tool window.

Or create a configuration explicitly via Run → Edit Configurations… → ➕ → xJet.

## Debug

Launch the run configuration under the Debug executor. The plugin allocates
a free port, passes `--inspect-brk=127.0.0.1:<port>` to Node, and prints the
port in the run console. Create or run WebStorm's *Attach to Node.js/Chrome*
configuration on that port to step through.

> Seamless one-click debug (without the manual attach) requires hooking into
> JetBrains' Node debug attach API; see TODO in `XJetRunProfileState`. The
> current debug path is reliable but two-step.

## Scope of v0.1

What's covered: run configuration + persistence, gutter icons, producer,
SMTRunner test tree, file/test navigation, `--inspect-brk` debug, watch mode.

What's not yet covered: seamless one-click debug attach, coverage,
per-test log routing, line-precise gutter for failing assertions.
