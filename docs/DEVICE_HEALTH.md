# Device Health Intelligence

Device Health is an evidence-based snapshot of selected Android device conditions. It is not a hardware certification, a medical-style diagnosis, or a prediction of remaining device life.

## Categories and weights

| Category | Weight | What is measured |
| --- | ---: | --- |
| Battery | 25 | Android-reported battery health state and current battery temperature, when available |
| Storage | 20 | Available data-partition capacity |
| RAM | 15 | Currently available system memory |
| Thermal | 15 | Android system thermal status |
| Sensors | 10 | Results of an explicit interactive sensor check |
| Display | 15 | Results of an explicit user-driven display check |

System/build metadata is displayed as context but is not scored. Storage and RAM scores represent current resource pressure, not physical flash/RAM chip wear.

## Weighted score and coverage

Only categories with status `AVAILABLE` and a numeric score contribute to the weighted score:

`score = round(sum(categoryScore * categoryWeight) / sum(assessedCategoryWeight))`

Coverage is the sum of weights for assessable categories, expressed as a percentage of the total 100 points. Missing, restricted, unsupported, failed, and not-yet-tested categories are excluded; they never receive an implicit zero or 100.

Overall confidence is the category-confidence weighted average over assessable categories. Per-category confidence and evidence are retained separately.

## Current scoring rules (algorithm version 1)

### Battery
Android battery-health states map to: Good=100, Cold=60, Overheat=20, Over voltage=15, Unspecified failure=10, Dead=0. When a valid current battery temperature is available, a conservative temperature score caps the state score: below 40°C=100, 40–44.9°C=85, 45–49.9°C=60, 50–54.9°C=30, 55°C and above=10. A missing Android health state means battery score is unknown even if temperature is available. This is not a measured full-charge capacity or chemical-health estimate.

### Storage pressure
Available-space ratio thresholds: at least 20%=100, at least 10%=80, at least 5%=55, otherwise=25. This is capacity pressure only and cannot identify flash wear.

### RAM pressure
Currently available-memory ratio thresholds: at least 20%=100, at least 10%=80, at least 5%=60, otherwise=40. This is a point-in-time pressure indicator, not RAM hardware health.

### Thermal
Android thermal states map to: None=100, Light=85, Moderate=60, Severe=25, Critical=10, Emergency/Shutdown=0. This is a current system status, not a thermal history.

### Sensors and display
These categories remain `NOT_TESTED` until their respective interactive tests have actually run. Sensor inventory alone is not proof that a sensor works. Display specifications alone do not prove touch or pixel integrity.

## Data handling

- Assessment is performed locally and does not require an account or network access.
- History is stored in the app's private Room database.
- The user can delete individual or all saved assessments.
- AI analysis, if offered, must be opt-in and must send only the minimum report data needed.
- No additional Android permissions are required for the passive measurements described here.

## Algorithm versioning

Every saved assessment records its scoring algorithm version. If scoring thresholds or category weights change, increment `CURRENT_ALGORITHM_VERSION` so historical results remain interpretable.
