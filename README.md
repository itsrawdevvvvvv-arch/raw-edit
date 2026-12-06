# Raw Edit

100% Free, Ad-Free, Local-First Mobile Motion & Video Studio for Android — built cleanly with Jetpack Compose, OpenGL ES, LiteRT/TFLite, and a Low-End-Optimized Export Pipeline.

## Key Capabilities
- **Bento Projects Dashboard & Pinning:** Creative Bento Grid/List dashboard with a Pinned Hero Strip, quick actions, tags, aspect-ratio/duration badges, `.kf`/`.rawproj`/`.kfpreset` import, and duplicate/rename/pin controls.
- **Full Motion & Layer Compositor:** Video, Image, Audio, Text, 3D Text, Vector Path/Shape, Null, Adjustment, 3D Light, 3D Camera, 3D Model (GLB), 3D Scene, Depth Map, and Roto Mask layers with Blend Modes, Clipping Masks, Keyframes, Cubic-Bezier Graph Editor, Expressions, and Speed Ramps.
- **Custom Plugins (`.kfpack` / `.kfplug` / `.rawplug`):**
  - Compatible `suite.json` + `shader.glsl` + optional `plugin.js` importer & storage scanner
  - **Encrypted Per-Plugin API Key Vault:** Keystore-backed AES-GCM storage for plugin API keys/endpoints (never leaked in exported presets/projects)
  - **Customizable Plugin Interface:** Drag/reorder parameters, switch widget types (Slider, Color Wheel, XY Pad, Toggle, Pill, Stepper, Text/Prompt), customize labels/visibility, and style plugin cards (accent color, compact/expanded layout).
- **Low-End-Device-Optimized Export Engine:**
  - Queries device RAM tier, thermal pressure, and `MediaCodecList` hardware capabilities
  - Zero-copy `EGLSurface` -> `MediaCodec` primary path (avoids 4K YUV CPU OOM)
  - Row-by-row streaming `ByteBuffer` fallback & bounded FBO/texture pooling
  - Explicit audio/video `MediaMuxer` sync & timeout recovery with Safe Mode retry.

## Building via GitHub Actions
Push to `main` or trigger **Actions -> Build Raw Edit APK -> Run workflow** to compile and download `raw-edit-debug-apk` and `raw-edit-release-apk`.
