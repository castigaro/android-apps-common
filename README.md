# android-apps-common

Gemeinsame Android-Bibliothek der appsonar-Apps: Basis-Theme
(`Theme.AppSonar`), Update-Erkennung (`UpdateChecker`/`UpdateUi`) und die
komplette KI-Provider-/API-Key-Verwaltung (`ProviderSettings`,
`ProviderSettingsController`, `ModelPricing`).

## Einbindung

Dieses Repository liegt als **Geschwister-Verzeichnis** neben den App-Repos
und wird von jeder App als Gradle-Modul eingebunden (`settings.gradle.kts`):

```kotlin
include(":common")
project(":common").projectDir = file("../android-apps-common/android")
```

Dazu in `app/build.gradle.kts`: `implementation(project(":common"))`.

Die CI der Apps checkt dieses Repository neben dem App-Repo aus und baut
immer gegen den aktuellen `main`-Stand.

## Grundsätze

- **Lokal gewinnt:** App-Ressourcen überstimmen gleichnamige Defaults der
  Bibliothek.
- Kein eigener Gradle-Wrapper — die Bibliothek wird nie allein gebaut; ihre
  Unit-Tests laufen in jeder App-CI über `testDebugUnitTest` mit.

## KI-Modelle: `ModelSet` und `LlmRequestParams`

Neuere Modelle denken vor der Antwort; das zählt auf das Token-Limit und
verlängert die Wartezeit. `LlmRequestParams` setzt je Modell die passenden
Parameter, `ModelSet.CURRENT` enthält die aktuellen Modelle. Beides gehört
zusammen – eine App stellt so um:

1. Im API-Client `LlmRequestParams.applyAnthropic(body, model, maxTokens)` bzw.
   `applyOpenAi(…)` statt eines eigenen `max_tokens`. Der optionale Parameter
   `effort` (`Effort.LOW` als Standard, `MEDIUM`, `HIGH`) lässt das Modell für
   anspruchsvolle Aufrufe gründlicher denken und gibt ihm mehr Token-Reserve.
2. `ModelSet.CURRENT` an `ProviderSettings.activeConfig(…)` und
   `ProviderSettingsController(…)` übergeben.

Ohne Angabe gilt `ModelSet.LEGACY`. **Achtung:** OpenAI schaltet `gpt-4o` und
`gpt-4o-mini` am **14.01.2027** ab; bis dahin sollten alle Apps mit
OpenAI-Anbindung umgestellt sein (`ModelSet.CURRENT` ersetzt sie durch
`gpt-6-luna`).

## Nach jedem Push auf `main`: App-Builds anstoßen

Eine Änderung hier betrifft alle Apps, aber deren Release-APKs bauen sich
nicht von selbst neu (bewusst kein PAT-Secret für einen automatischen
Cross-Repo-Trigger). Deshalb direkt nach dem Push die Build-Workflows über
die lokal angemeldete GitHub-CLI starten:

```powershell
foreach ($r in 'app-markdown-viewer','app-homesonar','app-storyteller',
               'app-nutrisonar','app-kap-krakenzahn',
               'app-the-llm-adventure','app-weightsonar') {
    gh workflow run build.yml -R "castigaro/$r"
}
```

## Lizenz

Copyright © 2026 Torsten Klein

Dieses Projekt steht unter der **GNU Affero General Public License v3.0 oder
später** (AGPL-3.0-or-later), siehe [LICENSE](LICENSE): Wer den Code — auch als
Netzwerkdienst — weiterverwendet oder verändert, muss den Quellcode unter
derselben Lizenz offenlegen. Eine kommerzielle Lizenz ist auf Anfrage möglich.
