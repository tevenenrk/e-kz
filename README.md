# Zdrowie dzieci – dziennik chorób 🩺

Aplikacja na telefon (PWA – instaluje się z przeglądarki na ekran główny) do notowania:

- **chorób** każdego z dzieci (co, od kiedy do kiedy, notatki/diagnoza),
- **objawów dzień po dniu** wraz z **oceną nasilenia w skali 1–5** (1 – bardzo łagodne … 5 – bardzo silne) i najwyższą temperaturą,
- **podanych leków** z dokładną godziną i dawką (szybki wybór wcześniej podawanych leków, „Podaj znów”, informacja ile czasu minęło od ostatniej dawki).

Wgląd w historię:

- wykres nasilenia objawów i temperatury w trakcie choroby,
- przebieg „dzień po dniu” – objawy i leki z każdego dnia razem,
- roczny kalendarz chorób każdego dziecka i statystyki z ostatnich 12 miesięcy,
- historia wszystkich chorób z filtrem po dziecku,
- przycisk „Udostępnij” – tekstowe podsumowanie choroby (np. dla lekarza).

## Wymiana danych między dwoma telefonami

Dane są przechowywane **tylko na telefonie** (nic nie trafia na serwer). Wymiana odbywa się plikiem:

1. Telefon A → zakładka **Wymiana danych** → **Wyślij plik** (np. przez WhatsApp, Messenger, e-mail).
2. Telefon B → **Wybierz plik** i wskaż otrzymany plik (lub „Kopiuj jako tekst” / „Wklej tekst”).
3. To samo w drugą stronę (B → A).

Import **scala** dane: nowe wpisy są dodawane, a przy edycji tego samego wpisu na obu telefonach
zachowywana jest nowsza wartość każdego pola osobno (np. jeden rodzic zmienia notatkę, drugi zamyka chorobę – obie zmiany zostają).
Usunięcia też są przenoszone. Import można powtarzać – nic się nie zdubluje.
Aplikacja pokazuje, ile zmian nie zostało jeszcze wysłanych na drugi telefon.

## Instalacja na telefonie

Aplikację trzeba raz umieścić pod adresem https (dowolny darmowy hosting plików statycznych), np.:

- **GitHub Pages** – Settings → Pages → Deploy from branch → wybierz gałąź i folder `/ (root)`
  (dla repozytorium prywatnego wymaga płatnego planu GitHub),
- **Netlify Drop** (https://app.netlify.com/drop) – przeciągnij folder z plikami,
- **Cloudflare Pages** / **Vercel** – podobnie.

Następnie na każdym telefonie otwórz adres i:

- **Android (Chrome):** menu ⋮ → *Dodaj do ekranu głównego* / *Zainstaluj aplikację*,
- **iPhone (Safari):** przycisk Udostępnij → *Do ekranu początkowego*.

Po instalacji aplikacja działa również bez internetu.

> Uwaga: dane są w pamięci aplikacji na telefonie. Odinstalowanie aplikacji lub wyczyszczenie danych przeglądarki je usuwa –
> regularna wymiana z drugim telefonem działa jednocześnie jak kopia zapasowa.

## Pliki

| Plik | Opis |
|---|---|
| `index.html` | cała aplikacja (HTML + CSS + JS, bez zależności) |
| `manifest.webmanifest` | opis aplikacji do instalacji na ekranie głównym |
| `sw.js` | service worker – działanie offline |
| `icon.svg`, `icon-*.png`, `apple-touch-icon.png` | ikony |
