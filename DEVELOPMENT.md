# Developing Eclipse EMF Parsley

## Build prerequisites

Use JDK 25 for Maven and target-platform resolution. The bundles use Java 25
source and target levels. Check the JDK in your shell with `java -version` and
the JDK Maven actually uses with `./mvnw -version`.

Run the commands in this guide from the repository root. Pass
`-f releng/org.eclipse.emf.parsley.parent/pom.xml` to start from the parent
reactor. The Maven Wrapper pins Maven 3.9.12. On Windows, use `mvnw.cmd`.
The command examples use POSIX shell syntax.
The first build may need network access for the wrapper distribution, Maven
dependencies, and Eclipse p2 repositories.

## Repository layout

| Path | Contents |
| --- | --- |
| [plugins/](plugins/) | Runtime and UI bundles, shared code, and RAP variants |
| [dsl/](dsl/) | Xtext grammar, generators, Eclipse tooling, and DSL tests |
| [tests/](tests/) | Harness self-tests, application and workbench integration tests, CDO and SWTBot tests, shared fixtures, and coverage aggregation |
| [examples/](examples/), [features/](features/), [doc/](doc/) | Examples, Eclipse features, and documentation |
| [releng/org.eclipse.emf.parsley.parent/](releng/org.eclipse.emf.parsley.parent/) | Maven/Tycho reactor and build profiles |
| [devtools/org.eclipse.emf.parsley.targetplatform/](devtools/org.eclipse.emf.parsley.targetplatform/) | Eclipse target definitions |

Follow the surrounding Java and Xtend style and the existing JUnit 4
conventions. Edit the Java, Xtend, grammar, or model sources and regenerate
derived files in directories such as `xtend-gen/`, `src-gen/`, and
`emfparsley-gen/`. Review generated changes before including them in a patch.

## Focused builds and tests

For routine development, choose the test module that covers your change and
run it with its dependencies in the parent reactor.

```sh
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build clean verify -pl :org.eclipse.emf.parsley.tests -am \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

`-pl :artifactId` selects a project and `-am` builds the projects it depends on
in the reactor. Use `verify` to include Tycho integration-test executions.
`-Djgit.dirtyWorkingTree=ignore` allows local edits when Tycho computes
qualifiers. `-Dtycho.localArtifacts=ignore` keeps previously installed Tycho
artifacts out of target-platform resolution.

| Area | Module selector |
| --- | --- |
| Runtime, providers, viewers, widgets, and databinding | `:org.eclipse.emf.parsley.tests` |
| DSL parsing, validation, scoping, and generation | `:org.eclipse.emf.parsley.dsl.tests` |
| DSL Eclipse UI and builders | `:org.eclipse.emf.parsley.dsl.ui.tests` |
| Standalone JUnit 4 harness self-tests | `:org.eclipse.emf.parsley.junit4.tests` |
| Workbench JUnit 4 harness self-tests | `:org.eclipse.emf.parsley.ui.junit4.tests` |
| Parsley workbench integration | `:org.eclipse.emf.parsley.ui.tests` |
| CDO integration | `:org.eclipse.emf.parsley.cdo.tests` |
| SWTBot functional and native interaction tests | `:org.eclipse.emf.parsley.tests.swtbot` |
| SWTBot examples, e4, and CDO | `:org.eclipse.emf.parsley.tests.swtbot.examples`, `:org.eclipse.emf.parsley.tests.swtbot.e4`, `:org.eclipse.emf.parsley.tests.swtbot.cdo` |

Separate multiple selectors with commas. The `org.eclipse.emf.parsley.tests.views`
bundle supplies test views to other modules. Its `library` package and
`fixtures/MyTestProject` directory hold the Library views, Guice factories and
model shared by the JUnit 4 workbench tests and the SWTBot tests.

### Run the standalone and workbench suites

The standalone harness self-tests and Parsley application tests run in plain
JUnit 4 through Maven Surefire. The workbench harness self-tests and Parsley
workbench integration tests run through Tycho on the workbench UI thread.
Both harness self-test projects exercise generic and Parsley-specific support.
The workbench self-test project owns the contributed generic view and editor
and the workspace import fixture. The application workbench suite uses the
shared Library fixtures in `org.eclipse.emf.parsley.tests.views`.

Use the selectors above with the focused build command. To run both harness
self-test projects in a graphical session with JDK 25, use:

```sh
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build clean verify \
  -pl :org.eclipse.emf.parsley.junit4.tests,:org.eclipse.emf.parsley.ui.junit4.tests -am \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

`-Dsimple.tests.skip=true` skips the standalone layer.
`-Dui.tests.skip=true` skips the two JUnit 4 workbench suites.
In Eclipse, import the projects with the repository's `simrel` target active.
Use **Run As > JUnit Test** on either standalone project and
**Run As > JUnit Plug-in Test** on either workbench project. The shared
workbench launches use separate test workspaces and run on the UI thread.
The deliberately failing cleanup fixtures use a separate method annotation
so only their enclosing tests are discovered.

`AbstractWorkbenchTest` owns the projects it creates or imports and closes
the editors and views it opens before deleting those projects. Use
`WorkspaceTestUtils` for fixture operations in plug-in tests that only need
workspace services. Bundle project fixtures must include their `.project`
description and be listed in the contributing test bundle's packaging.

`AbstractEmfParsleyWorkbenchTest` adds access to the live viewers of
opened Parsley views and editors and to the resources they already loaded.
Open the parts through their contributed IDs, so that their executable
extension factories create them.

`processPendingEvents()` performs bounded event processing and can leave
events in the queue. Use `waitUntil()` to observe a specific asynchronous
outcome.

`publishSelection(part, viewer, element)` activates a part, selects the
element in its viewer and checks that the part's registered selection
provider and the window selection service report it. Check the receiving
parts separately.

Use `withDirtyNotifications(part, notifications -> { ... })` to check
ordered dirty notifications around an edit, Undo, or Save. The callback
receives a read-only live list for that part; it can check synchronous
notifications immediately or use `awaitDirtyNotifications(part,
notifications, expected)` to wait for queued ones. `savePartDirectly(part)`
calls the part's own save and checks that it completed; `saveActivePart()`
instead routes Workbench Save to the active part.
Use `reloadPersistedModel(file)` to verify a single-root model independently
of the one open in the workbench.

`replaceFileContents(file, contents)` overwrites a file of a test-owned
project as an edit outside the workbench parts would. The workspace notifies
its listeners before the method returns; observe the outcome of the work
they queue with `waitUntil()`. `awaitProblemsPage(editor, timeoutMillis)`
waits until an EMF or Parsley multi-page editor selects its Problems page
and returns it. `runViewToolBarAction(view, label)` runs a
visible tool bar action of an open view, including one contributed by its
current page, such as an EMF Properties page.

Modal dialogs are handled with `SwtModalDialogs`, which fails on any
unexpected owned modal dialog. When the operation under test legitimately
runs under a JFace progress dialog, for example a save confirmed in the
expected dialog, use `runWithExpectedDialogAllowingProgress`; every other
dialog is still checked.

### Name test helpers by their contract

- `find…` searches and leaves existence for the caller to check.
- `assert…` verifies an expected test outcome and fails the test if it differs.
- `assertAndGet…` verifies an expected test outcome and returns the verified
  value. For example, `assertAndGetUniqueDescendant` fails if the scope has
  zero or multiple matching controls.
- `require…` checks an infrastructure or setup precondition, such as project
  ownership or whether a supplied viewer has a live control.

A helper can both locate an object and verify an expected outcome. Use
`assertAndGet…` when the result's existence, uniqueness or state is part of
the verification.

### Run a single test class or method

The standalone test projects use Maven Surefire. Use `-Dtest=ClassName` for one
class. Add `#methodName` and quote the selector for one method.

```sh
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build verify -pl :org.eclipse.emf.parsley.tests -am \
  -Dtest=TextUndoRedoTest -Dsurefire.failIfNoSpecifiedTests=false \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore

./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build verify -pl :org.eclipse.emf.parsley.tests -am \
  '-Dtest=TextUndoRedoTest#testUndo' -Dsurefire.failIfNoSpecifiedTests=false \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

`-Dsurefire.failIfNoSpecifiedTests=false` lets Maven Surefire executions in
other reactor modules continue when the selector matches no tests. Check the
selected module's `target/surefire-reports/` for the expected class or method,
since a typo can also produce zero matches.

The workbench, DSL, CDO, and SWTBot test bundles use Tycho Surefire. In Tycho 5.0.4,
`-Dtest=ClassName` matches a test source file, so use a class selector here.
Tycho also accepts `-DtestClass=fully.qualified.ClassName` when `-Dtest` is
omitted.

```sh
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build verify -pl :org.eclipse.emf.parsley.dsl.tests -am \
  -Dtest=EmfParsleyDslParsingTest -Dsurefire.failIfNoSpecifiedTests=false \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

The parent sets Tycho's `failIfNoTests` to `false`. Check the reports for
the selected class here as well. For SWTBot, `-Dtest` overrides Tycho's include
and exclude patterns, so check which executions ran the selected class when
the module defines separate test executions.

### Incremental builds

Use `clean verify` for a fresh checkout or clean regeneration. The Maven
launches under `dsl/*tests/` and
[the SWTBot test module](tests/org.eclipse.emf.parsley.tests.swtbot/launches/)
also show an incremental workflow using `verify` and these optional flags.

| Flag | Effect |
| --- | --- |
| `-DskipXtend=true` | Reuse generated Java from Xtend |
| `-Dmwe2.skip=true` | Reuse generated Xtext language infrastructure |
| `-Dxtext.generator.skip=true` | Reuse generated code from Parsley DSL inputs in the SWTBot reactor |

Use each shortcut only when its generated files already exist and the inputs
are unchanged. Keep the corresponding generators enabled after changes to
Xtend, grammar, MWE2, or Parsley DSL sources. The `clean` phase removes
`xtend-gen/` contents, so leave Xtend generation enabled for clean builds.

## Running SWT and SWTBot tests

Many tests create SWT widgets, including tests in the plain JUnit runtime
module. They need a graphical display and the native SWT libraries. On
headless Linux, ordinary SWT tests can use Xvfb with GTK installed. SWT
still needs a display when `-Djava.awt.headless=true` is set.

```sh
env -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE GDK_BACKEND=x11 \
  xvfb-run -a -s '-screen 0 1920x1080x24' \
  ./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
    -Prcp-build verify -pl :org.eclipse.emf.parsley.tests -am \
    -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

### SWTBot on a desktop

SWTBot uses the Eclipse workbench and needs a graphical session with working
window focus and activation. Run from a desktop terminal and leave the mouse
and keyboard free while the suite runs. On Linux, use the Xvfb and Openbox
setup below when you need an unattended run, or Xephyr when you want to watch
the workbench in a separate window.

```sh
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
  -Prcp-build verify -pl :org.eclipse.emf.parsley.tests.swtbot -am \
  -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

Select the examples, e4, or CDO modules from the table for those suites.
For a focused run that can omit the PDE editor and wizard tests in the main
SWTBot module, add `-Dswtbot.pde.tests.skip=true`, as in the repository's
**no PDE tests** launch. Leave it off when verifying those tests or running
the complete module.

Add `clean` after changing a shared fixture constant such as
`TestOnSelectionLibraryTreeViewWithResourceURI.resourceUri` in `tests.views`.
Java inlines compile-time constants into the SWTBot test classes, and an
incremental Tycho build does not recompile those unchanged dependents.

### SWTBot without desktop windows on Linux

The command below runs the focused SWTBot module on Xvfb with Openbox,
as in Edelta's local setup. It needs Xvfb, Openbox,
`xauth`, `mcookie`, `xdpyinfo`, `xprop`, and `dbus-run-session`, in addition
to the native SWT libraries. On Debian or Ubuntu, the package names for the
display server and window manager are `xvfb` and `openbox`.

Run this from the repository root. Set `DISPLAY` to a free display number.
The script waits for both Xvfb and Openbox before starting Maven and cleans
up their processes when Maven exits.

```sh
env -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE DISPLAY=:51 GDK_BACKEND=x11 \
  dbus-run-session -- bash -s <<'BASH'
set -eu

display_dir=$(mktemp -d)
xvfb_pid=
wm_pid=
cleanup() {
  if [ -n "$wm_pid" ]; then
    kill "$wm_pid" 2>/dev/null || true
  fi
  if [ -n "$xvfb_pid" ]; then
    kill "$xvfb_pid" 2>/dev/null || true
    wait "$xvfb_pid" 2>/dev/null || true
  fi
  rm -rf -- "$display_dir"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

export XAUTHORITY="$display_dir/Xauthority"
touch "$XAUTHORITY"
xauth add "$DISPLAY" . "$(mcookie)"
Xvfb "$DISPLAY" -screen 0 1920x1080x24 -nolisten tcp -auth "$XAUTHORITY" &
xvfb_pid=$!

for attempt in {1..40}; do
  if xdpyinfo >/dev/null 2>&1; then
    break
  fi
  if ! kill -0 "$xvfb_pid" 2>/dev/null || [ "$attempt" -eq 40 ]; then
    echo "Xvfb did not become ready on $DISPLAY." >&2
    exit 1
  fi
  sleep 0.25
done

openbox &
wm_pid=$!
for attempt in {1..40}; do
  if xprop -root _NET_SUPPORTING_WM_CHECK | grep -q 'window id'; then
    ./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
      -Prcp-build verify -pl :org.eclipse.emf.parsley.tests.swtbot -am \
      -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
    exit
  fi
  if ! kill -0 "$wm_pid" 2>/dev/null || [ "$attempt" -eq 40 ]; then
    echo "Openbox did not become ready on $DISPLAY." >&2
    exit 1
  fi
  sleep 0.25
done
BASH
```

### Reproduce the Linux CI setup locally

The [Linux CI workflow](.github/workflows/maven.yml) uses Xvfb with Metacity.
To reproduce that setup, install Metacity and replace `openbox &` in the
script with `metacity --sm-disable --replace &`. Use
`-Prcp-build,jacoco clean verify` in place of
`-Prcp-build verify -pl :org.eclipse.emf.parsley.tests.swtbot -am` to run the
full RCP reactor with JaCoCo.

### Watch SWTBot in a Xephyr window on Linux

With Xephyr installed, start a nested X server from a terminal in your desktop
session. Use a free display number and keep that terminal open.

```sh
Xephyr :50 -screen 1600x1000 -nolisten tcp
```

In a second terminal at the repository root, check the display with
`xdpyinfo -display :50` and run Maven on that display.

```sh
env -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE DISPLAY=:50 GDK_BACKEND=x11 \
  dbus-run-session -- ./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml \
    -Prcp-build verify -pl :org.eclipse.emf.parsley.tests.swtbot -am \
    -Djgit.dirtyWorkingTree=ignore -Dtycho.localArtifacts=ignore
```

If workbench windows have focus or activation problems, start Openbox on the
nested display. In a separate terminal, run the following and leave it running
during the test.

```sh
env -u WAYLAND_DISPLAY -u XDG_SESSION_TYPE DISPLAY=:50 GDK_BACKEND=x11 \
  dbus-run-session -- openbox
```

Before retrying Maven, run `xprop -display :50 -root _NET_SUPPORTING_WM_CHECK`
and check that it reports a window ID. When the run finishes, press Ctrl+C in
the Openbox terminal if you started it, then in the Xephyr terminal.

### Diagnose SWTBot failures

If Eclipse cannot open the display, check `DISPLAY` and run `xdpyinfo` under
the same account and display environment as Maven. If `xdpyinfo` succeeds but
SWT fails to start, check the workbench log for a missing GTK library or other
native dependency. For workbench focus or drag-and-drop failures, check that
the window manager is ready on the test display and inspect the screenshots.
The main SWTBot module runs drag-and-drop tests in a separate Tycho execution.

### Inspect test results

Check the Maven reactor summary and test counts. In the affected modules,
look for JUnit reports under `target/surefire-reports/` and Tycho logs under
`target/`, including the workbench log at `target/work/data/.metadata/.log`
when present. SWTBot failure screenshots are stored in the test module's
`screenshots/` directory. Check for failures that passed on retry when
investigating intermittent SWTBot tests.

## Full builds and profiles

Run the relevant full build for changes to shared build configuration, target
platforms, features, or update-site packaging. The RCP build includes SWTBot,
so use a display setup described above.

```sh
# RCP bundles, DSL, tests, features, and update site
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml -Prcp-build clean verify

# RAP bundles and update site
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml -Prap-build clean verify

# RAP examples against the update site just built
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml -Prap-examples clean verify

# Maven-consumable artifacts and Maven examples
./mvnw -f releng/org.eclipse.emf.parsley.parent/pom.xml -Pmaven clean verify
```

Run `rap-examples` after a successful `rap-build` in the same checkout so it
can use the generated target definition. Select `rcp-build` explicitly when
combining it with other profiles, since another profile can disable the
default activation. Use `-Prcp-build,jacoco` for the CI-style RCP coverage
build. The aggregate report is under
`tests/org.eclipse.emf.parsley.tests.coverage/target/site/jacoco-aggregate/`.

## Update to a new Eclipse release

1. In [EMFParsley.setup](devtools/org.eclipse.emf.parsley.oomph/EMFParsley.setup),
   copy the latest target platform node for the new release under both the
   RCP and RAP sections of **Modular Target**.
   - For RCP, use the Eclipse staging repository and update the Orbit update
     site for the release.
   - For RAP, retain the compatible Eclipse release repository and add the
     staging repository for Xtext and MWE2.
2. Set the default value of `eclipse.target.platform` to the new target
   platform.
3. Run the Oomph workflow. In an Eclipse installation already set up by
   Oomph, select the new target platform when rerunning the workflow.

## Update to a new Xtext release

1. In [EMFParsley.setup](devtools/org.eclipse.emf.parsley.oomph/EMFParsley.setup),
   use the Eclipse staging repository for Xtext and MWE2. Update the Xtext
   version range under **master / P2 Directory / Xtext Releases**.
2. Update the Xtext version in the
   [workspace feature](devtools/org.eclipse.emf.parsley.workspace/feature.xml)
   and the [DSL feature](features/org.eclipse.emf.parsley.dsl.feature/feature.xml).
3. Update the [target definitions](devtools/org.eclipse.emf.parsley.targetplatform/)
   to use the Eclipse staging repository for Xtext and MWE2.
4. Update the Xtext and MWE2 properties in the
   [parent POM](releng/org.eclipse.emf.parsley.parent/pom.xml).
5. Run the Oomph workflow.
