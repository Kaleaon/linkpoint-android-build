# Agent notes for `linkpoint-android-build`

Build-only mirror of [Kaleaon/Linkpoint-Android](https://github.com/Kaleaon/Linkpoint-Android)
with **all tests stripped by design** (Joe's order, Dec 17, 2026).

- Do not add tests, test dependencies, or test/CI workflows here, and do
  not fix app code here: this repo must stay a faithful strip of
  Linkpoint-Android main. Code changes and tests belong in
  Linkpoint-Android; this mirror is refreshed from it by
  `sync_android_to_build.py` (in the maintainer's workspace,
  `linkpoint-repos-work/push/`).
- The only workflow is `.github/workflows/build.yml`: it assembles the
  debug and release APKs on push to `main` and runs no test or lint
  tasks. APKs are workflow artifacts; no releases are published here.
- The provenance source commit for the current tree is recorded in
  `README.md` and in each sync commit message.
