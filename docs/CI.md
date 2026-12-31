# CI

The Android CI setup installs only platform-tools in the setup action. Android platform 36 and build-tools 36.0.0 are installed explicitly in the next workflow step. This avoids requesting the obsolete SDK package named `tools`.
