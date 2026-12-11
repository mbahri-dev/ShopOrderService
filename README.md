# ShopOrderService

Eine Java-Konsolenanwendung zur Verwaltung von Produkten, Bestellungen
und Lagerbeständen. Beim Start stehen zehn Produkte mit jeweils zehn
Stück zur Verfügung.

[![Java CI with Maven](https://github.com/mbahri-dev/ShopOrderService/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/mbahri-dev/ShopOrderService/actions/workflows/ci.yml)

## Funktionen

- Produkte anzeigen, suchen, hinzufügen und entfernen
- EAN-Produkte per Windows-Dateidialog aus einer CSV-Datei importieren
- Bestellungen mit Stückzahlen aufgeben, ändern und stornieren
- Preise und Gesamtsummen in Euro anzeigen
- Bestände prüfen und Wareneingänge sowie Warenausgänge buchen
- Lageränderungen mit Bestell-ID, Belegnummer oder Importdatei protokollieren

Das Bestell-Repository ist über das Interface `OrderRepo` austauschbar.
`Main` verwendet `OrderMapRepo`. Alternativ steht `OrderListRepo` zur Verfügung.
Die Anwendung hält ihre Daten während der laufenden Sitzung im Arbeitsspeicher.

## Voraussetzungen

- JDK 27 und Maven
- Eine grafische Windows-Sitzung für den Windows-Dateidialog

## Programm starten

Öffne das Projekt in IntelliJ IDEA als Maven-Projekt und starte
[`Main.java`](src/main/java/org/example/Main.java) über das grüne Dreieck.

In PowerShell kannst du im Projektordner das Programm mit seinen
Laufzeitabhängigkeiten bauen und starten.

```powershell
mvn package dependency:copy-dependencies "-DincludeScope=runtime"
java -cp "target/ShopOrderService-1.0-SNAPSHOT.jar;target/dependency/*" org.example.Main
```

## CSV-Import

Gib im Menü `10` ein und wähle im Dateidialog
[`ean-beispiel.csv`](ean-beispiel.csv) aus. Mit `1` siehst du die importierten
Produkte und ihre Bestände.

Eigene CSV-Dateien werden in UTF-8 gelesen. Die Kopfzeile enthält die
Spalten `ean`, `name` und `preis`. `bestand` ist optional und hat
standardmäßig den Wert `0`. Als Trennzeichen sind Semikolon und Komma möglich.
Die EAN wird als Produkt-ID verwendet.

```csv
ean;name;preis;bestand
2000000000015;HDMI-Kabel;9,99;12
```

## Beispiel

1. Importiere die Beispieldatei und gib `5` für eine neue Bestellung ein.
2. Gib die EAN `2000000000015` und die Menge `2` ein. Drücke bei der
   nächsten Produktabfrage erneut **Enter**, um die Bestellung zu speichern.
3. Die Gesamtsumme beträgt **19,98 €**. Der Bestand sinkt von **12 auf 10**.
   Mit `13` siehst du die Abbuchung samt Bestell-ID im Lagerprotokoll.

Mit `11` buchst du Wareneingänge, mit `12` Warenausgänge. `0` beendet das Programm.

## Build und Tests

```powershell
mvn clean verify
mvn test
```

Der erste Befehl baut das Projekt inklusive Tests. Der zweite führt die
JUnit-Tests mit AssertJ für die Repositories, den Shop-Service und den CSV-Import aus.
