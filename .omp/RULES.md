# Tests of DinoMod

- Tests and builds only through `Documents/Blockbench-models/tools`: `queue_tests.py` for one test, `final_round.py` for several in one server start. `python queue_tests.py who` shows who has the line. How the tests work: `notes_shared_systems.md` there.
- Set `DINO_REPO` to your worktree and `DINO_TAG=_yourname`, or the logs overwrite each other. Start with `run_guarded.py` in front: it stops as soon as the owner starts his game. Never touch his game.
- `watchdog.py` stops a test after 90 seconds without a line or after 5 minutes. A test that is silent on purpose calls `Life.sign("tick %d", t)` in every tick. `DINO_LIMIT=<seconds>` allows more, only when the task needs it.
