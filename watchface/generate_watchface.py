#!/usr/bin/env python3
"""Generate res/raw/watchface.xml for the Another Hour WFF watch face.

WFF has no loop/template mechanism, so the 60 tick marks and 12 numerals
are emitted as individual elements by this script. Re-run after editing:

    python3 watchface/generate_watchface.py
"""
import math
import os

W = 450          # dial size (WFF abstract coordinate space)
C = W / 2        # center

# --- Another Hour color tokens (must match app Theme.kt) ---
LIGHT = dict(bg="#FFFAFAF7", ink="#FF1A1A1A", soft="#FF525252",
             faint="#FFA0A0A0", accent="#FFC8322B")
DARK = dict(bg="#FF0F0F0E", ink="#FFFAFAF7", soft="#FFC4C4C0",
            faint="#FF6B6B66", accent="#FFE63946")

# --- Another Hour time expressions (Classic mode) ---
# realMin = minutes since 00:00 (second precision)
# before 23:00: scaled = realMin * 24/23 (compressed, forward)
# from  23:00: scaled = 1440 - realMin = 60 -> 0 (Another Hour, rewind)
REAL_MIN = "([HOUR_0_23] * 60 + [MINUTE_SECOND])"
SM = f"({REAL_MIN} * (24.0 / 23.0))"
SM_AH = f"(1440 - {REAL_MIN})"
IS_DAY = "[HOUR_0_23] &lt; 23"

HOUR_ANGLE = f"{IS_DAY} ? (({SM} % 720) / 2) : ({SM_AH} / 2)"
MINUTE_ANGLE = f"{IS_DAY} ? (({SM} % 60) * 6) : ({SM_AH} * 6)"
# Second hand ticks (step motion), matching app TimeCalculator:
# day = scaled seconds (one tick per ~0.958 real s, slightly fast on purpose),
# AH = true 1-second ticks, rewinding. Needs ms precision so the tick
# boundary lands at the right sub-second moment.
SCALED_SEC = ("(([HOUR_0_23] * 3600 + [MINUTE] * 60 + [SECOND_MILLISECOND])"
              " * (24.0 / 23.0))")
SECOND_ANGLE = (f"{IS_DAY} ? (floor({SCALED_SEC} % 60) * 6)"
                f" : (360 - [SECOND] * 6)")


def ticks(colors):
    """60 tick marks, full bleed: hour ticks long/ink, minute ticks short/faint."""
    out = []
    for i in range(60):
        is_hour = i % 5 == 0
        length = 24 if is_hour else 12
        width = 6 if is_hour else 2
        color = colors["ink"] if is_hour else colors["faint"]
        x = int(C - width / 2)
        out.append(
            f'      <Group name="tick{i}" x="0" y="0" width="{W}" height="{W}" '
            f'pivotX="0.5" pivotY="0.5" angle="{i * 6}">\n'
            f'        <PartDraw x="{x:g}" y="7" width="{width}" height="{length}">\n'
            f'          <Rectangle x="0" y="0" width="{width}" height="{length}">'
            f'<Fill color="{color}" /></Rectangle>\n'
            f'        </PartDraw>\n'
            f'      </Group>'
        )
    return "\n".join(out)


def numerals(colors):
    """Hour numerals 1-12 at fixed positions (kept upright)."""
    out = []
    r = 160
    bw, bh = 68, 56
    for h in range(1, 13):
        theta = math.radians(h * 30)
        x = C + r * math.sin(theta)
        y = C - r * math.cos(theta)
        out.append(
            f'      <PartText x="{round(x - bw / 2)}" y="{round(y - bh / 2)}" '
            f'width="{bw}" height="{bh}">\n'
            f'        <Text align="CENTER"><Font family="SYNC_TO_DEVICE" size="46" '
            f'weight="MEDIUM" color="{colors["ink"]}">{h}</Font></Text>\n'
            f'      </PartText>'
        )
    return "\n".join(out)


def hand(name, angle_expr, x, y, w, h, corner, color, ambient_hidden=True):
    variant = ('\n          <Variant mode="AMBIENT" target="alpha" value="0" />'
               if ambient_hidden else "")
    return (
        f'      <Group name="{name}" x="0" y="0" width="{W}" height="{W}" '
        f'pivotX="0.5" pivotY="0.5" angle="0">\n'
        f'        <Transform target="angle" value="{angle_expr}" />\n'
        f'        <PartDraw x="{x:g}" y="{y:g}" width="{w:g}" height="{h:g}">{variant}\n'
        f'          <RoundRectangle x="0" y="0" width="{w:g}" height="{h:g}" '
        f'cornerRadiusX="{corner:g}" cornerRadiusY="{corner:g}">'
        f'<Fill color="{color}" /></RoundRectangle>\n'
        f'        </PartDraw>\n'
        f'      </Group>'
    )


def dial(colors):
    """One full dial (background, ticks, numerals, brand, hands, cap)."""
    parts = [
        f'      <PartDraw x="0" y="0" width="{W}" height="{W}">\n'
        f'        <Rectangle x="0" y="0" width="{W}" height="{W}">'
        f'<Fill color="{colors["bg"]}" /></Rectangle>\n'
        f'      </PartDraw>',
        ticks(colors),
        numerals(colors),
        # brand text above center
        f'      <PartText x="{C - 90:g}" y="128" width="180" height="26">\n'
        f'        <Text align="CENTER"><Font family="SYNC_TO_DEVICE" size="19" '
        f'color="{colors["soft"]}">Another Hour</Font></Text>\n'
        f'      </PartText>',
        # hour hand: length 118, tail 16
        hand("hour", HOUR_ANGLE, C - 6, C - 118, 12, 134, 6, colors["ink"],
             ambient_hidden=False),
        # minute hand: length 172, tail 14
        hand("minute", MINUTE_ANGLE, C - 4, C - 172, 8, 186, 4, colors["ink"],
             ambient_hidden=False),
        # second hand: length 208, tail 36 (hidden in ambient)
        hand("second", SECOND_ANGLE, C - 2, C - 208, 4, 244, 2,
             colors["accent"]),
        # center cap
        f'      <PartDraw x="{C - 9:g}" y="{C - 9:g}" width="18" height="18">\n'
        f'        <Ellipse x="0" y="0" width="18" height="18">'
        f'<Fill color="{colors["accent"]}" /></Ellipse>\n'
        f'      </PartDraw>\n'
        f'      <PartDraw x="{C - 3:g}" y="{C - 3:g}" width="6" height="6">\n'
        f'        <Ellipse x="0" y="0" width="6" height="6">'
        f'<Fill color="{colors["bg"]}" /></Ellipse>\n'
        f'      </PartDraw>',
    ]
    return "\n".join(parts)


def ambient_overlay():
    """Minimal dark ambient face: black bg, 12 ticks, hour+minute hands.

    Base alpha 0 (invisible in interactive), shown only in ambient.
    """
    tick_parts = []
    for i in range(12):
        tick_parts.append(
            f'        <Group name="amb_tick{i}" x="0" y="0" width="{W}" height="{W}" '
            f'pivotX="0.5" pivotY="0.5" angle="{i * 30}">\n'
            f'          <PartDraw x="{C - 2:g}" y="7" width="4" height="20">\n'
            f'            <Rectangle x="0" y="0" width="4" height="20">'
            f'<Fill color="{DARK["soft"]}" /></Rectangle>\n'
            f'          </PartDraw>\n'
            f'        </Group>'
        )
    amb_hand_h = (
        f'        <Group name="amb_hour" x="0" y="0" width="{W}" height="{W}" '
        f'pivotX="0.5" pivotY="0.5" angle="0">\n'
        f'          <Transform target="angle" value="{HOUR_ANGLE}" />\n'
        f'          <PartDraw x="{C - 3:g}" y="{C - 118:g}" width="6" height="134">\n'
        f'            <RoundRectangle x="0" y="0" width="6" height="134" '
        f'cornerRadiusX="3" cornerRadiusY="3"><Fill color="{DARK["ink"]}" />'
        f'</RoundRectangle>\n'
        f'          </PartDraw>\n'
        f'        </Group>'
    )
    amb_hand_m = (
        f'        <Group name="amb_minute" x="0" y="0" width="{W}" height="{W}" '
        f'pivotX="0.5" pivotY="0.5" angle="0">\n'
        f'          <Transform target="angle" value="{MINUTE_ANGLE}" />\n'
        f'          <PartDraw x="{C - 2:g}" y="{C - 172:g}" width="4" height="186">\n'
        f'            <RoundRectangle x="0" y="0" width="4" height="186" '
        f'cornerRadiusX="2" cornerRadiusY="2"><Fill color="{DARK["ink"]}" />'
        f'</RoundRectangle>\n'
        f'          </PartDraw>\n'
        f'        </Group>'
    )
    ticks_xml = "\n".join(tick_parts)
    return (
        f'      <Group name="ambient" x="0" y="0" width="{W}" height="{W}" alpha="0">\n'
        f'        <Variant mode="AMBIENT" target="alpha" value="255" />\n'
        f'        <PartDraw x="0" y="0" width="{W}" height="{W}">\n'
        f'          <Rectangle x="0" y="0" width="{W}" height="{W}">'
        f'<Fill color="#FF000000" /></Rectangle>\n'
        f'        </PartDraw>\n'
        f'{ticks_xml}\n'
        f'{amb_hand_h}\n'
        f'{amb_hand_m}\n'
        f'        <PartDraw x="{C - 6:g}" y="{C - 6:g}" width="12" height="12">\n'
        f'          <Ellipse x="0" y="0" width="12" height="12">'
        f'<Fill color="{DARK["ink"]}" /></Ellipse>\n'
        f'        </PartDraw>\n'
        f'      </Group>'
    )


def tap_launch():
    """Full-dial transparent tap area: tap anywhere -> launch the demo app.

    WFF `Launch` (Wear OS 4+) fires the app module's MainActivity, which
    keeps the screen on for the configured demo duration ("doya mode").
    """
    target = ("com.kaneko.anotherhourowearos/"
              "com.kaneko.anotherhourowearos.MainActivity")
    return (
        f'      <PartDraw x="0" y="0" width="{W}" height="{W}">\n'
        f'        <Launch target="{target}" />\n'
        f'        <Rectangle x="0" y="0" width="{W}" height="{W}">'
        f'<Fill color="#00000000" /></Rectangle>\n'
        f'      </PartDraw>'
    )


xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- GENERATED by generate_watchface.py - edit the script, not this file. -->
<WatchFace width="{W}" height="{W}" clipShape="CIRCLE">
  <Scene backgroundColor="{LIGHT["bg"]}">
    <Condition>
      <Expressions>
        <Expression name="isAnotherHour"><![CDATA[[HOUR_0_23] >= 23]]></Expression>
      </Expressions>
      <Compare expression="isAnotherHour">
{dial(DARK)}
      </Compare>
      <Default>
{dial(LIGHT)}
      </Default>
    </Condition>
{ambient_overlay()}
{tap_launch()}
  </Scene>
</WatchFace>
'''

out = os.path.join(os.path.dirname(__file__), "src", "main", "res", "raw",
                   "watchface.xml")
os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, "w") as f:
    f.write(xml)
print(f"wrote {out} ({len(xml)} bytes)")
