# DockerPilot UI Design System

## 1. Product design position

DockerPilot is an **operations deck**, not a generic administration
template. Its first job is to help an operator answer three questions:

1. Is the host healthy?
2. What is running or changing?
3. What needs intervention now?

The interface therefore prioritizes operating signals over decorative
content. Containers, images, Compose projects, networks and volumes remain
familiar management tools, while status, freshness and intervention points
form the visual hierarchy.

The signature element is the **PilotMark**: a restrained heading indicator
used once in the primary brand position. The low-contrast chart grid and
short signal line reinforce navigation and runtime state without turning the
workspace into an instrument-panel costume.

## 2. Design principles

### Signal before surface

The dashboard opens with engine connectivity, resource totals, unknown
sampling states and recent abnormal exits. Decorative cards and explanatory
copy never outrank those signals.

### One color, one meaning

Teal is the product accent and primary action color. Green only means a live
or connected state. Amber only means warning or risk. Red only means danger
or failure. Infrastructure counts never use warning colors merely because
their value is non-zero.

### Familiar controls, specific composition

Buttons, tables, dialogs and form controls keep standard Element Plus
behavior. Product identity comes from navigation grouping, typography,
spacing, the navigation mark and the dashboard's operating language.

### Calm by default

Polling does not block the workspace. Background refresh failures stay
inside the dashboard instead of repeatedly interrupting the operator with
global toasts. Motion is reserved for first appearance and navigation.

## 3. Color

### Light appearance

| Role | Token | Value | Contrast against surface |
| --- | --- | --- | --- |
| Page | `--dp-bg-page` | `#EEF3F4` | — |
| Surface | `--dp-bg-surface` | `#FFFFFF` | — |
| Primary text | `--dp-text-primary` | `#10252D` | 15.85:1 |
| Secondary text | `--dp-text-secondary` | `#50666D` | 6.07:1 |
| Muted text | `--dp-text-muted` | `#5F7379` | 4.98:1 |
| Accent | `--dp-accent` | `#0B6F82` | 5.82:1 |
| Live | `--dp-signal-live` | `#0B7A55` | signal only |
| Warning | `--dp-signal-warning` | `#A35E00` | signal only |
| Danger | `--dp-signal-danger` | `#B42318` | signal only |

### Dark appearance

| Role | Token | Value | Contrast against surface |
| --- | --- | --- | --- |
| Page | `--dp-bg-page` | `#08141A` | — |
| Surface | `--dp-bg-surface` | `#0F2027` | — |
| Primary text | `--dp-text-primary` | `#EEF7F8` | 15.36:1 |
| Secondary text | `--dp-text-secondary` | `#B6C9CD` | 9.73:1 |
| Muted text | `--dp-text-muted` | `#8AA4AA` | 6.35:1 |
| Accent | `--dp-accent` | `#59C8D8` | 8.50:1 |
| Live | `--dp-signal-live` | `#66D7A4` | signal only |
| Warning | `--dp-signal-warning` | `#F3B45D` | signal only |
| Danger | `--dp-signal-danger` | `#FF8F84` | signal only |

All semantic colors are CSS custom properties. The browser `theme-color`
metadata is synchronized before the first Vue render to prevent a white
flash when dark mode is restored.

## 4. Typography

### Families

- **Interface and prose:** native system UI stack through `--dp-font-ui`.
- **Metrics, status codes and serials:** `--dp-font-data`.
- **Product display moments:** the same system UI face with tighter tracking;
  no second display font is introduced.

System UI is used for controls because it preserves platform familiarity and
small-size legibility. Monospace is deliberately limited to machine-readable
values such as counts, engine versions, refresh times and grouping labels.

### Scale

| Use | Desktop size | Notes |
| --- | --- | --- |
| Page title | 26–36 px, responsive | Dashboard operating picture |
| Section title | 18 px | Topbar context and card emphasis |
| Body | 13–14 px | Default reading size |
| Control label | 12–13 px | Never below 12 px |
| Metadata | 10–11 px | Minimum; monospace where appropriate |
| Hero statement | 30–49 px | Login story only |

Weights stay between 560 and 720. Thin weights are not used for small text.

## 5. Layout

### Regular desktop

```text
┌───────────────┬─────────────────────────────────────────────┐
│ brand         │ current area          global controls      │
├───────────────┼─────────────────────────────────────────────┤
│ Overview      │ operating title + engine summary            │
│ Resources     │ 6 signal cards in one row when space allows  │
│ Observe       │ engine detail             resource usage    │
│ Govern        │ exceptions                         shortcuts│
└───────────────┴─────────────────────────────────────────────┘
```

- Sidebar: 228 px, grouped as Overview / Resources / Observe / Govern.
- Header: 64 px, context on the leading edge, utilities on the trailing edge.
- Main padding: 24 px.
- Dashboard signal grid: six columns above 1180 px, three columns at medium
  widths and two columns on compact screens.

### Compact width

At 820 px and below, the sidebar becomes a dismissible off-canvas navigation
layer. A labelled menu button exposes it, the content area receives the full
viewport width, and choosing a destination closes the navigation. The current
area title can wrap in the compact header. At 1080 px and below, the account
menu offers password changes and sign-out. At 640 px and below, the language
button uses the short locale label. At 600 px and below, system information
uses one label-value pair per row and host monitoring cards stack vertically.

### Login

The login page uses a two-column split: a brief product statement on the
leading side and a focused credential panel on the trailing side. Below 860 px
the statement becomes a compact banner above the form.

## 6. Components

- **Cards:** 16 px radius, one-pixel semantic border, no decorative shadow in
  the resting state.
- **Signal cards:** one 3 px state rail, a plain-language label and a
  monospaced count. Only running, stopped and accent tones are used.
- **Tables:** uppercase data headings, 46 px rows, subtle hover color and
  preserved horizontal alignment. Destructive operations use the danger role.
- **Inputs:** 36–46 px height, visible border, accent focus ring and persistent
  keyboard focus outline.
- **Dialogs and drawers:** Attach overlays to the document body so they cover
  the viewport. Dialogs use an 18 px radius, border and float shadow. The
  dialog body scrolls when needed and its header and actions stay visible.
- **Theme and language:** retained in the top bar because both are confirmed
  product capabilities.

## 7. Motion

There is one orchestrated motion language:

- Page content enters with a 5 px upward move and fade over 260 ms.
- The login composition enters with an 8 px move and fade over 360 ms.
- Sidebar state changes use a 180 ms transform and visibility transition.
- Hover and focus transitions are limited to 160–180 ms.

Polling, table interactions and frequent controls do not animate. When the
user prefers reduced motion, all animation and transition durations collapse
to effectively zero.

## 8. Accessibility floor

- Body and metadata text meet at least 4.5:1 contrast in both appearances.
- Keyboard focus is always visible with a 2 px accent outline.
- Icon-only controls have accessible labels and native titles.
- Status is communicated by text and shape as well as color.
- Off-canvas navigation is hidden from focus order while closed.
- `prefers-reduced-motion`, `prefers-reduced-transparency` and
  `prefers-contrast: more` have explicit responses.
- Layout remains functional at a 320 px minimum viewport width.

## 9. Source of truth

Runtime tokens live in `frontend/src/styles/theme.css`. Brand composition is
implemented in `frontend/src/layouts/MainLayout.vue` and
`frontend/src/components/PilotMark.vue`; the operating picture is implemented
in `frontend/src/views/Dashboard.vue`.

## 10. User-facing copy

The interface describes user goals and actions, not system implementation.
JWT details, polling intervals, Socket integration, internal protocols and
decorative runtime labels stay out of the product UI. Copy must not repeat the
page title or narrate behavior that the controls already make clear.

See `docs/COPY_GUIDELINES.md` for the full rules. Run `npm run check:copy` in
the frontend project; the same check runs before every production build.
