# WarpNest 1.0.0 — Plugin per Paper 26.4

Salva i tuoi luoghi preferiti e teletrasportati con un comando sul tuo server Minecraft.

## Requisiti

- Server **Paper 26.4** (Paper API 26.4.build.71-alpha)
- **Java 25** (obbligatorio per Paper 26.x)

## Comandi

| Comando | Descrizione |
|---|---|
| `/salva <nome>` | Salva la tua posizione attuale con il nome dato |
| `/vai <nome>` | Teletrasportati in un luogo salvato |
| `/luoghi` | Mostra tutti i tuoi luoghi salvati |
| `/elimina <nome>` | Elimina un luogo salvato |

Esempio: `/salva casa` → allontanati → `/vai casa`.

I nomi possono contenere da 1 a 32 caratteri tra lettere, numeri, trattini (`-`) e underscore (`_`).
I luoghi sono **personali** (unici per giocatore) e persistono dopo il riavvio del server.
Il plugin salva anche direzione dello sguardo (yaw/pitch) e mondo di appartenenza.

> ⚠️ Salva solo posizioni sicure: il plugin non controlla i blocchi di destinazione
> (ad esempio, non verifica che il punto di arrivo sia asciutto o al sicuro).

## Permessi

| Permesso | Effetto | Predefinito |
|---|---|---|
| `warpnest.use` | Usa tutti i comandi di WarpNest | `true` (tutti i giocatori) |

Per riservare i comandi solo ad alcuni giocatori, imposta `default: false` nel
`plugin.yml` e assegna il permesso con il tuo plugin di permessi (es. LuckPerms).

## Installazione

1. Spegni il server.
2. Copia `WarpNest-1.0.0.jar` nella cartella `plugins` del server.
3. Riavvia il server.
4. In gioco digita `/salva casa`, allontanati e usa `/vai casa` per provare.

I dati vengono creati automaticamente in `plugins/WarpNest/luoghi.yml`.
Effettua backup regolari di questa cartella.

## Compilazione dai sorgenti

Requisiti: **JDK 25** e **Gradle 9.1 o superiore**.

```bash
gradle clean build
```

Il JAR compilato si trova in `build/libs/WarpNest-1.0.0.jar`.

### Aggiornare la versione di Paper API

Modifica `gradle.properties`:

```properties
paperVersion=26.4.build.71-alpha
apiVersion=26.4
```

Poi ricompila con `gradle clean build` e prova il plugin su un server di test
prima di metterlo in produzione.

## Struttura del progetto

```
WarpNest/
├── build.gradle.kts          # configurazione build (Gradle Kotlin DSL)
├── settings.gradle.kts       # nome del progetto
├── gradle.properties         # versioni Paper API / API
├── src/main/java/it/warpnest/
│   └── WarpNest.java         # codice del plugin
└── src/main/resources/
    └── plugin.yml            # comandi, permessi e metadati
```

## Licenza

Uso libero per il tuo server. Buon divertimento!

Nota: compilato con una build alpha della Paper API 26.4. Non è stato eseguito un test su un server Paper reale; verifica il funzionamento su un server di prova prima dell’uso in produzione.
