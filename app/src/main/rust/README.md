- `tinyasr/`: the Rust source of [tinyasr](https://github.com/dkaraush/tinyasr) (Apache-2.0, see its LICENSE), copied
  unchanged from commit `c2e03f2` except for two packaging lines in Cargo.toml. Copied rather than added as a submodule
  because the repository also holds every model file (over 1 GB).
- `voicex-tiny/`: VoiceX's JNI layer for it (`com.voicex.app.engine.TinyAsrNative`), built by Gradle with cargo.
