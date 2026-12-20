# SCHOOL ESCAPE (Minecraft Java 1.20.1, Forge 47.x)

Roleplay a high school with AI teachers and students. Pass exams, earn dollars, avoid suspicion, graduate and win **$1,000,000**.
No other mods are required. This is a one-mod pack, so there are no dependency conflicts. 8 GB heap is plenty on 16 GB RAM (`jvm-args.txt`).

## Install
1. Install Minecraft Java 1.20.1 and Forge 1.20.1-47.2.0 (or newer 47.x).
2. Copy this folder's `mods/` and `config/` into your instance (`.minecraft` or a Prism/CurseForge/MultiMC instance). Make sure `mods/` contains `schoolescape-1.20.1-1.0.0.jar`.
3. Set JVM args from `jvm-args.txt` (Xmx 8G).
4. Create a new world (Superflat or Normal, Creative or Survival). On first join the school builds itself at spawn and you are teleported inside.

## Play
- Right-click a **teacher** for the menu: Take exam, Hand in exam, FINAL EXAM, record, shop, rules.
- Right-click a **student** to chat. Troublemakers sell cheat sheets.
- Daily schedule: Class (0-3000), Exam period (3000-5000), Recess, Lunch (6000-8000), Class, After school.
- Students sit at desks in class, walk to the cafeteria at lunch, wander and talk at recess. Teachers patrol, watch, and start/finish exams.
- Suspicion (action bar): sprinting, sneaking in exams, holding a cheat sheet, breaking blocks or hitting NPCs in view of teachers raise it. At the teacher's threshold they chase you: fine, detention, exam voided. Sneak behind their backs; strict teachers see farther.
- Money: exams pay, attendance bonus, fines cost. Shop: `/school shop` (lunch $5, cheat sheet $40, bribe hall monitor $75).
- Progression: Freshman to Senior (3 passed exams per year). Senior + 3 passes unlocks `/school final` (10 questions, 80%, suspicion under 50, no cheat sheet) for the **$1,000,000** reward and a Diploma.
- Multiplayer: `/school role teacher|student`. Teachers use `/school exam start|finish <players>`, `/school detention <player>` and earn salary.
- Ops: `/school build` (build another school at your feet), `/school set desk|cafeteria|detention`.

## Build the JAR
Push this repo to GitHub: the **Build School Escape Modpack** workflow builds the JAR and produces `SchoolEscape-Modpack.zip` (artifact). Or locally: `cd mod && gradle build` (JDK 17), jar in `mod/build/libs/`.
