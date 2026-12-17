# Licensing and attribution

Pear Music Android is distributed under **GNU GPL version 3 or later**. The project owner authorized this licensing direction when selecting NewPipeExtractor for the Android implementation on 16 December 2026. See [license](license) for the complete GPL text.

The upstream Pear Desktop code and portions adapted from it remain under their original MIT license. Its copyright and permission notice are preserved verbatim in [LICENSES/Pear-Desktop-MIT.txt](LICENSES/Pear-Desktop-MIT.txt). This includes the LRC parser and volume curve adaptations; their original attribution is not removed by the combined application's GPL licensing.

Dependencies retain their own licenses:

| Component | License | Source |
| --- | --- | --- |
| NewPipeExtractor v0.27.1 | GPL-3.0-or-later | https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1 |
| Rhino 1.8.1 (via NewPipeExtractor) | MPL-2.0 and notices in its license file | [Pinned license](https://github.com/mozilla/rhino/blob/Rhino1_8_1_Release/LICENSE.txt) |
| OkHttp | Apache-2.0 | https://github.com/square/okhttp |
| kotlinx.serialization, kotlinx.coroutines | Apache-2.0 | https://github.com/Kotlin |
| AndroidX / Media3 / Compose / Room / DataStore / AppCompat | Apache-2.0 | https://android.googlesource.com/platform/frameworks/support/ |
| Coil | Apache-2.0 | https://github.com/coil-kt/coil |

The lyrics screen credits [LRCLIB](https://lrclib.net/). Live lyrics responses are not committed as test fixtures; probes report counts and availability without printing lyric content. This application's source-code license does not relicense externally retrieved content.

Keep dependency notices and corresponding source available when distributing builds, including the pinned upstream extractor source and modifications to this application. Adding the license file alone does not publish source or satisfy every distribution step. Debug artifacts produced during development have not been published by this change.
