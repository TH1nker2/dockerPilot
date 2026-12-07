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

The PilotMark identifies DockerPilot at sign-in and in the navigation. A single
dark summary panel groups resource totals and the Docker Engine connection
status. The surrounding workspace uses neutral surfaces and horizontal rules.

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

| Role | Light | Dark |
| --- | --- | --- |
| Canvas | `#F4F6F8` | `#101820` |
| Surface | `#FFFFFF` | `#18232E` |
| Primary text | `#182633` | `#EDF3F7` |
| Secondary text | `#475B6B` | `#C0CDD6` |
| Muted text | `#566B79` | `#A0B2C0` |
| Primary action fill | `#096A72` | `#70D4D3` |
| Primary action label | `#FFFFFF` | `#10252B` |

The filled primary button provides 6.33∶1 label contrast in light mode and
9.12∶1 in dark mode.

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
values such as counts, engine versions, refresh times and timestamps.

### Scale

| Use | Desktop size | Notes |
| --- | --- | --- |
| Page title | 22 px | Current destination |
| Section title | 16–19 px | Summary and card headings |
| Body | 13–14 px | Default reading size |
| Control label | 12–13 px | Never below 12 px |
| Navigation groups and table headers | 12 px | Sentence case |
| Resource counts | 26–36 px | Tabular figures |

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
- Dashboard totals use six columns above 1000 px and three columns below.

### Compact width

At 820 px and below, the sidebar becomes a dismissible off-canvas navigation
layer. A labelled menu button exposes it, the content area receives the full
viewport width, and choosing a destination closes the navigation. The current
area title can wrap in the compact header. At 1080 px and below, the account
menu offers password changes and sign-out. At 640 px and below, the language
button uses the short locale label. At 600 px and below, system information
uses one label-value pair per row and host monitoring cards stack vertically.

### Login

The same single-column sign-in panel serves all window sizes. Its maximum
width is 420 px. Both labelled fields and the submit button are 44 px high.

## 6. Components

- **Cards:** 12 px radius and a single border on a solid surface.
- **Summary:** six tabular resource counts share one panel. Engine connectivity
  has both a text label and a status indicator.
- **Resource toolbars:** filters and query controls form one group. Creation or
  pull is the filled primary action in the adjacent operation group.
- **Tables:** 12 px sentence-case headings, 42 px rows and horizontal dividers.
  Destructive actions retain their danger color.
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
- Compact navigation opens immediately and moves keyboard focus to the current section.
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
