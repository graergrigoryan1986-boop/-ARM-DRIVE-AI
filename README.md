# ARM DRIVE AI

Android MVP for learning road traffic rules and practising driving situations in Armenia.

## MVP 0.1.0
- Kotlin + Jetpack Compose
- Armenian, Russian and English interface
- Licence category selector: A, B, C, D, BE, CE, DE, AM
- Traffic-rules learning section
- Interactive sample quiz with answer feedback and simple score tracking
- 2D intersection sketch

## Run
1. Open this repository root in Android Studio with JDK 17.
2. Install Android SDK Platform 35 if prompted.
3. Sync Gradle and run the app on an emulator or Android device.

## Content status
The included quiz is an illustrative sample, not an official Armenian exam question. Legal explanations, signs and the full question bank must be checked against current official Armenian sources before release. 3D scenarios, saved progress, expanded categories and AI explanations are planned for later iterations.

## Planned advanced learning and driver-assistance features

### 1. Illustrated questions with automatic animations
- Present a road situation as an illustration or diagram with a question and answer choices.
- After the learner selects an answer, automatically play an animation showing the correct maneuver when the answer is correct.
- For an incorrect answer, show an animation of the selected unsafe/incorrect maneuver, then demonstrate the correct maneuver.
- Explain the rule and why the selected answer was incorrect.
- Build scenarios from verified Armenian traffic rules; do not teach unverified maneuvers as legal requirements.

### 2. Camera-based road-scene recognition and voice guidance
- With the user's explicit camera permission, analyze the live forward-facing road view.
- Aim to recognize road signs, traffic-light states, pedestrian crossings, lane markings, intersections, and relevant hazards.
- Provide concise spoken alerts and learning tips, such as warning that a pedestrian crossing or a speed-limit sign is ahead.
- Treat recognition as driver assistance and educational guidance only, never as autonomous driving or a replacement for the driver's observation, judgment, road signs, or official instructions.
- Design for minimal distraction: voice-first alerts, no requirement to look at the phone while moving, configurable alert frequency, and clear limits when visibility or confidence is poor.
- Evaluate camera processing latency, night/rain/glare performance, false detections, privacy, battery use, and device mounting before release.
- The app must not claim that it can reliably detect every sign or traffic light until validated in real Armenian road conditions.

These are planned features, not yet implemented in the current MVP.
