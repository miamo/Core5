# Achievements System für Core5

## Übersicht

Das Achievements-System wurde vollständig in die Core5-App integriert und bietet eine umfassende Gamification-Erfahrung für Benutzer. Es verfolgt Fortschritte, belohnt Konsistenz und motiviert zu kontinuierlichen Verbesserungen.

## Achievement-Kategorien

### 1. Meilensteine (Milestones)
- **Ziel**: Erreichen spezifischer Zahlen bei Übungen
- **Beispiele**: 
  - Handstand: 5, 30, 60 Sekunden
  - Plank: 1, 3, 5 Minuten
  - Push-ups: 10, 50, 100 Wiederholungen
  - Pull-ups: 5, 20, 50 Wiederholungen
  - Squats: 20, 50, 200 Wiederholungen

### 2. Streaks
- **Ziel**: Konsistente tägliche/wöchentliche Fortschritte
- **Beispiele**:
  - Handstand: 5 Tage in Folge
  - Plank: 7 Tage in Folge
  - Push-ups: 7 Tage in Folge
  - Pull-ups: 7 Tage in Folge
  - Squats: 30 Tage in Folge

### 3. Herausforderungen (Challenges)
- **Ziel**: Spezielle schwierige Variationen
- **Beispiele**:
  - Handstand: Ohne Wand, mit Drehung
  - Plank: Mit Gewicht
  - Push-ups: Pseudo Planche, Pike Push-ups
  - Pull-ups: Muscle Up, L-Sit Pull-up
  - Squats: Pistol Squat, Sprung-Squats

### 4. Level
- **Ziel**: Bronze-Silber-Gold Progression
- **System**: Jede Kategorie hat verschiedene Schwierigkeitsgrade

### 5. Sozial
- **Ziel**: Community und wettbewerbsorientierte Achievements
- **Beispiele**: Ranglistenplatz, Gruppenstreak, Duell gewonnen, Charity-Aktion

## Technische Implementierung

### Datenbank-Struktur

#### Tabelle: `achievements`
- `id`: Eindeutige ID
- `name`: Name des Achievements
- `description`: Beschreibung
- `category`: Kategorie (MILESTONE, STREAK, CHALLENGE, LEVEL, SOCIAL)
- `type`: Typ (TIME_BASED, REP_BASED, STREAK_BASED, SKILL_BASED, COMMUNITY_BASED)
- `targetValue`: Zielwert (z.B. 60 Sekunden, 10 Wiederholungen)
- `unit`: Einheit (Sekunden, Wiederholungen, Tage)
- `level`: Level (BRONZE, SILVER, GOLD, PLATINUM, DIAMOND)
- `points`: Punkte für das Erreichen
- `exerciseName`: Übungsname (optional)
- `isCompleted`: Abgeschlossen-Status
- `progress`: Aktueller Fortschritt

#### Tabelle: `achievement_progress`
- Verfolgt den Fortschritt jedes Benutzers für jedes Achievement
- `achievementId`: Referenz zum Achievement
- `userId`: Referenz zum Benutzer
- `currentValue`: Aktueller Wert
- `targetValue`: Zielwert
- `isCompleted`: Abgeschlossen-Status

#### Tabelle: `achievement_unlocks`
- Protokolliert alle freigeschalteten Achievements
- `achievementId`: Referenz zum Achievement
- `userId`: Referenz zum Benutzer
- `unlockedAt`: Zeitstempel der Freischaltung
- `unlockedValue`: Tatsächlicher Wert bei Freischaltung

### Services

#### AchievementService
- Verwaltet Achievement-Logik
- Überprüft Fortschritt basierend auf Workout-Sessions
- Schaltet Achievements frei
- Aktualisiert Benutzer-Punkte

#### AchievementRepository
- Datenzugriff für Achievements
- Abfragen nach Kategorie, Typ, Übung
- Fortschrittsverfolgung
- Statistiken

### UI-Komponenten

#### AchievementsFragment
- Hauptansicht aller Achievements
- Kategorie-Filterung
- Fortschrittsanzeige
- Statistiken

#### AchievementsAdapter
- RecyclerView-Adapter für Achievement-Listen
- Zeigt Fortschritt, Level und Status an
- Interaktive Elemente

#### AchievementsViewModel
- Verwaltet Achievement-Daten
- Lädt Achievements nach verschiedenen Kriterien
- Behandelt Benutzerinteraktionen

## Integration in bestehende App

### WorkoutFragment
- Überprüft Achievement-Fortschritt nach jeder Übung
- Ruft `AchievementService.checkAchievementProgress()` auf
- Zeigt Benachrichtigungen für freigeschaltete Achievements

### Benutzerprofil
- Neues Feld `totalPoints` für gesammelte Achievement-Punkte
- Punkte werden automatisch aktualisiert

### Navigation
- Achievements-Tab in der Hauptnavigation
- Zugriff über Bottom Navigation

## Benutzerfreundlichkeit

### Fortschrittsanzeige
- Visuelle Fortschrittsbalken für jedes Achievement
- Farbkodierung nach Kategorie und Level
- Klare Anzeige von abgeschlossenen vs. laufenden Achievements

### Kategorisierung
- Chips für einfache Filterung nach Kategorien
- Übersichtliche Gruppierung ähnlicher Achievements

### Motivation
- Sofortige Rückmeldung bei Fortschritt
- Punkte-System für Gamification
- Verschiedene Schwierigkeitsgrade für alle Fitness-Level

## Erweiterte Funktionen

### Automatische Verfolgung
- Fortschritt wird automatisch basierend auf Workout-Daten aktualisiert
- Keine manuelle Eingabe erforderlich
- Echtzeit-Updates

### Personalisierung
- Achievements werden pro Benutzer verfolgt
- Individuelle Fortschrittsanzeige
- Anpassbare Schwierigkeitsgrade

### Soziale Features
- Öffentliche Achievements für Leaderboards
- Teilen von Erfolgen
- Community-Herausforderungen

## Zukunftige Erweiterungen

### Neue Achievement-Typen
- Kombinations-Achievements (mehrere Übungen)
- Zeitbasierte Herausforderungen (Monatsziele)
- Spezielle Events (Sommer-Challenge, Winter-Workout)

### Erweiterte Gamification
- Badges und Trophäen
- Level-System basierend auf Punkten
- Belohnungen für Meilensteine

### Community-Features
- Freundeslisten
- Gruppen-Herausforderungen
- Globale Ranglisten

## Fazit

Das Achievements-System bietet eine umfassende Gamification-Lösung, die Benutzer motiviert, ihre Fitness-Ziele zu erreichen. Durch die Kombination aus automatischer Fortschrittsverfolgung, klarer Kategorisierung und motivierenden Belohnungen schafft es eine engagierende und lohnende Trainingserfahrung.
