# WarpNest 1.2.0

Plugin per Paper 26.4, compilato con Java 25 e Paper API `26.4.build.71-alpha`. La compilazione è riuscita; il plugin non è stato testato su un server Paper reale. Verificare su un server di prova prima della produzione.

## Installazione e aggiornamento

Spegni il server, fai un backup di `plugins/WarpNest/`, rimuovi il precedente JAR WarpNest dalla cartella `plugins` e copia `WarpNest-1.2.0.jar`. Riavvia il server. Non lasciare entrambi i JAR nella cartella. Le posizioni esistenti in `plugins/WarpNest/luoghi.yml` vengono mantenute.

## Luoghi

- `/salva <nome>` salva la tua posizione; il nome può contenere fino a 32 lettere, numeri, trattini e underscore.
- `/vai <nome>` ti porta al luogo personale salvato.
- `/luoghi` elenca i tuoi luoghi.
- `/elimina <nome>` elimina un luogo.

## Richieste

- `/vado <giocatore>` chiede di raggiungere un giocatore.
- `/vieni <giocatore>` invita un giocatore a raggiungerti.
- `/si [giocatore]` accetta; `/no [giocatore]` rifiuta una richiesta. Se ci sono più richieste specifica il nome.
- `/annulla <giocatore>` annulla una richiesta inviata.
- `/ignora <giocatore>` ignora o riattiva le sue richieste.
- `/auto` attiva/disattiva l'accettazione automatica delle richieste `/vado` ricevute, non degli inviti `/vieni`.
- `/accesso` blocca o riabilita gli arrivi alla tua posizione.
- `/blocca <giocatore>` blocca o sblocca i teletrasporti con quel giocatore in entrambe le direzioni.

Le richieste scadono dopo 60 secondi per impostazione predefinita. Il valore `timeout-seconds` in `plugins/WarpNest/config.yml` può essere modificato tra 5 e 600; usa `/ricarica` per applicarlo. Le preferenze persistono in `luoghi.yml`; le richieste in attesa no.

## Utilità e amministrazione

- `/morte` ti teletrasporta al punto della tua ultima morte. Il punto viene salvato anche dopo i riavvii; il mondo deve essere caricato.
- `/torna` torna alla posizione prima dell'ultimo teletrasporto della sessione. Non persiste dopo la disconnessione.
- `/menu` mostra i pulsanti interattivi in chat.
- `/info` mostra versione e impostazioni.
- `/tutti` invita tutti i giocatori a raggiungerti: ogni giocatore deve accettare.
- `/riporta <giocatore>` riporta un giocatore alla sua posizione precedente.
- `/ricarica` ricarica configurazione e luoghi, cancellando le richieste in attesa.

Gli ultimi tre comandi richiedono `warpnest.admin` (predefinito: OP). Gli altri richiedono `warpnest.use` (predefinito: tutti).

Il plugin non controlla che le destinazioni siano sicure. Gli altri plugin potrebbero usare comandi con lo stesso nome: in caso di conflitto usa il prefisso, ad esempio `/warpnest:menu`.

## Compilazione

Con JDK 25 e Gradle 9.1 o superiore, esegui `gradle clean build`. Il JAR si trova in `build/libs/WarpNest-1.2.0.jar`. Versione esatta della API in `gradle.properties`.
