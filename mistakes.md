# Mistakes

- **Build failed (missing build-tools 36.0.0).** Why: kit had 34.0.0/36.1.0 but AGP needed 36.0.0. Fix: installed `build-tools;36.0.0` via sdkmanager, rebuilt.
- **First push rejected.** Why: remote `main` already had a commit (README only). Fix: `git push --force-with-lease` after confirming remote only had that README.
- **`gh` not installed.** Why: GitHub CLI absent on machine. Fix: used `git` directly.
