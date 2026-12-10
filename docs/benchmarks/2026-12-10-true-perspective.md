# True Perspective performance check – 2026-12-10

Package P5. Target (`docs/PERFORMANCE_STANDARDS.md`): client frame time ≤ +5 %.

## Measurements
Three runs of two seconds per setup.

| Setup | Median per frame (runs 1–3) | p95 (runs 1–3) | Frames |
|-------|-----------------------------|----------------|--------|
| Free view | 0.027 / 0.023 / 0.022 ms | 0.034 / 0.034 / 0.030 ms | 168–175 |
| Shoulder view | 0.024 / 0.035 / 0.035 ms | 0.051 / 0.046 / 0.046 ms | 171–178 |
| Shoulder view at a wall, character fading with armor, backpack and sword | 0.039 / 0.036 / 0.026 ms | 0.089 / 0.058 / 0.052 ms | 138–152 |
| Elytra flight in the shoulder view (0.2.0) | 0.026 / 0.023 / 0.018 ms | 0.043 / 0.040 / 0.031 ms | 218–228 |
| Riding a horse in the free view (0.2.0) | 0.019 / 0.026 / 0.020 ms | 0.033 / 0.035 / 0.031 ms | 162–165 |
| Riding a ghast in the free view (0.2.0) | 0.019 / 0.018 / 0.018 ms | 0.036 / 0.032 / 0.033 ms | 222–224 |

Measured: time True Perspective spends per frame (`FrameTimer`: camera position with wall check, finding the point
under the crosshair, turning the character, converting models and items while fading), without vanilla's own crosshair
pick. Client game test on GitHub-hosted `ubuntu-latest`, xvfb with software rendering. Source: CI run
[48521572836](https://github.com/chillo187/MavenMC/actions/runs/48521572836), the elytra flight from run
[48554331004](https://github.com/chillo187/MavenMC/actions/runs/48554331004), riding from run
[48624064754](https://github.com/chillo187/MavenMC/actions/runs/48624064754); log lines
`[benchmark] True Perspective per frame`.

## Interpretation
- The new views cost up to about 0.04 ms median per frame, about 0.2 % of a 60-FPS frame (16.7 ms).

## Limitations
- First person and the vanilla views were not measured separately; the camera and aiming code does not run there.
- GPU time is not included. While fading, the character is drawn with blending instead of solid.
- Startup time and memory were not measured. Not measured on a real gaming PC – re-measure with the launcher builds.
