# Agent instructions

Read [STATUS.md](STATUS.md) first, then [CONTRIBUTING.md](CONTRIBUTING.md) and the
relevant design/usage documents. CONTRIBUTING contains the project decisions,
source/license preservation rules and required validation; follow them.
Future tasks come from the user's prompt or [ROADMAP.md](ROADMAP.md).

- Work in large, coherent steps. Port an entire transformer area when practical.
- Decide implementation details autonomously. Ask only about language semantics,
  the language API, fixed project decisions, or a correctness-dependent post-javac
  step. Record concrete alternatives under Open decisions in STATUS.
- Prefer request_user_input for necessary clarification/confirmation, with concise
  clickable choices. Silence is never approval. Do not ask for routine decisions
  already authorized by the prompt.
- For documentation-only changes, including specification sources and publishing
  tasks, run only relevant documentation checks: links, formatting, source/license
  provenance and affected rendering/publishing tasks. Do not run compiler/runtime
  test suites or the full pre-merge matrix for these changes.
- Commit each coherent step once it builds and relevant tests behave as expected,
  using conventional messages. Do not create review rounds, handoffs, agent history
  or per-step plan/history documents.
- At session end, replace stale STATUS text with current numbers, goal, limitations,
  pending decisions and a dated one-line Recent entry. Keep it about 60 lines.
- Report actual checks and limitations. Keep generated logs/scratch under ignored
  build directories; do not read reference checkouts during builds.
