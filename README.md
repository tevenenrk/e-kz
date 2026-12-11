# Zdrowie dzieci – dziennik chorób 🩺

Aplikacja na telefon – plik APK na Androida albo aplikacja webowa (PWA) instalowana z przeglądarki na ekran główny (także iPhone).

### Co można notować

- **Objawy dzień po dniu** z oceną nasilenia **0–5** (0 – minęło, 1 – bardzo łagodne … 5 – bardzo silne) oraz notatkę „co się działo”.
  Objawy przechodzą na kolejny dzień; objaw ustawiony na 0 następnego dnia już się nie pojawia.
- **Choroba tworzy się sama:** następnego dnia aplikacja pyta *„Czy objawy nadal występują?”*.
  „Nie” – zostaje tylko jeden dzień z objawami. „Tak” + ocena nasilenia – zapisuje się choroba liczona wstecz od pierwszego dnia objawów.
  Gdy objawy miną („Nie, minęły” albo wszystko na 0), choroba się kończy. Nazwa choroby jest opcjonalna (można dodać ręcznie, np. „Angina”).
- **Pomiary / badania** – kilka razy dziennie, niezależnie od choroby: saturacja, ciśnienie (+ tętno), temperatura, tętno
  albo **dowolne własne badanie** (nazwa, jednostka, wynik liczbowy lub opisowy). Widok „Pomiary” z wykresami.
- **Przypisane leki** – niezależnie od choroby (np. profilaktycznie): dawka, ile razy dziennie i o których godzinach,
  na ile dni albo **do odwołania**. W APK przychodzą **przypomnienia na telefon** z przyciskiem „Podano ✓”.
- **Podane leki** – z dokładną godziną (także leki doraźne).
- **Kalendarz wszystkich dzieci** – kropki w kolorach dzieci (obwódka = nasilenie objawów), 💊 leki, 📈 pomiary.
  Kliknięcie dnia pokazuje u każdego dziecka objawy, notatki, pomiary, leki wg planu i podane leki.
- Historia chorób, roczny kalendarz każdego dziecka, „Udostępnij” – tekstowe podsumowanie choroby (np. dla lekarza).

## Synchronizacja na żywo między telefonami ⚡

Zmiana na jednym telefonie pojawia się na drugim po kilku sekundach (gdy aplikacja jest otwarta;
w przeciwnym razie zaraz po jej otwarciu). Bez internetu można normalnie notować – zmiany wyślą się później.

Pośrednikiem jest darmowa baza **Firebase Realtime Database** (Google). Każdy wpis jest **szyfrowany na telefonie**
(AES-GCM) kluczem z kodu parowania – w bazie leżą wyłącznie zaszyfrowane bloki, Google nie widzi treści.

### Jednorazowa konfiguracja (ok. 5 minut, na jednym telefonie)

1. Wejdź na https://console.firebase.google.com i zaloguj się kontem Google → **Utwórz projekt** (np. „zdrowie-dzieci”, Analytics można wyłączyć).
2. Menu **Kompilacja → Realtime Database → Utwórz bazę danych**, lokalizacja **Belgia (europe-west1)**, tryb **zablokowany**.
3. Zakładka **Reguły** → zastąp treść poniższymi regułami (w aplikacji jest przycisk „Kopiuj reguły”) → **Opublikuj**.
4. Zakładka **Dane** → skopiuj adres bazy (`https://…firebasedatabase.app`).
5. W aplikacji: **Wymiana danych → Pierwsza konfiguracja** → wklej adres → **Połącz**.
6. Aplikacja pokaże **kod parowania** → **Wyślij** go na drugi telefon; tam **Wymiana danych → Mam kod z drugiego telefonu** → wklej → **Połącz**
   (w APK wystarczy udostępnić kod bezpośrednio do aplikacji „Zdrowie dzieci”).

Dane, które były już na obu telefonach, zostaną połączone.

> Jeśli baza była skonfigurowana z wersją 1.1, wklej w Firebase **nowe reguły** (poniżej lub przycisk „Kopiuj reguły bazy” w zakładce Dane) – stare nie przepuszczają pomiarów i przypisanych leków. W nagłówku widać stan: *na żywo* / *offline* / *błąd*.

```json
{
  "rules": {
    ".read": false,
    ".write": false,
    "families": {
      "$fid": {
        ".read": "$fid.length >= 40",
        ".write": "$fid.length >= 40",
        "$col": {
          ".validate": "$col.matches(/^[a-z]{2,20}$/)",
          "$id": {
            ".validate": "newData.hasChildren(['v', 't']) && newData.child('v').isString() && newData.child('v').val().length < 100000 && newData.child('t').isNumber()"
          }
        }
      }
    }
  }
}
```

Bezpieczeństwo: dostęp do danych daje wyłącznie kod parowania (z niego wyliczany jest losowy, niemożliwy do odgadnięcia
identyfikator rodziny oraz klucz szyfrujący). Nie udostępniaj kodu nikomu poza drugim rodzicem.
Darmowy plan Firebase (Spark) wystarcza z ogromnym zapasem.

## Ręczna wymiana danych plikiem (kopia zapasowa)

Bez włączonej synchronizacji dane są przechowywane **tylko na telefonie**. Można je też wymieniać plikiem (działa zawsze, także jako kopia zapasowa):

1. Telefon A → zakładka **Wymiana danych** → **Wyślij plik** (np. przez WhatsApp, Messenger, e-mail).
2. Telefon B → **Wybierz plik** i wskaż otrzymany plik (lub „Kopiuj jako tekst” / „Wklej tekst”).
3. To samo w drugą stronę (B → A).

Import **scala** dane: nowe wpisy są dodawane, a przy edycji tego samego wpisu na obu telefonach
zachowywana jest nowsza wartość każdego pola osobno (np. jeden rodzic zmienia notatkę, drugi zamyka chorobę – obie zmiany zostają).
Usunięcia też są przenoszone. Import można powtarzać – nic się nie zdubluje.
Aplikacja pokazuje, ile zmian nie zostało jeszcze wysłanych na drugi telefon.

## Aplikacja na Androida (APK)

Gotowy plik: [`apk/zdrowie-dzieci.apk`](apk/zdrowie-dzieci.apk) – nie wymaga internetu ani hostingu.

1. Pobierz plik APK na telefon (np. z GitHuba albo wyślij go sobie WhatsAppem/mailem).
2. Otwórz go i zezwól na instalację z tego źródła („Zainstaluj nieznane aplikacje”).
3. Gotowe – ikona „Zdrowie dzieci” pojawi się na ekranie głównym.

W wersji APK:
- **przypomnienia o lekach** o wyznaczonych godzinach (także przy zamkniętej aplikacji i po restarcie telefonu), z przyciskiem „Podano ✓”;
  przy pierwszym przypisaniu leku Android zapyta o zgodę na powiadomienia. Na niektórych telefonach (np. Xiaomi, Huawei, Samsung)
  warto wyłączyć dla aplikacji „optymalizację baterii”, żeby przypomnienia przychodziły punktualnie,
- **Wyślij plik** otwiera systemowe „Udostępnij” (WhatsApp, Messenger, e-mail, Bluetooth…),
- otrzymany plik `.json` można otworzyć bezpośrednio („Otwórz za pomocą → Zdrowie dzieci”) – import uruchomi się sam,
- **Zapisz plik** pozwala wybrać folder na telefonie, przycisk Wstecz działa jak w zwykłej aplikacji.

Dane w APK są oddzielne od danych wersji przeglądarkowej – w razie przesiadki zrób eksport/import.

### Budowanie APK

```bash
cd android
echo "sdk.dir=/ścieżka/do/android-sdk" > local.properties
gradle assembleRelease     # wynik: app/build/outputs/apk/release/app-release.apk
```

Przy budowaniu kopiowany jest aktualny `index.html` z katalogu głównego. Aktualizacje muszą być podpisane **tym samym kluczem**
(`android/zdrowie-dzieci-release.keystore` + `android/keystore.properties`, celowo poza repozytorium) – inaczej Android
nie pozwoli zainstalować nowej wersji na starą. Przed każdą nową wersją zwiększ `versionCode` w `android/app/build.gradle`.

## Instalacja jako aplikacja webowa (Android i iPhone)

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
