# 01: Remove GeckoView, dead code, and harden manifest backup policy

**What to build:** Strip unused GeckoView engine dependencies, Mozilla repository configuration, orphaned Firefox engine/activity code, dead splash/adblock/suggestion/reader artifacts, and GeckoView handoff hooks out of Caspian Flow so the app runs cleanly on Android WebView with a smaller APK, `allowBackup` disabled for user privacy, release lint checks restored, and the domain glossary updated to reflect `Active Android (WebView)`.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] GeckoView dependency and Mozilla Maven repository configuration are removed, and release lint visibility is restored.
- [x] Unused Firefox browser/engine, splash, adblock, search suggestion, and reader artifacts plus GeckoView handoff hooks in the main browser activity are removed.
- [x] Android manifest removes the Firefox activity declaration and sets `allowBackup` to `false`.
- [x] The domain glossary updates Caspian Flow's track to `Active Android (WebView)`.
- [x] Existing JVM unit tests pass and a smaller GeckoView-free `Caspian Flow Dev` debug APK builds cleanly.
