# SmartQibla

A lightweight, fully offline Android app that finds the Qibla direction — built for phones that don't have a compass (magnetometer) sensor.

## Why SmartQibla?

Most Qibla-finder apps assume your phone has a magnetometer to act as a compass. Mine doesn't — a lot of budget Android phones ship without one, and some also lack a gyroscope. Rather than ship an app that silently fails on that hardware, SmartQibla works around it entirely using something every phone has: GPS.

## How it works

- Calculates the great-circle bearing from your GPS coordinates to the Kaaba, and the distance to it.
- Since there's no compass to tell the phone which way it's facing, you calibrate by **walking**: take a few steps in a straight line and the app reads your direction of travel from the GPS course. The app collects a few GPS course readings and averages the ones that agree, which smooths out GPS jitter; if the readings never settle it still uses the best available estimate after a few seconds, so having a GPS course is always enough to calibrate.
- It works just as well in a moving train or car: the vehicle's direction of travel takes the place of your walking direction, and a small hint on the main screen says so.
- An Islamic-style compass dial then shows which way to turn: a gold needle points at the Qibla, a small Kaaba badge marks it on the dial, and the dial glows when you are facing the Qibla.

Requires Android 10 or later.

## Author

**AbuKaram01** — <abukaram01@proton.me>

## License

Copyright (C) 2026 AbuKaram01.

MIT — see [LICENSE](LICENSE).
