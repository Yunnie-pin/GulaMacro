# Macro text format

A macro can be copied as text and pasted into a new one: **New macro → Paste macro text**. The button shows while the new macro is still empty. To get the text of an existing macro, open it and tap **Copy macro as text**.

The text is JSON. Anything before the first `{` and after the last `}` is ignored, so a whole chat message can be pasted. Nothing is saved until you tap **Save**.

```json
{
  "name": "Plugged in",
  "triggers": [
    { "type": "charging", "params": { "state": "connected" } }
  ],
  "constraints": [],
  "actions": [
    { "type": "increment_variable", "params": { "name": "count", "by": 1 } },
    {
      "type": "if",
      "condition": { "type": "variable", "params": { "name": "count", "op": "greater", "value": 2 } },
      "then": [
        { "type": "notify", "params": { "title": "Plugged in {count} times" } }
      ],
      "otherwise": [
        { "type": "vibrate", "params": { "millis": 500 } }
      ]
    }
  ]
}
```

- `name`, `triggers` and `actions` are required; `constraints` is optional.
- Any one trigger starts the macro; all constraints must hold.
- `then` and `otherwise` are lists of actions and may contain more `if` blocks.
- Action and constraint texts may use `{variable}` and `{trigger.value}`.

An export file (**⋮ → Export macros**) wraps a list of macros instead: `{"format": 1, "macros": [...]}`. Pasting one works when it holds exactly one macro.

## Triggers

| `type` | `params` | Values for texts |
|---|---|---|
| `time` | `time` (`07:30`), `days` (`MON,TUE`, optional) | |
| `boot` | | |
| `battery_level` | `op` (`below`/`above`), `percent` (0–100) | `{trigger.percent}` |
| `charging` | `state` (`connected`/`disconnected`) | `{trigger.state}` |
| `screen` | `state` (`on`/`off`) | `{trigger.state}` |
| `bluetooth` | `state` (`on`/`off`) | `{trigger.state}` |
| `wifi` | `state` (`connected`/`disconnected`) | `{trigger.state}` |
| `wifi_network` | `ssid`, `state` (`connected`/`disconnected`) | `{trigger.ssid}`, `{trigger.state}` |
| `bluetooth_device` | `device` (its name), `state` (`connected`/`disconnected`) | `{trigger.device}`, `{trigger.state}` |
| `location` | `place` (`-6.2088,106.8456`), `radius` (100–1000), `state` (`enter`/`exit`) | `{trigger.state}` |
| `notification` | `package` (optional), `contains` (optional) | `{trigger.app}`, `{trigger.title}`, `{trigger.text}` |

## Constraints

Also used as the `condition` of an `if` action.

| `type` | `params` |
|---|---|
| `time_range` | `from`, `to` (`22:00`) |
| `day_of_week` | `days` (`MON,TUE`) |
| `battery_level` | `op` (`below`/`above`), `percent` (0–100) |
| `charging_state` | `state` (`charging`/`discharging`) |
| `variable` | `name`, `op` (`equals`/`not_equals`/`greater`/`less`), `value` (optional) |

## Actions

| `type` | `params` |
|---|---|
| `if` | None; uses `condition`, `then` and `otherwise` |
| `notify` | `title`, `text` (optional) |
| `vibrate` | `millis` (1–5000) |
| `play_sound` | |
| `ringer_mode` | `mode` (`normal`/`vibrate`/`silent`) |
| `launch_app` | `package` |
| `flashlight` | `state` (`on`/`off`) |
| `brightness` | `percent` (0–100) |
| `delay` | `millis` (0–3600000) |
| `set_variable` | `name`, `value` (optional) |
| `increment_variable` | `name`, `by` (may be negative) |
