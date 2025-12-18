# TimePicker
<img width="369" height="256" alt="Screenshot 2025-12-18 at 16 07 31" src="https://github.com/user-attachments/assets/de90b5a3-5f79-401c-8f88-cc88c6917439" />

This repository contains:

* `:TimePicker` — a small Jetpack Compose time picker component (library module).
* `:app` — a demo Android app showing how to use the component.

The core API is the `TimePicker` composable in `TimePicker/src/main/java/com/hellmannratti/timepicker/TimePicker.kt`.

## Requirements

* Android Studio (recommended) or Gradle
* `minSdk = 24`
* Built with Android Gradle Plugin `8.13.1` and Kotlin `2.0.21` (see `gradle/libs.versions.toml`).

The library is written in Jetpack Compose and uses Material 3.

## Project structure

### `:TimePicker` (library)

Relevant files:

* `TimePicker/src/main/java/com/hellmannratti/timepicker/TimePicker.kt` — public `TimePicker(...)` composable.
* `TimePicker/src/main/java/com/hellmannratti/timepicker/TimeValue.kt` — immutable `TimeValue(hour, minute)` model.
* `TimePicker/src/main/java/com/hellmannratti/timepicker/internal/WheelPicker.kt` — internal wheel/scroll implementation.

#### About the `cpp/` and `NativeLib` files

The `:TimePicker` module also contains an NDK/JNI “hello world” template:

* `TimePicker/src/main/java/com/hellmannratti/timepicker/NativeLib.kt`
* `TimePicker/src/main/cpp/timepicker.cpp`
* `TimePicker/src/main/cpp/CMakeLists.txt`

These are not used by the `TimePicker` composable itself.

### `:app` (demo)

The demo entry point is `app/src/main/java/com/hellmannratti/timepicker/MainActivity.kt`.

## Running the demo

### Android Studio

1. Open the repository in Android Studio.
2. Select the `app` run configuration.
3. Run on a device/emulator.

### Gradle

From the repository root:

```bash
./gradlew :app:assembleDebug
```

## Using `TimePicker`

### Dependency (within this repository / as a source module)

The demo app depends on the library via:

```kotlin
dependencies {
    implementation(project(":TimePicker"))
}
```

If you want to use `:TimePicker` from another project, the simplest approach is to include it as a module (for example by copying the `TimePicker/` directory or using a git submodule) and then:

1. Add it to `settings.gradle.kts`:

```kotlin
include(":TimePicker")
```

2. Add the dependency:

```kotlin
implementation(project(":TimePicker"))
```

### Model: `TimeValue`

`TimeValue` is a simple immutable model:

```kotlin
data class TimeValue(
    val hour: Int,  // 0..23
    val minute: Int // 0..59
)
```

### Basic usage (inline)

`TimePicker` is controlled: you pass the current `value`, and you receive updates through `onValueChange`.

```kotlin
var time by remember { mutableStateOf(TimeValue(8, 30)) }

TimePicker(
    value = time,
    onValueChange = { time = it }
)
```

### Dialog usage (Confirm/Cancel)

The demo (`MainActivity.kt`) uses a temporary value while the dialog is open:

```kotlin
var time by remember { mutableStateOf(TimeValue(8, 30)) }
var showDialog by remember { mutableStateOf(false) }
var tempTime by remember { mutableStateOf(time) }

if (showDialog) {
    Dialog(onDismissRequest = { showDialog = false }) {
        TimePicker(
            value = tempTime,
            onValueChange = { tempTime = it },
            is24Hour = true,
            minuteStep = 5,
            onConfirm = {
                time = it
                showDialog = false
            },
            onCancel = {
                showDialog = false
            }
        )
    }
}
```

When `onConfirm` and/or `onCancel` are provided, the picker renders action buttons.

## `TimePicker` API

```kotlin
@Composable
fun TimePicker(
    value: TimeValue,
    onValueChange: (TimeValue) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
    minuteStep: Int = 1,
    itemHeight: Dp = 56.dp,
    visibleItemCount: Int = 3,
    dividerThickness: Dp = 1.dp,
    dividerColor: Color = Color(0x33000000),
    fadingEdge: Boolean = true,
    haptics: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    onConfirm: ((TimeValue) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
)
```

### Behavior notes / constraints

* `visibleItemCount` must be **odd** (enforced by `require(...)` in `WheelPicker`).
* `minuteStep` controls which minute values are selectable: `0..59 step minuteStep`.
  * Typical values are `1`, `5`, `10`, `15`.
* 12-hour mode: when `is24Hour = false`, the hours wheel shows `1..12` (internally `0..11`).
  * AM/PM is inferred from the incoming `value.hour` (`>= 12` means PM). There is no separate AM/PM toggle in the current UI.
  * To preselect PM, pass a `TimeValue` with `hour` in `12..23`.

### Styling and UX

* `itemHeight`, `dividerThickness`, `dividerColor`, and `textStyle` control the look.
* `fadingEdge = true` adds a top/bottom gradient mask.
* `haptics = true` triggers haptic feedback when the selected item changes.

## Contributing / Notes

This is a small component repo with a demo app. If you change the `TimePicker` API, keep the demo (`:app`) in sync.
