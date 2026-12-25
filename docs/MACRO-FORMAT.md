# Macro text format

A macro can be copied as text and pasted into a new one: **New macro → Paste macro text**. To get the text of an existing macro, open it and choose **Copy macro as text** in the menu at the top right.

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

- `name`, `triggers` and `actions` are required; `constraints`, `category` (a name, for grouping the macro list) and `tags` (a list of names, for finding macros) are optional.
- Any one trigger starts the macro; all constraints must hold.
- `then` and `otherwise` are lists of actions and may contain more `if` blocks.
- Action and constraint texts may use `{variable}` and `{trigger.value}`. Write `{url:name}` inside an address and `{json:name}` inside JSON text, so that spaces, quotes and line breaks in the value cannot break them.

An export file (**Settings → Export macros**) wraps a list of macros instead: `{"format": 1, "macros": [...]}`. Pasting one works when it holds exactly one macro.

## Triggers

| `type` | `params` | Values for texts |
|---|---|---|
| `time` | `time` (`07:30`), `days` (`MON,TUE`, optional) | |
| `interval` | `hours` (1–12; on the hour, counted from midnight) | |
| `boot` | | |
| `battery_level` | `op` (`below`/`above`), `percent` (0–100) | `{trigger.percent}` |
| `charging` | `state` (`connected`/`disconnected`) | `{trigger.state}` |
| `screen` | `state` (`on`/`off`) | `{trigger.state}` |
| `bluetooth` | `state` (`on`/`off`) | `{trigger.state}` |
| `wifi` | `state` (`connected`/`disconnected`) | `{trigger.state}` |
| `wifi_network` | `ssid`, `state` (`connected`/`disconnected`) | `{trigger.ssid}`, `{trigger.state}` |
| `bluetooth_device` | `device` (its name), `state` (`connected`/`disconnected`) | `{trigger.device}`, `{trigger.state}` |
| `location` | `place` (`-6.2088,106.8456`), `radius` (100–1000), `state` (`enter`/`exit`) | `{trigger.state}` |
| `notification` | `package` (optional), `contains` (optional), `excludes` (optional; texts to leave out, separated by commas) | `{trigger.app}`, `{trigger.title}`, `{trigger.text}` |
| `app_opened` | `package`, `state` (`opened`/`closed`) | `{trigger.app}`, `{trigger.state}` |

A macro runs once at a time. Notifications that arrive during a run wait for their turn (up to 20); other events are skipped.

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
| `read_status` | `name` (a variable) |
| `http_request` | `method` (`GET`/`POST`), `url`, `body` (optional, POST only), `headers` (optional), `save_to` (optional variable). Tried up to three times when there is no connection or the server answers 429 or 503 |
| `start_activity` | `data` (a link, optional), `package` (optional), `action` (optional, default `android.intent.action.VIEW`), `extras` (optional) |
| `send_broadcast` | `action`, `package` (optional, but most apps only react when it is set), `extras` (optional) |
| `global_action` | `button` (`back`/`home`/`recents`/`notifications`/`lock`; `lock` needs Android 9) |
| `tap_text` | `package`, `text` |

`tap_text` taps the first visible item with exactly this text (or screen reader label), and stops the macro as failed when the app is not in front or has no such item. Put a `delay` after `launch_app`, because an app needs a moment to appear. The macro may stop working when the app changes its texts or language.

`read_status` saves the status of the phone as text in the variable `name`. With the name `status`, it also saves the numbers `status_ram` (percent used), `status_storage` (GB free), `status_battery` (percent), `status_temperature` (°C, of the battery) and `status_heat` (0 normal to 6 shutting down; empty before Android 10). Android does not let apps see the use of the processor.

`headers` holds one `Name: value` per line and `extras` one `name=value` per line; extras are always sent as text.

### Web requests

```json
{
  "name": "Forward a notification",
  "triggers": [
    { "type": "notification", "params": { "contains": "parcel" } }
  ],
  "actions": [
    {
      "type": "http_request",
      "params": {
        "method": "POST",
        "url": "https://example.com/notes",
        "headers": "Authorization: Bearer my-token\nX-Source: phone",
        "body": "{\"text\": \"{json:trigger.text}\"}"
      }
    }
  ]
}
```

- An answer other than 200–299, or none within 10 seconds, stops the macro as failed. A POST does not follow redirects.
- `save_to` keeps at most the first 8192 characters of the answer.
- A body starting with `{` or `[` is sent as JSON, any other as a form (`a=1&b=2`). A `Content-Type` header overrides this.
- Addresses, headers, bodies and answers are never written to the execution log. **They are part of the macro's text and of export files**, so remove passwords and tokens before you share a macro.
