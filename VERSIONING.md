# PhoneXray versioning

PhoneXray uses a single source of truth at the repository root: `version.properties`.

- `VERSION_NAME` is the user-facing semantic version shown in Settings and included in release artifact names.
- `VERSION_CODE` is Android's monotonically increasing integer used by app stores to identify upgrades.

## Release 1.0.0

The first stable public release is `1.0.0` with `VERSION_CODE=2`. The previous development build used code 1, so code 2 allows an in-place upgrade where the application ID and signing certificate match.

## How to version future releases

Follow Semantic Versioning:

- **PATCH** (`1.0.1`): compatible fixes and small corrections.
- **MINOR** (`1.1.0`): new backward-compatible features.
- **MAJOR** (`2.0.0`): changes that break compatibility or materially change established behavior.

For every new store-distributed build, increase `VERSION_CODE` by at least one. Never reuse or decrease a version code, including when rebuilding the same version for a new store upload. Keep the version name and code together in `version.properties`; do not hardcode them in Gradle or workflow files.

Debug builds append `-debug` to the displayed version name and use a separate application ID. Release builds use the exact semantic version without a suffix.

The Gradle configuration validates the version-name format and positive integer code during every build. The signed and unsigned release workflows read the same file and include both values in their artifact names.
