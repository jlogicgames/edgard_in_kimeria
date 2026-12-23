# F-Droid merge request (#774)

**Not submitted.** F-Droid's template asks that an app be "actively maintained for at least 6 month in public". The
repository was created on 2026-09-21, so submit on or after **2027-03-21** (#774).

## Steps

1. Fork https://gitlab.com/fdroid/fdroiddata (a public fork), and make a branch `com.jlogicsoftware.kimeria`.
2. Copy `com.jlogicsoftware.kimeria.yml` from this folder to `metadata/` there. Before that, move it to the newest
   release: `versionName`, `versionCode`, `commit` (the tag's full hash), `CurrentVersion`, `CurrentVersionCode`.
3. Commit as `New App: com.jlogicsoftware.kimeria`, push, and open a merge request against `master`.
4. Title: `New app: Edgard in Kimeria`. Use the default template and replace its text with the one below, ticking
   each line only when it is true that day.
5. Wait for the pipeline; `fdroid build` runs there for the first time.

## Text

### Abstract

Edgard in Kimeria is a forest arcade puzzle-platformer, a remake of a 1994 MS-DOS game, written in Java with libGDX:
sword combat, traps to learn, a tutorial, four levels, a boss and an ending. It plays offline with touch controls or a
gamepad, in English, Ukrainian, Polish, German and Belarusian. I am its author. Screenshots are in the fastlane
metadata.

The APK is published by us and built reproducibly (`Binaries` and `AllowedAPKSigningKeys`).

### Checklist

- [ ] The app complies with the inclusion policy
- [x] The original author is notified (I am the author)
- [x] Upstream has Fastlane metadata with an `en-US` locale
- [ ] I have read CONTRIBUTING.md, the metadata templates, the Build Metadata Reference and the Quick Start Guide
- [ ] The fork is public and the branch is not protected
- [x] One app in this merge request
- [x] `metadata/com.jlogicsoftware.kimeria.yml`, LF line endings, the latest version only, full commit hash
- [x] Reproducible build with our signature; AuthorName set
- [ ] All pipelines pass

/label ~"New App"
